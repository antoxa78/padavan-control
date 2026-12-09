package com.example.padavancontrol.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.padavancontrol.data.CredentialStore
import com.example.padavancontrol.data.PadavanRepository
import com.example.padavancontrol.data.models.PortLink
import com.example.padavancontrol.data.models.SystemStatus
import com.example.padavancontrol.data.models.WanStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import kotlinx.coroutines.isActive

data class DashboardUiState(
    val systemStatus: SystemStatus? = null,
    val wanStatus: WanStatus? = null,
    val lanLinks: List<PortLink> = emptyList(),
    val isRefreshing: Boolean = false,
    val showRebootDialog: Boolean = false,
    val showShutdownDialog: Boolean = false,
    val wifi2GEnabled: Boolean = true,
    val wifi5GEnabled: Boolean = true,
    val routerIp: String = "",
    val routerName: String = "",
    val hardwareModel: String = "",
    val errorMessage: String? = null
)

sealed interface DashboardEvent {
    data class ShowToast(val message: String) : DashboardEvent
}

class DashboardViewModel(
    private val repository: PadavanRepository,
    private val credentialStore: CredentialStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val _events = Channel<DashboardEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var pollingJob: Job? = null

    private var isPollingActive = false
    private var identityRefreshAttempted = false
    private var lastIdentityRefreshAttemptMs = 0L
    private val pollingBackoff = PollingBackoff(baseDelayMs = 1500L)

    init {
        updateConnectionInfo()
    }

    /**
     * Refresh the connection identity from disk. The view model is created
     * before the user logs in, so the router IP/name captured in [init] can
     * be stale until this is called again after discovery/login.
     */
    fun refreshConnectionInfo() {
        updateConnectionInfo()
    }

    private fun updateConnectionInfo() {
        val model = credentialStore.getHardwareModel()
        val currentIp = credentialStore.getRouterIp()
        val currentName = credentialStore.getRouterName()
        _uiState.update { state ->
            if (state.routerIp == currentIp && state.routerName == currentName && state.hardwareModel == model) {
                state
            } else {
                state.copy(
                    routerIp = currentIp,
                    routerName = currentName,
                    hardwareModel = model
                )
            }
        }
    }

    fun setPollingEnabled(enabled: Boolean) {
        if (enabled == isPollingActive) return
        isPollingActive = enabled
        if (enabled) {
            startPolling()
        } else {
            pollingJob?.cancel()
        }
    }

    private fun startPolling() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (isActive) {
                val success = fetchDashboardData(showLoadingIndicator = false)
                if (success) {
                    pollingBackoff.onSuccess()
                } else {
                    pollingBackoff.onFailure()
                }
                delay(pollingBackoff.nextDelayMs())
            }
        }
    }

    private suspend fun fetchDashboardData(showLoadingIndicator: Boolean): Boolean = kotlinx.coroutines.coroutineScope {
        val state = _uiState.value
        // A new router address means the cached name/model belong to the old
        // router. Allow the identity refresh below to run again.
        val storedIp = credentialStore.getRouterIp()
        val routerChanged = state.routerIp.isNotBlank() && state.routerIp != storedIp
        if (routerChanged) {
            identityRefreshAttempted = false
            lastIdentityRefreshAttemptMs = 0L
        }
        val identityMissing = routerChanged ||
            state.routerName.isBlank() ||
            state.hardwareModel.isBlank() ||
            state.hardwareModel.equals("UNKNOWN", ignoreCase = true)
        val now = System.currentTimeMillis()
        if (identityMissing &&
            (!identityRefreshAttempted || now - lastIdentityRefreshAttemptMs >= 60_000L)
        ) {
            lastIdentityRefreshAttemptMs = now
            identityRefreshAttempted = repository.refreshRouterIdentity()
        }
        updateConnectionInfo()

        if (showLoadingIndicator) {
            _uiState.update { it.copy(isRefreshing = true) }
        }

        var localError: String? = null

        val systemJob = launch {
            repository.getSystemStatus().collect { result ->
                result.onSuccess { status ->
                    _uiState.update {
                        it.copy(
                            systemStatus = status,
                            wifi2GEnabled = status.wifi2Enabled,
                            wifi5GEnabled = status.wifi5Enabled
                        )
                    }
                }
                result.onFailure { error ->
                    localError = error.message ?: "Failed to fetch system status"
                    _uiState.update { it.copy(systemStatus = null) }
                }
            }
        }

        val wanJob = launch {
            repository.getWanStatus().collect { result ->
                result.onSuccess { status ->
                    _uiState.update { it.copy(wanStatus = status) }
                }
                result.onFailure { error ->
                    localError = error.message ?: "Failed to fetch WAN status"
                    _uiState.update { it.copy(wanStatus = null) }
                }
            }
        }

        val lanJob = launch {
            repository.getLanLinks().collect { result ->
                result.onSuccess { links ->
                    _uiState.update { it.copy(lanLinks = links) }
                }
                result.onFailure { error ->
                    localError = error.message ?: "Failed to fetch LAN link status"
                    _uiState.update { it.copy(lanLinks = emptyList()) }
                }
            }
        }

        // Wait for all to complete within the current scope
        systemJob.join()
        wanJob.join()
        lanJob.join()

        _uiState.update { it.copy(errorMessage = localError) }

        if (showLoadingIndicator) {
            _uiState.update { it.copy(isRefreshing = false) }
        }

        localError == null
    }

    fun refresh() {
        viewModelScope.launch {
            fetchDashboardData(showLoadingIndicator = true)
        }
    }

    fun toggleWifi2G(enable: Boolean) {
        val previous = _uiState.value.wifi2GEnabled
        _uiState.update { it.copy(wifi2GEnabled = enable) }
        viewModelScope.launch {
            val success = repository.toggleWifi2G(enable)
            if (!success) {
                _uiState.update { state ->
                    if (state.wifi2GEnabled == enable) state.copy(wifi2GEnabled = previous) else state
                }
            }
            val message = if (success) {
                "2.4G Wi-Fi toggled successfully"
            } else {
                "Failed to toggle 2.4G Wi-Fi"
            }
            _events.send(DashboardEvent.ShowToast(message))
        }
    }

    fun toggleWifi5G(enable: Boolean) {
        val previous = _uiState.value.wifi5GEnabled
        _uiState.update { it.copy(wifi5GEnabled = enable) }
        viewModelScope.launch {
            val success = repository.toggleWifi5G(enable)
            if (!success) {
                _uiState.update { state ->
                    if (state.wifi5GEnabled == enable) state.copy(wifi5GEnabled = previous) else state
                }
            }
            val message = if (success) {
                "5G Wi-Fi toggled successfully"
            } else {
                "Failed to toggle 5G Wi-Fi"
            }
            _events.send(DashboardEvent.ShowToast(message))
        }
    }

    fun commitFlash() {
        viewModelScope.launch {
            val success = repository.commitFlash()
            val message = if (success) {
                "NVRAM configuration saved permanently"
            } else {
                "Failed to save NVRAM"
            }
            _events.send(DashboardEvent.ShowToast(message))
        }
    }

    fun showRebootDialog() {
        _uiState.update { it.copy(showRebootDialog = true) }
    }

    fun dismissRebootDialog() {
        _uiState.update { it.copy(showRebootDialog = false) }
    }

    fun confirmReboot() {
        _uiState.update { it.copy(showRebootDialog = false) }
        viewModelScope.launch {
            repository.rebootRouter()
            _events.send(DashboardEvent.ShowToast("Rebooting router..."))
        }
    }

    fun showShutdownDialog() {
        _uiState.update { it.copy(showShutdownDialog = true) }
    }

    fun dismissShutdownDialog() {
        _uiState.update { it.copy(showShutdownDialog = false) }
    }

    fun confirmShutdown() {
        _uiState.update { it.copy(showShutdownDialog = false) }
        viewModelScope.launch {
            repository.shutdownRouter()
            _events.send(DashboardEvent.ShowToast("Shutting down router..."))
        }
    }

    public override fun onCleared() {
        pollingJob?.cancel()
    }
}

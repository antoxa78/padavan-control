package com.example.padavancontrol.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.padavancontrol.data.CredentialStore
import com.example.padavancontrol.data.SettingsDataStore
import com.example.padavancontrol.network.RouterAddressValidator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val routerIp: String = "",
    val routerIpError: String? = null,
    val routerName: String = "",
    val hardwareModel: String = "",
    val rememberMe: Boolean = false,
    val monitoringEnabled: Boolean = false,
    val monitorIntervalMinutes: Int = 15,
    val notifyWanDisconnect: Boolean = true,
    val notifyNewDevice: Boolean = true,
    val notifyHighTemp: Boolean = true,
    val highTempThreshold: Int = 75
)

class SettingsViewModel(
    private val credentialStore: CredentialStore,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private var ipSaveJob: Job? = null

    init {
        _uiState.update {
            it.copy(
                routerIp = credentialStore.getRouterIp(),
                routerIpError = null,
                routerName = credentialStore.getRouterName(),
                hardwareModel = credentialStore.getHardwareModel(),
                rememberMe = credentialStore.isRememberCredentials()
            )
        }

        viewModelScope.launch {
            settingsDataStore.getMonitoringPreferences()
                .retryWhen { _, attempt ->
                    delay(1_000L * (attempt + 1).coerceAtMost(60L))
                    true
                }
                .collect { prefs ->
                _uiState.update {
                    it.copy(
                        monitoringEnabled = prefs.monitoringEnabled,
                        monitorIntervalMinutes = prefs.monitorIntervalMinutes,
                        notifyWanDisconnect = prefs.notifyWanDisconnect,
                        notifyNewDevice = prefs.notifyNewDevice,
                        notifyHighTemp = prefs.notifyHighTemp,
                        highTempThreshold = prefs.highTempThreshold
                    )
                }
            }
        }
    }

    /**
     * The settings view model is created before login, so its initial router
     * address may still be the old/default one. Refresh it when the screen is
     * opened so Connection Details always reflects the router that was just
     * discovered and saved.
     */
    fun refreshConnectionInfo() {
        _uiState.update {
            it.copy(
                routerIp = credentialStore.getRouterIp(),
                routerIpError = null,
                routerName = credentialStore.getRouterName(),
                hardwareModel = credentialStore.getHardwareModel(),
                rememberMe = credentialStore.isRememberCredentials()
            )
        }
    }

    fun updateRouterIp(value: String) {
        val canonical = RouterAddressValidator.canonicalize(value)
        _uiState.update {
            it.copy(
                routerIp = value,
                routerIpError = if (value.isBlank() || canonical != null) {
                    null
                } else {
                    "Enter a valid IP address or hostname"
                }
            )
        }

        // Debounce: cancel any pending save, then schedule a new one after 500ms.
        // Invalid input is never persisted.
        ipSaveJob?.cancel()
        if (canonical == null) return
        ipSaveJob = viewModelScope.launch {
            delay(500)
            persistRouterAddress(canonical)
        }
    }

    private fun persistRouterAddress(canonical: String) {
        val previous = RouterAddressValidator.normalize(credentialStore.getRouterIp())
        credentialStore.saveRouterIp(canonical)
        if (previous != null && previous != RouterAddressValidator.normalize(canonical)) {
            credentialStore.clearRouterIdentity()
            _uiState.update { it.copy(routerName = "", hardwareModel = "") }
        }
    }

    fun updateRememberMe(value: Boolean) {
        _uiState.update { it.copy(rememberMe = value) }
        credentialStore.saveCredentials(
            credentialStore.getUsername(),
            credentialStore.getRouterIp(),
            credentialStore.getPassword(),
            value,
            credentialStore.isUseBiometric()
        )
    }

    fun updateMonitoringEnabled(value: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setMonitoringEnabled(value)
            if (!value) {
                // Allow a fresh temperature alert if monitoring is enabled
                // again while the router is still hot.
                settingsDataStore.setHighTempAlertActive(false)
            }
        }
    }

    fun updateMonitorIntervalMinutes(value: Int) {
        viewModelScope.launch {
            settingsDataStore.setMonitorIntervalMinutes(value)
        }
    }

    fun updateNotifyWanDisconnect(value: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setNotifyWanDisconnect(value)
        }
    }

    fun updateNotifyNewDevice(value: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setNotifyNewDevice(value)
        }
    }

    fun updateNotifyHighTemp(value: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setNotifyHighTemp(value)
        }
    }

    fun updateHighTempThreshold(value: Int) {
        viewModelScope.launch {
            settingsDataStore.setHighTempThreshold(value)
        }
    }

    /**
     * Clears TOFU certificate pins. This is the recovery path when a router
     * was reflashed or its HTTPS certificate was regenerated. The next HTTPS
     * connection will trust and pin the new certificate.
     */
    fun resetCertificateTrust() {
        credentialStore.clearCertificatePins()
    }

    override fun onCleared() {
        // If there's a pending debounced IP save, persist it immediately.
        val canonical = RouterAddressValidator.canonicalize(_uiState.value.routerIp)
        if (canonical != null && ipSaveJob?.isActive == true) {
            ipSaveJob?.cancel()
            persistRouterAddress(canonical)
        }
    }
}

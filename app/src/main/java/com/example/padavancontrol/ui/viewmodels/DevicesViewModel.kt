package com.example.padavancontrol.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.padavancontrol.data.PadavanRepository
import com.example.padavancontrol.data.models.LanClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DevicesUiState(
    val clients: List<LanClient> = emptyList(),
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val errorMessage: String? = null
)

class DevicesViewModel(
    private val repository: PadavanRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DevicesUiState())
    val uiState: StateFlow<DevicesUiState> = _uiState.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private var pollingJob: Job? = null
    private var isPollingActive = false
    private val pollingBackoff = PollingBackoff(baseDelayMs = 5000L)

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
        isPollingActive = true
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (isActive) {
                var success = false
                repository.getLanClients().collect { result ->
                    result.onSuccess { list ->
                        success = true
                        _uiState.update { it.copy(clients = list, isLoading = false, errorMessage = null) }
                    }
                    result.onFailure { error ->
                        _uiState.update { it.copy(isLoading = false, errorMessage = error.message ?: "Failed to fetch clients") }
                    }
                }
                if (success) pollingBackoff.onSuccess() else pollingBackoff.onFailure()
                delay(pollingBackoff.nextDelayMs())
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleBlockStatus(client: LanClient) {
        viewModelScope.launch {
            val success = if (client.blockIndex != -1) {
                repository.unblockClient(client.blockIndex)
            } else {
                repository.blockClient(client.macAddress)
            }
            
            if (success) {
                // Poll immediately after a short delay to get the new state,
                // but only if the Devices screen is still active.
                delay(2000)
                if (isPollingActive) {
                    startPolling()
                }
            } else {
                _toastMessage.emit(
                    if (client.blockIndex != -1) {
                        "Failed to unblock the device. The router rejected the change."
                    } else {
                        "Failed to block the device. The router rejected the change."
                    }
                )
            }
        }
    }

    public override fun onCleared() {
        pollingJob?.cancel()
    }
}

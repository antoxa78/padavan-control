package com.example.padavancontrol.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.padavancontrol.data.PadavanRepository
import com.example.padavancontrol.data.models.AdblockConfig
import com.example.padavancontrol.data.models.AdblockSource
import com.example.padavancontrol.data.models.AdblockStatus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdvancedAdblockUiState(
    val config: AdblockConfig = AdblockConfig(),
    val sources: List<AdblockSource> = emptyList(),
    val status: AdblockStatus = AdblockStatus(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)

class AdvancedAdblockViewModel(
    private val repository: PadavanRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdvancedAdblockUiState())
    val uiState: StateFlow<AdvancedAdblockUiState> = _uiState.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    fun load() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            repository.getAdblockPage().collect { result ->
                result.onSuccess { page ->
                    _uiState.update {
                        it.copy(
                            config = page.config,
                            sources = page.sources,
                            status = page.status,
                            isLoading = false,
                            isSaving = false,
                            errorMessage = null
                        )
                    }
                }
                result.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isSaving = false,
                            errorMessage = error.message ?: "Failed to load Adblock settings"
                        )
                    }
                }
            }
        }
    }

    fun updateConfig(config: AdblockConfig) {
        _uiState.update { it.copy(config = config) }
    }

    fun toggleSource(index: Int) {
        _uiState.update { state ->
            val mask = state.config.presetMask xor (1 shl index)
            state.copy(
                config = state.config.copy(presetMask = mask),
                sources = state.sources.map {
                    if (it.index == index) it.copy(enabled = (mask and (1 shl index)) != 0) else it
                }
            )
        }
    }

    fun useDefaultPresets() = setPresetMask(52)

    fun clearPresets() = setPresetMask(0)

    private fun setPresetMask(mask: Int) {
        _uiState.update { state ->
            state.copy(
                config = state.config.copy(presetMask = mask),
                sources = state.sources.map {
                    it.copy(enabled = (mask and (1 shl it.index)) != 0)
                }
            )
        }
    }

    fun addExtraSource() {
        _uiState.update {
            it.copy(config = it.config.copy(extraSources = it.config.extraSources + ""))
        }
    }

    fun updateExtraSource(index: Int, value: String) {
        _uiState.update { state ->
            val updated = state.config.extraSources.toMutableList()
            if (index in updated.indices) updated[index] = value
            state.copy(config = state.config.copy(extraSources = updated))
        }
    }

    fun removeExtraSource(index: Int) {
        _uiState.update { state ->
            val updated = state.config.extraSources.toMutableList()
            if (index in updated.indices) updated.removeAt(index)
            state.copy(config = state.config.copy(extraSources = updated))
        }
    }

    fun save() = applyAction("adblock_save.sh", "Adblock settings saved.")

    fun updateList() = applyAction("adblock_update.sh", "Blocklist update started.")

    fun restoreDefaults() = applyAction("adblock_reset.sh", "Adblock defaults restored.")

    fun pause(minutes: Int) {
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            val success = repository.applyAdblock(
                _uiState.value.config,
                "adblock_pause.sh",
                pauseMinutes = minutes
            )
            _uiState.update { it.copy(isSaving = false) }
            if (success) {
                _toastMessage.emit("Filtering paused.")
                load()
            } else {
                _uiState.update { it.copy(errorMessage = "Failed to pause filtering") }
                _toastMessage.emit("Failed to pause filtering.")
            }
        }
    }

    fun resume() {
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            val success = repository.applyAdblock(_uiState.value.config, "adblock_resume.sh")
            _uiState.update { it.copy(isSaving = false) }
            if (success) {
                _toastMessage.emit("Filtering resumed.")
                load()
            } else {
                _uiState.update { it.copy(errorMessage = "Failed to resume filtering") }
                _toastMessage.emit("Failed to resume filtering.")
            }
        }
    }

    private fun applyAction(actionScript: String, successMessage: String) {
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            val success = repository.applyAdblock(_uiState.value.config, actionScript)
            if (success) {
                _toastMessage.emit(successMessage)
                load()
            } else {
                _uiState.update { it.copy(isSaving = false, errorMessage = "Failed to apply Adblock settings") }
                _toastMessage.emit("Failed to apply Adblock settings.")
            }
        }
    }
}

package com.example.padavancontrol

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.padavancontrol.data.CredentialStore
import com.example.padavancontrol.data.DefaultPadavanRepository
import com.example.padavancontrol.data.SettingsDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AppInitState {
    data object Loading : AppInitState
    data class Success(
        val credentialStore: CredentialStore,
        val repository: DefaultPadavanRepository,
        val settingsDataStore: SettingsDataStore
    ) : AppInitState

    data class Failure(val message: String) : AppInitState
}

/**
 * Activity-scoped holder for the app's shared dependencies.
 *
 * Creating them in a composition-scoped coroutine meant a configuration change
 * produced a second set of repositories/stores while the existing ViewModels
 * kept the old ones, and disposing the old composition cancelled work the
 * surviving ViewModels still needed. Keeping the dependencies in a ViewModel
 * makes them survive configuration changes and gives them one clear owner.
 */
class AppDependenciesViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow<AppInitState>(AppInitState.Loading)
    val state: StateFlow<AppInitState> = _state.asStateFlow()

    init {
        initialize()
    }

    fun retry() {
        if (_state.value !is AppInitState.Loading) {
            initialize()
        }
    }

    private fun initialize() {
        _state.value = AppInitState.Loading
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val context = getApplication<Application>()
                val credentialStore = CredentialStore(context)
                val repository = DefaultPadavanRepository(credentialStore)
                val settingsDataStore = SettingsDataStore(context)
                _state.value = AppInitState.Success(
                    credentialStore = credentialStore,
                    repository = repository,
                    settingsDataStore = settingsDataStore
                )
            } catch (e: Exception) {
                _state.value = AppInitState.Failure(
                    e.message ?: "Failed to initialize secure storage."
                )
            }
        }
    }

    override fun onCleared() {
        (_state.value as? AppInitState.Success)?.repository?.cancelActiveWork()
    }
}

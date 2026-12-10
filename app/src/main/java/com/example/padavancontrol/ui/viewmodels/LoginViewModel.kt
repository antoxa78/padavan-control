package com.example.padavancontrol.ui.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.padavancontrol.data.CredentialStore
import com.example.padavancontrol.data.PadavanRepository
import com.example.padavancontrol.discovery.RouterDiscoveryService
import com.example.padavancontrol.network.LocalNetworkAccess
import com.example.padavancontrol.network.RouterAddressValidator
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LoginStep {
    SCANNING,
    CREDENTIALS,
    MANUAL_IP
}

data class LoginUiState(
    val ipAddress: String = "",
    val username: String = "",
    val password: String = "",
    val rememberMe: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val passwordVisible: Boolean = false,
    val isScanning: Boolean = false,
    val scanStatusMessage: String? = null,
    val currentStep: LoginStep = LoginStep.SCANNING,
    val discoveredRouters: List<String> = emptyList()
)

sealed interface LoginEvent {
    data object LoginSuccess : LoginEvent
    data class ShowError(val message: String) : LoginEvent
}

class LoginViewModel(
    private val repository: PadavanRepository,
    private val credentialStore: CredentialStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _events = Channel<LoginEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        // Allow manual/SSDP HTTPS probes to trust-on-first-use the router
        // certificate while keeping blind subnet scans on platform TLS.
        RouterDiscoveryService.configureCertificatePinStore(credentialStore)

        val isOnboarded = credentialStore.isOnboardingCompleted()
        val remembered = credentialStore.isRememberCredentials()
        _uiState.update {
            it.copy(
                ipAddress = credentialStore.getRouterIp(),
                username = credentialStore.getUsername(),
                password = if (remembered) credentialStore.getPassword() else "",
                rememberMe = remembered,
                currentStep = if (isOnboarded) LoginStep.CREDENTIALS else LoginStep.SCANNING
            )
        }
    }

    fun updateIpAddress(value: String) {
        _uiState.update { it.copy(ipAddress = value) }
    }

    /**
     * Re-read credentials from the secure store when the login screen is
     * shown. The view model is created once at app start, so after logout or
     * an unauthorized event its in-memory password could otherwise still be
     * displayed on the login form.
     */
    fun refreshCredentialsFromStore() {
        val isOnboarded = credentialStore.isOnboardingCompleted()
        val remembered = credentialStore.isRememberCredentials()
        _uiState.update {
            it.copy(
                ipAddress = credentialStore.getRouterIp(),
                username = credentialStore.getUsername(),
                password = if (remembered) credentialStore.getPassword() else "",
                rememberMe = remembered,
                isLoading = false,
                currentStep = if (isOnboarded) LoginStep.CREDENTIALS else LoginStep.SCANNING
            )
        }
    }

    fun updateUsername(value: String) {
        _uiState.update { it.copy(username = value) }
    }

    fun updatePassword(value: String) {
        _uiState.update { it.copy(password = value) }
    }

    fun updateRememberMe(value: Boolean) {
        _uiState.update { it.copy(rememberMe = value) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun login() {
        val state = _uiState.value

        if (state.ipAddress.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "IP Address is required") }
            return
        }
        
        // Strict validation: IPv4, IPv6, or valid hostnames with an optional port.
        if (RouterAddressValidator.normalize(state.ipAddress) == null) {
            _uiState.update { it.copy(errorMessage = "Invalid IP Address or Hostname format") }
            return
        }
        
        if (state.username.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Username is required") }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                val success = repository.checkLogin(
                    state.ipAddress,
                    state.username,
                    state.password,
                    state.rememberMe
                )

                _uiState.update { it.copy(isLoading = false) }

                if (success) {
                    _events.send(LoginEvent.LoginSuccess)
                } else {
                    _uiState.update { it.copy(errorMessage = "Invalid IP, username, or password.") }
                    _events.send(LoginEvent.ShowError("Invalid IP, username, or password."))
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false) }
                if (e is IllegalStateException) {
                    _uiState.update { it.copy(errorMessage = e.message) }
                    _events.send(LoginEvent.ShowError(e.message ?: "Another device is currently logged in."))
                } else {
                    val message = if (e is IllegalArgumentException) {
                        e.message ?: "Invalid router address."
                    } else {
                        val detail = e.localizedMessage?.takeIf { it.isNotBlank() }
                        if (detail != null) {
                            "Connection error: $detail"
                        } else {
                            "Connection error. Please try again."
                        }
                    }
                    _uiState.update { it.copy(errorMessage = message) }
                    _events.send(LoginEvent.ShowError(message))
                }
            }
        }
    }

    fun discoverRouter(context: Context) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            if (!LocalNetworkAccess.isGranted(appContext)) {
                _uiState.update {
                    it.copy(
                        isScanning = false,
                        scanStatusMessage = null,
                        errorMessage = "Local network access is required to find the router. Grant it and retry."
                    )
                }
                return@launch
            }

            _uiState.update { 
                it.copy(
                    isScanning = true, 
                    scanStatusMessage = "Checking network...", 
                    errorMessage = null,
                    discoveredRouters = emptyList()
                ) 
            }

            try {
                // VPN check
                if (RouterDiscoveryService.isVpnActive(appContext)) {
                    _uiState.update {
                        it.copy(
                            isScanning = false,
                            errorMessage = "VPN active. Local router scans may fail. Please pause your VPN to scan."
                        )
                    }
                    return@launch
                }

                val discovered = mutableListOf<String>()

                // 1. Probe the DHCP Gateway IP first
                val gatewayIp = RouterDiscoveryService.getWifiGatewayIp(appContext)
                if (gatewayIp != null) {
                    _uiState.update { it.copy(scanStatusMessage = "Probing gateway: $gatewayIp...") }
                    val gatewayRouter = RouterDiscoveryService.resolveRouterBaseUrl(gatewayIp)
                    if (gatewayRouter != null) {
                        discovered.add(gatewayRouter)
                        _uiState.update {
                            it.copy(
                                discoveredRouters = discovered.toList(),
                                scanStatusMessage = "Router found at $gatewayRouter!"
                            )
                        }
                    }
                }

                // 2. Scan the phone's /24. This is required when the Padavan
                // router is an AP and the DHCP gateway is a different device.
                // The service uses a small concurrency and jitter so DNS/DHCP
                // on the LAN is not disturbed by a large ARP burst.
                _uiState.update { it.copy(scanStatusMessage = "Scanning local subnet...") }
                val subnetIps = RouterDiscoveryService.scanLocalSubnet(appContext)
                for (ip in subnetIps) {
                    if (!discovered.contains(ip)) {
                        discovered.add(ip)
                    }
                }
                if (discovered.isNotEmpty()) {
                    _uiState.update {
                        it.copy(
                            discoveredRouters = discovered.toList(),
                            scanStatusMessage = "Found ${discovered.size} router(s)..."
                        )
                    }
                }

                // 3. SSDP multicast fallback, only if nothing was found yet.
                if (discovered.isEmpty()) {
                    _uiState.update { it.copy(scanStatusMessage = "Searching network via SSDP...") }
                    val ssdpIps = RouterDiscoveryService.discoverViaSsdp()
                    for (ip in ssdpIps) {
                        if (!discovered.contains(ip)) {
                            discovered.add(ip)
                        }
                    }
                }

                _uiState.update { 
                    it.copy(
                        isScanning = false,
                        discoveredRouters = discovered.toList(),
                        scanStatusMessage = if (discovered.isNotEmpty()) {
                            "Scan complete. Found ${discovered.size} router(s)."
                        } else {
                            "No router detected on this Wi-Fi."
                        },
                        errorMessage = if (discovered.isEmpty()) "No router detected on this Wi-Fi. Please enter IP manually." else null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isScanning = false,
                        errorMessage = "Scan failed: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    fun selectRouter(ip: String) {
        credentialStore.saveRouterIp(ip)
        credentialStore.setOnboardingCompleted(true)
        _uiState.update {
            it.copy(
                ipAddress = ip,
                currentStep = LoginStep.CREDENTIALS,
                errorMessage = null
            )
        }
    }

    fun updateStep(step: LoginStep) {
        _uiState.update { it.copy(currentStep = step, errorMessage = null) }
    }

    fun testManualIp(ip: String) {
        if (ip.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "IP Address is required") }
            return
        }
        if (RouterAddressValidator.normalize(ip) == null) {
            _uiState.update { it.copy(errorMessage = "Invalid IP Address or Hostname format") }
            return
        }
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                // Resolve the working scheme as well (HTTP or HTTPS), so the
                // saved address matches what the router actually serves.
                val resolvedAddress = RouterDiscoveryService.resolveRouterBaseUrl(ip)
                if (resolvedAddress != null) {
                    credentialStore.saveRouterIp(resolvedAddress)
                    credentialStore.setOnboardingCompleted(true)
                    _uiState.update {
                        it.copy(
                            ipAddress = resolvedAddress,
                            isLoading = false,
                            currentStep = LoginStep.CREDENTIALS
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "The IP address entered does not appear to run Padavan firmware."
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Connection test failed: ${e.localizedMessage}"
                    )
                }
            }
        }
    }
}

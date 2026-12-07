# Padavan Control App - Technical Documentation and Security Overview

Welcome to the Padavan Control repository. This app is a native, modern Android companion application built in Jetpack Compose, designed to monitor and manage routers running the custom Padavan Firmware (specifically tested and optimized for the Newifi3 D2 router).

This document details the architecture, core codebase functionality, security precautions, tested hardware, and hardware-backed storage mechanisms built into the application to ensure secure, reliable administrative access.

## Fork changes

This fork adds:

- Local `/24` subnet scanning, so an AP-mode Padavan router is found even when it is not the DHCP gateway.
- Name-agnostic detection: any `index.asp` protected by HTTP Basic auth, or identified as `httpd`/Padavan-compatible, is listed.
- Correct router name/IP display after discovery and login.
- Correct 2.4 GHz / 5 GHz / wired device classification.
- Model-aware port count (4 ports on RM-AC2100, 5 on Newifi D2).
- Gentle subnet discovery that avoids disrupting router DNS/DHCP on weak hardware.
- Fixed action buttons that the router was silently ignoring: Wi-Fi radio toggles, device block/unblock, factory reset, NVRAM/storage commit, and wireless settings saves (SSID/password, guest, bridge, RADIUS, MAC filter).
- Manual IP and the saved router address continue to work as before.

---

## Table of Contents
1. Core Functionality
2. Tested Hardware and Kernel Versions
3. Codebase Architecture and Structure
4. Security Architecture and Precautions
   - Encrypted Credentials Storage
   - Safe Keystore Desync Recovery
   - Dynamic 401 Session Interceptor
   - TLS/HTTPS and Trust Verification
5. Settings Application and Persistence
6. Permissions and Best Practices

---

## Core Functionality

The Padavan Control app provides a mobile administration panel that interfaces directly with the router's web backend. Key features include:

* **Real-time System Monitoring**: Pulls CPU load, RAM usage, active connections, uptime, and network interface traffic statistics.
* **Client Control**: Scans connected clients, identifies current connections (wired vs. 2.4G/5G wireless), and allows blocking/unblocking specific clients by MAC address.
* **Advanced Networking Rules**: Configures Wireless settings (SSIDs, guest networks, transmission power, professional configurations), LAN configurations (DHCP servers, static routes, IPTV), and WAN configurations (PPPoE/DHCP connections, Port Forwarding, DDNS).
* **Security and Firewall**: Configures URL keywords filtering, MAC address filter lists, and service filters.
* **Developer Shell Console**: Executes shell commands and returns output dynamically from the router console.
* **Custom Scripts Manager**: View, edit, and apply startup scripts, post-WAN scripts, firewall rules, and shutdown scripts.

---

## Tested Hardware and Kernel Versions

The companion application has been compiled, tested, and verified against custom Padavan firmware builds deployed on the following hardware:

* **Tested Router Model**: Newifi3 D2 (Lenovo Newifi 3 D2 / NEWIFI3 / NEWIFI)
* **Supported Kernel Versions**:
  - **Linux Kernel 3.4 (Hanwckf baseline)**: Optimized with vb1980 KVR roaming patch (802.11k/v/r).
  - **Linux Kernel 4.4 (MeIsReallyBa baseline)**: Modern kernel version with WireGuard support and updated network stacks.

---

## Codebase Architecture and Structure

The codebase is built on Jetpack Compose for UI components, Retrofit2 with OkHttp for API requests, and Coroutines + Flow for asynchronous, non-blocking data operations.

```
PadavanControl/app/src/main/java/com/example/padavancontrol/
├── MainActivity.kt               # Main entrypoint, handles WorkManager scheduling and permissions
├── Navigation.kt                 # Navigation controller, routes between Login, Dashboard, and settings
├── NavigationKeys.kt             # Navigation keys and screen definitions
├── data/
│   ├── CredentialStore.kt        # Jetpack EncryptedSharedPreferences storage
│   ├── PadavanRepository.kt      # Main repository handling logic, caching, and background tasks
│   └── SettingsDataStore.kt      # System/App settings data store
├── network/
│   ├── BasicAuthInterceptor.kt   # Injects HTTP Basic Authentication headers dynamically
│   ├── PadavanApiService.kt      # Retrofit endpoint interfaces
│   ├── PadavanResponseParser.kt  # Custom HTML/Regex response parser
│   └── RetrofitClient.kt         # OkHttp client builder and network configurations
└── ui/
    ├── theme/                    # Material Design styles, typography, and dark/light color schemes
    ├── components/               # Shared UI elements (Breadcrumbs, forms, widgets)
    ├── screens/                  # Layouts (Dashboard, Settings, Login, and Advanced settings)
    └── viewmodels/               # State holders mapping business logic to UI screens
```

---

## Security Architecture and Precautions

Given that this application manages core home network infrastructure, security is integrated into every layer of the app.

### 1. Encrypted Credentials Storage (Jetpack Security)
To authenticate requests, the app must store the router's admin username and password. Plaintext storage is highly vulnerable to extraction attacks. 

Instead, the app uses Android Jetpack Security (`androidx.security.crypto.EncryptedSharedPreferences`) to protect user data:
* **Hardware-Backed Encryption**: The app uses `MasterKey.Builder` to build a 256-bit AES Master Key. This key is generated and stored securely inside the Android system Keystore, utilizing hardware-backed storage (such as StrongBox or Trusted Execution Environment) where supported by the device.
* **Double-Encryption Layer**: 
  - Pref Keys are encrypted using AES-256-SIV.
  - Pref Values (like passwords and usernames) are encrypted using AES-256-GCM.
* **Zero-Plaintext Leakage**: The data is never written in plaintext to the application sandbox XML settings files.

### 2. Safe Keystore Desync Recovery
Android Keystore can sometimes desynchronize or throw decryption errors (e.g., if a backup is restored on a different device or after system upgrades, triggering an `AEADBadTagException` or `GeneralSecurityException`). In many apps, this causes immediate startup crashes.

Padavan Control handles this gracefully:
```kotlin
private val sharedPreferences: SharedPreferences = try {
    createEncryptedSharedPreferences(context, masterKey)
} catch (e: Exception) {
    e.printStackTrace()
    try {
        // Clear corrupt files from filesystem safely
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            context.deleteSharedPreferences("secure_padavan_prefs")
        } else {
            val sharedPrefsFile = java.io.File(context.filesDir.parent, "shared_prefs/secure_padavan_prefs.xml")
            if (sharedPrefsFile.exists()) { sharedPrefsFile.delete() }
        }
    } catch (delEx: Exception) {
        delEx.printStackTrace()
    }
    // Reinitialize a fresh secure preferences storage
    createEncryptedSharedPreferences(context, masterKey)
}
```
* **Resiliency**: Instead of crashing, the app detects key corruption, deletes the unreadable encrypted files, and falls back to a clean state, prompting the user to safely re-authenticate.

### 3. Origin-Bound Authentication and 401 Handling

If admin credentials on the router are changed elsewhere, or credentials expire, the app prevents polling loops that could spam the router:

* **Interception**: `BasicAuthInterceptor` appends Basic credentials, plus a same-origin `Referer` and `Origin`, only for the configured router origin. Recent Padavan builds reject state-changing POSTs from native clients with `403 Cross-origin request rejected` when those headers are missing.
* **Challenge Handling**: `BasicAuthenticator` retries an unauthenticated challenge once, and never sends credentials to a different scheme, host, or port.
* **Auto-Logout Event**: A terminal HTTP 401 fires an event through `RetrofitClient.unauthorizedEvents`.
* **Credentials Cleared**: The navigation stack listens for that event, clears the stored credentials, resets the backstack, and redirects to Login. It deliberately does not clear remembered credentials while the user is already on the Login screen.

### 4. TLS/HTTPS Trust Verification

* **Dynamic Protocols**: The network engine determines whether to use `https://` or `http://` from the configured router address.
* **Trust-On-First-Use Pinning**: Publicly trusted certificates are accepted normally. For a Padavan self-signed certificate, the SHA-256 fingerprint is pinned per host on first use; later connections must present the same certificate. There is no trust-all `X509TrustManager`.
* **Certificate Recovery**: After a router reflash or certificate regeneration, use **Settings → Reset trusted certificates**. The next HTTPS connection will trust and pin the new certificate.
* > [!WARNING]
  > Trust-on-first-use still relies on the first connection being made on a trusted network. Pair the app with the router over a trusted Wi-Fi network to avoid a first-use Man-in-the-Middle attack.

---

## Settings Application and Persistence

Padavan applies settings through `start_apply.htm`, which validates the posted fields, writes changed NVRAM values, commits them with `asus_nvram_commit()`, and restarts affected services. The app validates the generated JavaScript response markers (`done_committing`, `done_validating`, `no_changes_and_no_committing`) because Padavan usually returns HTTP 200 even when nothing was changed or a request was rejected.

Group-table additions and deletions only update the pending group table. The app follows those with the same ` Restart ` request used by the stock web UI, which makes Padavan consume the pending group marker, restart the owning service, and commit the change.

For explicit persistence, the app can call `CommitFlash` through `apply.cgi`; its JSON response is accepted only when `sys_result` is `0`.

---

## Permissions and Best Practices

To run securely, the application requests minimum platform permissions:
1. **Network State (`ACCESS_NETWORK_STATE` / `INTERNET`)**: Needed to communicate with the router over local subnet and cellular VPNs.
2. **Post Notifications (`POST_NOTIFICATIONS`)**: On Android 13+ (Tiramisu), requested on startup to alert the user about background monitoring alerts (e.g., client disconnects or CPU overload thresholds).
3. **Background Worker Constraints**: The WorkManager service (`RouterMonitorWorker`) runs tasks only when the device is actively connected to a network, preventing unnecessary CPU and battery drain when offline.

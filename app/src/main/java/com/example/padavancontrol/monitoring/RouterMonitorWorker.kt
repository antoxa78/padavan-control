package com.example.padavancontrol.monitoring

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.padavancontrol.data.CredentialStore
import com.example.padavancontrol.data.DefaultPadavanRepository
import com.example.padavancontrol.data.SettingsDataStore
import com.example.padavancontrol.network.LocalNetworkAccess
import kotlinx.coroutines.flow.first

class RouterMonitorWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val settingsDataStore = SettingsDataStore(context)

        // Check if monitoring is enabled
        val isEnabled = settingsDataStore.isMonitoringEnabled().first()
        if (!isEnabled) {
            return Result.success()
        }

        val credentialStore = CredentialStore(context)

        // Background monitoring can only authenticate with a persisted
        // password. A fresh CredentialStore inside the worker has no
        // in-memory session password, so running with "Remember Credentials"
        // disabled would produce false "router offline" alerts on every run.
        if (!credentialStore.isRememberCredentials() || credentialStore.getPassword().isEmpty()) {
            return Result.success()
        }

        // Android 17 blocks local-network access without this permission;
        // don't report the router as offline when the app simply lacks access.
        if (!LocalNetworkAccess.isGranted(context)) {
            return Result.success()
        }

        val repository = DefaultPadavanRepository(credentialStore)
        val notificationHelper = NotificationHelper(context)

        var hasFailure = false
        var failureMessage = ""

        try {
            // 1. Fetch system status (for temperature alerts)
            repository.getSystemStatus().collect { statusResult ->
                statusResult.onSuccess { status ->
                    val shouldNotifyTemp = settingsDataStore.isNotifyHighTemp().first()
                    val threshold = settingsDataStore.getHighTempThreshold().first()
                    val cpuTemp = status.cpuTemp ?: 0f
                    val isHot = shouldNotifyTemp && cpuTemp > threshold
                    val wasHot = settingsDataStore.isHighTempAlertActive().first()

                    if (isHot && !wasHot) {
                        notificationHelper.showNotification(
                            "High CPU Temperature Alert 🌡️",
                            "Your router CPU temperature is extremely high: ${status.cpuTemp} (Threshold: $threshold°C)",
                            NotificationHelper.NOTIFICATION_ID_TEMPERATURE
                        )
                    }
                    if (isHot != wasHot) {
                        settingsDataStore.setHighTempAlertActive(isHot)
                    }
                }.onFailure { exception ->
                    hasFailure = true
                    failureMessage = exception.message ?: "Failed to fetch system status"
                }
            }

            // 2. Fetch WAN status (for connection alerts)
            if (!hasFailure) {
                repository.getWanStatus().collect { wanResult ->
                    wanResult.onSuccess { wan ->
                        val lastWanIp = settingsDataStore.getLastKnownWanIp().first()
                        val currentWanIp = wan.wanIp

                        val shouldNotifyWan = settingsDataStore.isNotifyWanDisconnect().first()

                        if (shouldNotifyWan) {
                            val wasConnected = !lastWanIp.isNullOrEmpty() && lastWanIp != "0.0.0.0"
                            val isConnected = currentWanIp.isNotEmpty() && currentWanIp != "0.0.0.0"
                            when {
                                // Only alert on the transition into a disconnected
                                // state; otherwise the same alert fires every run.
                                !isConnected && wasConnected -> {
                                    notificationHelper.showNotification(
                                        "WAN Connection Disconnected 🔴",
                                        "The internet gateway connection was lost. External IP is empty.",
                                        NotificationHelper.NOTIFICATION_ID_WAN
                                    )
                                }
                                // Recovered from a known disconnected state, or
                                // the router obtained a different external IP.
                                isConnected && !lastWanIp.isNullOrEmpty() &&
                                    (!wasConnected || lastWanIp != currentWanIp) -> {
                                    notificationHelper.showNotification(
                                        "WAN Connection Reassigned 🌐",
                                        "The internet connection is restored! External IP: $currentWanIp",
                                        NotificationHelper.NOTIFICATION_ID_WAN
                                    )
                                }
                            }
                        }

                        // Persist current WAN IP
                        settingsDataStore.saveLastKnownWanIp(currentWanIp)
                    }.onFailure { exception ->
                        hasFailure = true
                        failureMessage = exception.message ?: "Failed to fetch WAN status"
                    }
                }
            }

            // 3. Fetch active LAN clients (for new device alerts)
            if (!hasFailure) {
                repository.getLanClients().collect { clientsResult ->
                    clientsResult.onSuccess { clients ->
                        val lastDeviceMacs = settingsDataStore.getLastKnownDeviceMacs().first()
                        val currentDeviceMacs = clients.map { it.macAddress }.toSet()

                        val shouldNotifyNewDevice = settingsDataStore.isNotifyNewDevice().first()

                        if (shouldNotifyNewDevice && lastDeviceMacs.isNotEmpty()) {
                            val newDevices = clients.filter { it.macAddress !in lastDeviceMacs }
                            for (dev in newDevices) {
                                val name = dev.hostname.ifEmpty { dev.ipAddress }
                                notificationHelper.showNotification(
                                    "New Device Connected 📱",
                                    "Device '$name' (${dev.macAddress}) has joined the network.",
                                    NotificationHelper.NOTIFICATION_ID_DEVICE_BASE +
                                        (dev.macAddress.hashCode() and 0x00FFFFFF)
                                )
                            }
                        }

                        // Persist current devices MACs
                        settingsDataStore.saveLastKnownDeviceMacs(currentDeviceMacs)
                    }.onFailure { exception ->
                        hasFailure = true
                        failureMessage = exception.message ?: "Failed to fetch LAN clients"
                    }
                }
            }

            val lastOnline = settingsDataStore.getLastKnownOnline().first() ?: true
            val isAuthFailure = hasFailure && listOf(
                "401",
                "403",
                "407",
                "unauthorized",
                "forbidden"
            ).any { failureMessage.contains(it, ignoreCase = true) }

            if (hasFailure) {
                if (isAuthFailure) {
                    // Wrong/absent credentials will not fix themselves by
                    // retrying; do not report the router as offline.
                    return Result.success()
                }
                if (lastOnline) {
                    notificationHelper.showNotification(
                        "Router Connection Offline 🔴",
                        "Cannot connect to the router at ${repository.getRouterIp()}. Please check your connection.",
                        NotificationHelper.NOTIFICATION_ID_ROUTER
                    )
                    settingsDataStore.saveLastKnownOnline(false)
                }
                // Periodic work already runs again on the configured interval.
                // Retrying would use WorkManager's short backoff and could poll
                // far more often than the user selected.
                return Result.success()
            } else {
                if (!lastOnline) {
                    notificationHelper.showNotification(
                        "Router Connection Online 🟢",
                        "Connected to the router at ${repository.getRouterIp()}.",
                        NotificationHelper.NOTIFICATION_ID_ROUTER
                    )
                }
                settingsDataStore.saveLastKnownOnline(true)
                return Result.success()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Let the periodic schedule decide when to try again; Result.retry
            // would bypass the user's selected interval.
            return Result.success()
        }
    }
}

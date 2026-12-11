package com.example.padavancontrol.data

import com.example.padavancontrol.data.models.LanClient
import com.example.padavancontrol.data.models.MibCounters
import com.example.padavancontrol.data.models.EthernetPortInfo
import com.example.padavancontrol.data.models.PortLink
import com.example.padavancontrol.data.models.SystemStatus
import com.example.padavancontrol.data.models.WanStatus
import com.example.padavancontrol.data.models.WirelessConfig
import com.example.padavancontrol.data.models.FirewallConfig
import com.example.padavancontrol.data.models.UsbShareConfig
import com.example.padavancontrol.data.models.UsbCapabilities
import com.example.padavancontrol.data.models.FolderPermission
import com.example.padavancontrol.data.models.ShareNode
import com.example.padavancontrol.data.models.ServiceFilterRule
import com.example.padavancontrol.data.models.MacFilterRule
import com.example.padavancontrol.data.models.AdminConfig
import com.example.padavancontrol.data.models.ScriptConfig
import com.example.padavancontrol.data.models.VpnConfig
import com.example.padavancontrol.data.models.AdblockConfig
import com.example.padavancontrol.data.models.AdblockPage
import com.example.padavancontrol.network.PadavanApiService
import com.example.padavancontrol.network.PadavanResponseParser
import com.example.padavancontrol.network.RetrofitClient
import com.example.padavancontrol.network.toPadavanMac
import okhttp3.ResponseBody
import okhttp3.MultipartBody
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

interface PadavanRepository {
    suspend fun checkLogin(ip: String, user: String, pass: String, remember: Boolean = true): Boolean
    suspend fun refreshRouterIdentity(): Boolean
    fun getSystemStatus(): Flow<Result<SystemStatus>>
    fun getWanStatus(): Flow<Result<WanStatus>>
    fun getLanClients(): Flow<Result<List<LanClient>>>
    fun getTrafficStats(): Flow<Result<Map<String, Pair<Long, Long>>>>
    fun getLanLinks(): Flow<Result<List<PortLink>>>
    fun getSystemLogs(): Flow<Result<String>>
    suspend fun clearSystemLogs(): Boolean
    suspend fun executeCommand(cmd: String, waitForCompletion: Boolean = false): String
    suspend fun commitFlash(): Boolean
    suspend fun rebootRouter(): Boolean
    suspend fun shutdownRouter(): Boolean
    suspend fun toggleWifi2G(enable: Boolean): Boolean
    suspend fun toggleWifi5G(enable: Boolean): Boolean
    suspend fun blockClient(macAddress: String): Boolean
    suspend fun unblockClient(index: Int): Boolean
    fun getWirelessConfig(page: String, is5GHz: Boolean): Flow<Result<WirelessConfig>>
    suspend fun saveWirelessConfig(page: String, config: WirelessConfig, is5GHz: Boolean): Boolean
    fun getLanConfig(page: String): Flow<Result<com.example.padavancontrol.data.models.LanConfig>>
    suspend fun saveLanConfig(page: String, config: com.example.padavancontrol.data.models.LanConfig): Boolean
    fun getWanConfig(page: String, forceRefresh: Boolean = false): Flow<Result<com.example.padavancontrol.data.models.WanConfig>>
    suspend fun saveWanConfig(page: String, config: com.example.padavancontrol.data.models.WanConfig): Boolean
    suspend fun addStaticLease(mac: String, ip: String, name: String): Boolean
    suspend fun deleteStaticLease(index: Int): Boolean
    suspend fun addStaticRoute(dest: String, mask: String, gw: String, metric: Int, iface: String): Boolean
    suspend fun deleteStaticRoute(index: Int): Boolean
    suspend fun addPortForwardRule(rule: com.example.padavancontrol.data.models.PortForwardRule): Boolean
    suspend fun deletePortForwardRule(index: Int): Boolean
    suspend fun sendWolPacket(mac: String): Boolean
    fun getAdblockPage(): Flow<Result<AdblockPage>>
    suspend fun applyAdblock(config: AdblockConfig, actionScript: String, pauseMinutes: Int? = null): Boolean
    fun getFirewallConfig(page: String): Flow<Result<FirewallConfig>>
    suspend fun saveFirewallConfig(page: String, config: FirewallConfig): Boolean
    fun getUsbShareConfig(page: String): Flow<Result<UsbShareConfig>>
    suspend fun saveUsbShareConfig(page: String, config: UsbShareConfig): Boolean
    suspend fun getUsbCapabilities(): UsbCapabilities?
    fun getShareTree(layerOrder: String): Flow<Result<List<ShareNode>>>
    suspend fun createUsbAccount(account: String, pass: String): Boolean
    suspend fun deleteUsbAccount(account: String): Boolean
    suspend fun modifyUsbAccount(account: String, newAccount: String, newPass: String): Boolean
    suspend fun createUsbFolder(pool: String, folder: String): Boolean
    suspend fun deleteUsbFolder(pool: String, folder: String): Boolean
    suspend fun modifyUsbFolder(pool: String, folder: String, newFolder: String): Boolean
    suspend fun setUsbPermission(account: String, pool: String, folder: String, protocol: String, permission: String): Boolean
    suspend fun addServiceFilterRule(rule: ServiceFilterRule): Boolean
    suspend fun deleteServiceFilterRule(index: Int): Boolean
    suspend fun addUrlKeyword(keyword: String): Boolean
    suspend fun deleteUrlKeyword(index: Int): Boolean
    suspend fun addMacFilterRule(rule: MacFilterRule): Boolean
    suspend fun deleteMacFilterRule(index: Int): Boolean
    fun getRouterIp(): String
    suspend fun commitFlash(action: String): Boolean
    suspend fun restoreNvramDefaults(): Boolean
    suspend fun restoreStorageDefaults(): Boolean
    suspend fun downloadSettingsBackup(model: String): okhttp3.ResponseBody?
    suspend fun downloadStorageBackup(model: String): okhttp3.ResponseBody?
    suspend fun uploadSettingsBackup(file: okhttp3.MultipartBody.Part): Boolean
    suspend fun uploadStorageBackup(file: okhttp3.MultipartBody.Part): Boolean
    suspend fun uploadFirmwareUpgrade(file: okhttp3.MultipartBody.Part): Boolean
    fun getAdminConfig(page: String): Flow<Result<AdminConfig>>
    suspend fun saveAdminConfig(page: String, config: AdminConfig): Boolean
    fun getScriptConfig(page: String): Flow<Result<ScriptConfig>>
    suspend fun saveScriptConfig(page: String, config: ScriptConfig): Boolean
    fun scanWifiNetworks(is5GHz: Boolean): Flow<Result<List<com.example.padavancontrol.data.models.WifiNetwork>>>
    fun getHardwareInfo(): Flow<Result<com.example.padavancontrol.data.models.HardwareInfoData>>
    fun getVpnConfig(): Flow<Result<VpnConfig>>
    suspend fun saveVpnConfig(config: VpnConfig): Boolean
    fun cancelActiveWork()
}

class DefaultPadavanRepository(
    private val credentialStore: CredentialStore
) : PadavanRepository {

    private var cachedWireless2g = WirelessConfig()
    private var cachedWireless5g = WirelessConfig()
    private var cachedLan = com.example.padavancontrol.data.models.LanConfig()
    private var cachedWan = com.example.padavancontrol.data.models.WanConfig()
    private var cachedFirewall = FirewallConfig()
    private var cachedUsbShare = UsbShareConfig()
    private var cachedUsbCapabilities: UsbCapabilities? = null
    private var cachedAdmin = AdminConfig()
    private var cachedScript = ScriptConfig()
    private var cachedVpn = VpnConfig()

    private val loadedWanPages = Collections.synchronizedSet(mutableSetOf<String>())
    private val activeFetches = ConcurrentHashMap<String, Deferred<com.example.padavancontrol.data.models.WanConfig?>>()
    private val repositoryScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val bandStatusMutex = Mutex()
    private var cachedW2gStatusHtml = ""
    private var cachedW5gStatusHtml = ""
    private var bandStatusFetchedAt = 0L
    private val bandStatusTtlMs = 30_000L

    private val wanPages = listOf(
        "Advanced_WAN_Content.asp",
        "Advanced_IPv6_Content.asp",
        "Advanced_VirtualServer_Content.asp",
        "Advanced_Exposed_Content.asp",
        "Advanced_DDNS_Content.asp"
    )

    private fun clearAllCaches() {
        cachedWireless2g = WirelessConfig()
        cachedWireless5g = WirelessConfig()
        cachedLan = com.example.padavancontrol.data.models.LanConfig()
        cachedWan = com.example.padavancontrol.data.models.WanConfig()
        cachedFirewall = FirewallConfig()
        cachedUsbShare = UsbShareConfig()
        cachedUsbCapabilities = null
        cachedAdmin = AdminConfig()
        cachedScript = ScriptConfig()
        cachedVpn = VpnConfig()
        loadedWanPages.clear()
        activeFetches.forEach { (_, deferred) -> deferred.cancel() }
        activeFetches.clear()
        cachedW2gStatusHtml = ""
        cachedW5gStatusHtml = ""
        bandStatusFetchedAt = 0L
    }

    private var prevCpuTotal = 0L
    private var prevCpuBusy = 0L
    private var prevCpuUserTicks = 0L
    private var prevCpuSysTicks = 0L
    private var prevCpuNiceTicks = 0L
    private var prevCpuIdleTicks = 0L
    private var prevCpuIrqTicks = 0L
    private var prevCpuSirqTicks = 0L

    private fun getService(): PadavanApiService {
        RetrofitClient.initialize(
            ipAddress = credentialStore.getRouterIp(),
            usernameProvider = { credentialStore.getUsername() },
            passwordProvider = { credentialStore.getPassword() },
            certificatePinStore = credentialStore
        )
        return RetrofitClient.getApiService()
    }

    override suspend fun checkLogin(ip: String, user: String, pass: String, remember: Boolean): Boolean {
        return try {
            performLogin(ip, user, pass, remember)
        } catch (e: IllegalStateException) {
            throw e // Re-throw to be caught by ViewModel
        } catch (e: java.io.IOException) {
            // A saved bare address may point at a router whose web UI is
            // HTTPS-only. Retry once over TLS; a successful login persists the
            // resolved address, so later calls use it directly.
            val httpsAddress = httpsVariantOf(ip) ?: throw e
            performLogin(httpsAddress, user, pass, remember)
        }
    }

    private suspend fun performLogin(ip: String, user: String, pass: String, remember: Boolean): Boolean {
        RetrofitClient.initialize(
            ipAddress = ip,
            usernameProvider = { user },
            passwordProvider = { pass },
            certificatePinStore = credentialStore
        )
        val response = RetrofitClient.getApiService().checkLogin()
        if (response.isSuccessful) {
            val bodyStr = response.body() ?: ""
            if (PadavanResponseParser.isAnotherSessionPage(bodyStr) ||
                bodyStr.contains("You cannot Login unless logout another user first", ignoreCase = true)
            ) {
                throw IllegalStateException("Another device is currently logged in. Please log out from the other device first.")
            }
            if (!PadavanResponseParser.isPadavanAdminPage(bodyStr)) {
                // A captive portal, proxy, or expired-session placeholder can
                // answer 200 without being the router UI. Do not persist its
                // address or credentials.
                return false
            }

            // Parse and save hardware model product_id
            val hardwareModel = PadavanResponseParser.parseHardwareModel(bodyStr) ?: "UNKNOWN"
            credentialStore.saveHardwareModel(hardwareModel)

            // Save the router's display name (model from index.asp, or
            // the configured computer name when the page exposes it).
            PadavanResponseParser.parseRouterName(bodyStr)?.let { routerName ->
                credentialStore.saveRouterName(routerName)
            }

            credentialStore.saveCredentials(
                user,
                ip,
                pass,
                remember,
                credentialStore.isUseBiometric()
            )
            clearAllCaches()
            return true
        }
        return false
    }

    /** Turns a bare IP/hostname into its HTTPS form, if one was supplied. */
    private fun httpsVariantOf(ip: String): String? {
        val trimmed = ip.trim()
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return null
        }
        val authority = trimmed.trimEnd('/').substringBefore('/')
        return if (authority.isBlank()) null else "https://$authority"
    }

    override suspend fun refreshRouterIdentity(): Boolean {
        return try {
            val response = getService().checkLogin()
            if (response.isSuccessful) {
                val bodyStr = response.body() ?: return false
                if (!PadavanResponseParser.isPadavanAdminPage(bodyStr)) return false
                PadavanResponseParser.parseHardwareModel(bodyStr)?.let { model ->
                    credentialStore.saveHardwareModel(model)
                }
                PadavanResponseParser.parseRouterName(bodyStr)?.let { name ->
                    credentialStore.saveRouterName(name)
                }
                true
            } else {
                false
            }
        } catch (e: Exception) {
            // Keep the previously stored identity if the router is unreachable.
            false
        }
    }

    override fun getSystemStatus(): Flow<Result<SystemStatus>> = flow {
        try {
            val response = getService().getSystemStatusData()
            if (response.isSuccessful && response.body() != null) {
                val status = PadavanResponseParser.parseSystemStatus(response.body()!!)
                if (status != null) {
                    val deltaTotal = status.cpuTotal - prevCpuTotal
                    val deltaBusy = status.cpuBusy - prevCpuBusy
                    val deltaUser = status.cpuUserTicks - prevCpuUserTicks
                    val deltaSys = status.cpuSysTicks - prevCpuSysTicks
                    val deltaNice = status.cpuNiceTicks - prevCpuNiceTicks
                    val deltaIdle = status.cpuIdleTicks - prevCpuIdleTicks
                    val deltaIrq = status.cpuIrqTicks - prevCpuIrqTicks
                    val deltaSirq = status.cpuSirqTicks - prevCpuSirqTicks

                    fun calcPercent(deltaVal: Long): Int {
                        return if (prevCpuTotal > 0L && deltaTotal > 0L) {
                            (deltaVal * 100 / deltaTotal).coerceIn(0, 100).toInt()
                        } else {
                            0
                        }
                    }

                    val finalCpuUsage = calcPercent(deltaBusy)
                    val userPercent = calcPercent(deltaUser)
                    val sysPercent = calcPercent(deltaSys)
                    val nicePercent = calcPercent(deltaNice)
                    val idlePercent = if (prevCpuTotal > 0L && deltaTotal > 0L) {
                        calcPercent(deltaIdle)
                    } else {
                        100
                    }
                    val irqPercent = calcPercent(deltaIrq)
                    val sirqPercent = calcPercent(deltaSirq)

                    prevCpuTotal = status.cpuTotal
                    prevCpuBusy = status.cpuBusy
                    prevCpuUserTicks = status.cpuUserTicks
                    prevCpuSysTicks = status.cpuSysTicks
                    prevCpuNiceTicks = status.cpuNiceTicks
                    prevCpuIdleTicks = status.cpuIdleTicks
                    prevCpuIrqTicks = status.cpuIrqTicks
                    prevCpuSirqTicks = status.cpuSirqTicks

                    val updatedStatus = status.copy(
                        cpuUsage = finalCpuUsage,
                        cpuBusyPercent = finalCpuUsage,
                        cpuUserPercent = userPercent,
                        cpuSysPercent = sysPercent,
                        cpuNicePercent = nicePercent,
                        cpuIdlePercent = idlePercent,
                        cpuIrqPercent = irqPercent,
                        cpuSirqPercent = sirqPercent
                    )
                    emit(Result.success(updatedStatus))
                } else {
                    emit(Result.failure(IOException("Failed to parse system status")))
                }
            } else {
                emit(Result.failure(IOException("HTTP Error: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    override fun getWanStatus(): Flow<Result<WanStatus>> = flow {
        try {
            val response = getService().getWanLinkStatus()
            if (response.isSuccessful && response.body() != null) {
                val status = PadavanResponseParser.parseWanStatus(response.body()!!)
                if (status != null) {
                    emit(Result.success(status))
                } else {
                    emit(Result.failure(IOException("Failed to parse WAN status")))
                }
            } else {
                emit(Result.failure(IOException("HTTP Error: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Fetches the per-band station pages at most once every 30 seconds. The
     * wireless map embedded in `device-map/clients.asp` is enough to know a
     * client is wireless; these pages only add band information, so polling
     * them every 5 seconds is unnecessary.
     */
    private suspend fun getBandStatusPages(): Pair<String, String> = bandStatusMutex.withLock {
        val now = System.currentTimeMillis()
        if (bandStatusFetchedAt > 0 && now - bandStatusFetchedAt < bandStatusTtlMs) {
            return@withLock cachedW2gStatusHtml to cachedW5gStatusHtml
        }

        val (w2gHtml, w5gHtml) = coroutineScope {
            val w2gDeferred = async {
                try {
                    val response = getService().getPageContent("Main_WStatus2g_Content.asp")
                    if (response.isSuccessful) response.body() ?: "" else ""
                } catch (e: Exception) {
                    ""
                }
            }
            val w5gDeferred = async {
                try {
                    val response = getService().getPageContent("Main_WStatus_Content.asp")
                    if (response.isSuccessful) response.body() ?: "" else ""
                } catch (e: Exception) {
                    ""
                }
            }
            w2gDeferred.await() to w5gDeferred.await()
        }

        cachedW2gStatusHtml = w2gHtml
        cachedW5gStatusHtml = w5gHtml
        bandStatusFetchedAt = System.currentTimeMillis()
        w2gHtml to w5gHtml
    }

    override fun getLanClients(): Flow<Result<List<LanClient>>> = flow {
        try {
            coroutineScope {
                val clientsDeferred = async { getService().getLanClients() }
                val bandPagesDeferred = async { getBandStatusPages() }

                val clientsResponse = clientsDeferred.await()
                val (w2gHtml, w5gHtml) = bandPagesDeferred.await()

                if (clientsResponse.isSuccessful && clientsResponse.body() != null) {
                    val clientsHtml = clientsResponse.body()!!
                    val clients = PadavanResponseParser.parseLanClients(clientsHtml, w2gHtml, w5gHtml)
                    emit(Result.success(clients))
                } else {
                    emit(Result.failure(IOException("HTTP Error: ${clientsResponse.code()}")))
                }
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    override fun getTrafficStats(): Flow<Result<Map<String, Pair<Long, Long>>>> = flow {
        try {
            val response = getService().getTrafficStats()
            if (response.isSuccessful && response.body() != null) {
                val stats = PadavanResponseParser.parseTrafficStats(response.body()!!)
                emit(Result.success(stats))
            } else {
                emit(Result.failure(IOException("HTTP Error: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun rebootRouter(): Boolean {
        return try {
            val response = getService().performAction(actionMode = " Reboot ")
            response.isSuccessful
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun shutdownRouter(): Boolean {
        return try {
            val response = getService().performAction(actionMode = " Shutdown ")
            response.isSuccessful
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun toggleWifi2G(enable: Boolean): Boolean {
        return try {
            val radioVal = if (enable) "1" else "0"
            // The radio flag is only written to NVRAM when its service is
            // listed in sid_list; without it the router silently ignores
            // rt_radio_x. The wifi restart itself is triggered by the
            // EVM_RESTART_WIFI2 event mask once the value changes.
            val fields = mapOf(
                "action_mode" to " Apply ",
                "current_page" to "index.asp",
                "next_page" to "",
                "sid_list" to "WLANConfig11b;",
                "rt_radio_x" to radioVal
            )
            applySettingsAndVerify(fields)
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun toggleWifi5G(enable: Boolean): Boolean {
        return try {
            val radioVal = if (enable) "1" else "0"
            val fields = mapOf(
                "action_mode" to " Apply ",
                "current_page" to "index.asp",
                "next_page" to "",
                "sid_list" to "WLANConfig11a;",
                "wl_radio_x" to radioVal
            )
            applySettingsAndVerify(fields)
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override fun getLanLinks(): Flow<Result<List<PortLink>>> = flow {
        try {
            val response = getService().getLanLinkStatus()
            if (response.isSuccessful && response.body() != null) {
                val links = PadavanResponseParser.parseLanLinks(response.body()!!)
                emit(Result.success(links))
            } else {
                emit(Result.failure(IOException("HTTP Error: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    override fun getSystemLogs(): Flow<Result<String>> = flow {
        try {
            val response = getService().getSystemLogs()
            if (response.isSuccessful && response.body() != null) {
                emit(Result.success(response.body()!!))
            } else {
                emit(Result.failure(IOException("HTTP Error: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun clearSystemLogs(): Boolean {
        return try {
            getService().clearLogs().isSuccessful
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun executeCommand(cmd: String, waitForCompletion: Boolean): String {
        return try {
            // Commands that need their output append a shell completion marker
            // so the client can tell when the command has actually finished
            // instead of guessing with a fixed delay.
            val completionMarker = "__PADAVAN_CMD_DONE__"
            val commandToRun = if (waitForCompletion) "$cmd; echo $completionMarker" else cmd

            // Post command to applying queue
            val applyResponse = getService().executeCommand(systemCmd = commandToRun)
            if (!applyResponse.isSuccessful) return "Error sending command: ${applyResponse.code()}"

            if (!waitForCompletion) {
                // Fire-and-forget actions (service restarts) only need the
                // command to be queued.
                delay(500)
                val response = getService().getConsoleResponse()
                return if (response.isSuccessful) {
                    response.body()?.trim() ?: "No output returned"
                } else {
                    "Error reading command output: ${response.code()}"
                }
            }

            // Padavan writes command output incrementally to
            // console_response.asp. Poll until the completion marker appears
            // so slow commands such as `ping -c 3` are not cut off.
            var lastOutput = ""
            val deadline = System.currentTimeMillis() + 30_000L
            while (System.currentTimeMillis() < deadline) {
                delay(500)
                val response = getService().getConsoleResponse()
                if (!response.isSuccessful) {
                    return if (lastOutput.isNotEmpty()) {
                        lastOutput
                    } else {
                        "Error reading command output: ${response.code()}"
                    }
                }
                lastOutput = response.body().orEmpty()
                if (lastOutput.contains(completionMarker)) {
                    return lastOutput
                        .substringBefore(completionMarker)
                        .trim()
                        .ifEmpty { "No output returned" }
                }
            }
            lastOutput
                .replace(completionMarker, "")
                .trim()
                .ifEmpty { "No output returned" }
        } catch (e: Exception) {
            "Exception during command execution: ${e.message}"
        }
    }

    override fun getRouterIp(): String = credentialStore.getRouterIp()

    override suspend fun commitFlash(): Boolean = commitFlash("commit_all")

    override suspend fun commitFlash(action: String): Boolean {
        val nvramAction = when (action) {
            "commit_nvram" -> "commit_nvram"
            "commit_storage" -> "commit_storage"
            else -> "commit_all"
        }
        return try {
            // CommitFlash is handled by apply.cgi. Posting a raw SystemCmd
            // only queues /tmp/syscmd.sh; it isn't executed until the
            // console page is fetched, so the old implementation silently
            // did nothing. The result is reported in the JSON body, not by
            // the HTTP status.
            val response = getService().commitFlash(nvramAction = nvramAction)
            response.isSuccessful &&
                PadavanFormResponses.isCommitFlashSuccessful(response.body().orEmpty())
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun restoreNvramDefaults(): Boolean {
        return try {
            // These actions are handled by apply.cgi, not start_apply.htm
            // (start_apply.htm only processes Apply/Add/Del/Restart/Update).
            getService().performAction(actionMode = " RestoreNVRAM ").isSuccessful
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun restoreStorageDefaults(): Boolean {
        return try {
            getService().performAction(actionMode = " RestoreStorage ").isSuccessful
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun downloadSettingsBackup(model: String): ResponseBody? {
        return try {
            val response = getService().downloadSettings(model)
            if (response.isSuccessful) response.body() else null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    override suspend fun downloadStorageBackup(model: String): ResponseBody? {
        return try {
            val response = getService().downloadStorage(model)
            if (response.isSuccessful) response.body() else null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    override suspend fun uploadSettingsBackup(file: MultipartBody.Part): Boolean {
        return try {
            val response = getService().uploadSettingsBackup(file)
            response.isSuccessful &&
                PadavanFormResponses.isUploadAccepted(
                    response.body().orEmpty(),
                    "showResetBar()"
                )
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun uploadStorageBackup(file: MultipartBody.Part): Boolean {
        return try {
            val response = getService().uploadStorageBackup(file)
            response.isSuccessful &&
                PadavanFormResponses.isUploadAccepted(
                    response.body().orEmpty(),
                    "showLoadingOne()"
                )
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun uploadFirmwareUpgrade(file: MultipartBody.Part): Boolean {
        return try {
            val response = getService().uploadFirmwareUpgrade(file)
            response.isSuccessful &&
                PadavanFormResponses.isUploadAccepted(
                    response.body().orEmpty(),
                    "showUpgradeBar()"
                )
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun blockClient(macAddress: String): Boolean {
        return try {
            if (!applySettingsAndVerify(buildBlockClientFields(macAddress))) {
                return false
            }
            // Add/Del only edits the running group table. The stock page then
            // submits a Restart so the firewall is rebuilt and NVRAM committed.
            applySettingsAndVerify(buildClientMacFilterRestartFields(), requireGroupRestartCommit = true)
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun unblockClient(index: Int): Boolean {
        return try {
            if (!applySettingsAndVerify(buildUnblockClientFields(index))) {
                return false
            }
            applySettingsAndVerify(buildClientMacFilterRestartFields(), requireGroupRestartCommit = true)
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override fun getWirelessConfig(page: String, is5GHz: Boolean): Flow<Result<WirelessConfig>> = flow {
        try {
            val response = getService().getPageContent(page)
            if (response.isSuccessful && response.body() != null) {
                val existing = if (is5GHz) cachedWireless5g else cachedWireless2g
                val config = PadavanResponseParser.parseWirelessConfig(response.body()!!, is5GHz, existing)
                if (is5GHz) cachedWireless5g = config else cachedWireless2g = config
                emit(Result.success(config))
            } else {
                emit(Result.failure(IOException("HTTP Error: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun saveWirelessConfig(page: String, config: WirelessConfig, is5GHz: Boolean): Boolean {
        return try {
            val prefix = if (is5GHz) "wl_" else "rt_"
            val sidList = if (is5GHz) "WLANConfig11a;" else "WLANConfig11b;"
            val fields = mutableMapOf<String, String>()

            fields["action_mode"] = " Apply "
            // `action_script` must stay empty. Padavan restarts the radio from
            // the event mask of the changed WLANConfig fields; there is no
            // `/tmp/restart_wifi_*` script for the web UI to invoke.
            fields["action_script"] = ""
            fields["current_page"] = page
            fields["next_page"] = ""
            fields["sid_list"] = sidList

            if (page.contains("WGuest", ignoreCase = true)) {
                fields["${prefix}guest_enable"] = if (config.guestEnabled) "1" else "0"
                fields["${prefix}guest_ssid"] = config.guestSsid
                fields["${prefix}guest_closed"] = if (config.guestClosed) "1" else "0"
                fields["${prefix}guest_lan_isolate"] = if (config.guestLanIsolate) "1" else "0"
                fields["${prefix}guest_ap_isolate"] = if (config.guestApIsolate) "1" else "0"
                fields["${prefix}guest_auth_mode"] = config.guestAuthMode
                fields["${prefix}guest_wpa_mode"] = config.guestWpaMode
                fields["${prefix}guest_crypto"] = config.guestCrypto
                fields["${prefix}guest_wpa_psk"] = config.guestWpaPsk
                fields["${prefix}guest_date_x"] = config.guestDate
                fields["${prefix}guest_time_x"] = config.guestTimeWorkweek
                fields["${prefix}guest_time2_x"] = config.guestTimeWeekend
                fields["${prefix}guest_mcs_mode"] = config.guestMcsMode
                fields["${prefix}guest_macrule"] = if (config.guestMacRule) "1" else "0"
            } else if (page.contains("WMode", ignoreCase = true)) {
                val mode = config.modeX
                fields["action_mode"] = if (mode == "1" || mode == "2") " Restart " else " Apply "
                fields["${prefix}mode_x"] = mode
                fields["${prefix}sta_wisp"] = config.staWisp
                fields["${prefix}sta_ssid"] = config.staSsid
                fields["${prefix}sta_auth_mode"] = config.staAuthMode
                fields["${prefix}sta_wpa_mode"] = config.staWpaMode
                fields["${prefix}sta_crypto"] = config.staCrypto
                fields["${prefix}sta_wpa_psk"] = config.staWpaPsk
                fields["${prefix}sta_auto"] = config.staAuto
                fields["${prefix}channel"] = config.channel
            } else if (page.contains("ACL", ignoreCase = true) || page.contains("MACFilter", ignoreCase = true)) {
                // MAC filter rules are a group list on the router, not a
                // single string field. Replace them through the group API.
                return saveWirelessAcl(page, config, is5GHz)
            } else if (page.contains("WSecurity", ignoreCase = true) || page.contains("RADIUS", ignoreCase = true)) {
                fields["sid_list"] = if (is5GHz) {
                    "WLANAuthentication11a;WLANConfig11a;"
                } else {
                    "WLANAuthentication11b;WLANConfig11b;"
                }
                fields["${prefix}radius_ipaddr"] = config.radiusIp
                fields["${prefix}radius_port"] = config.radiusPort.toString()
                fields["${prefix}radius_key"] = config.radiusKey
            } else if (page.contains("WAdvanced", ignoreCase = true) || page.contains("Professional", ignoreCase = true)) {
                fields["${prefix}IgmpSnEnable"] = if (config.igmpSnooping) "1" else "0"
                fields["${prefix}wme"] = if (config.wmmCapable) "1" else "0"
                fields["${prefix}ap_isolate"] = if (config.apIsolate) "1" else "0"
                fields["${prefix}bcn"] = config.bcnInterval.toString()
                fields["${prefix}dtim"] = config.dtimInterval.toString()
                fields["${prefix}frag"] = config.fragThresh.toString()
                fields["${prefix}rts"] = config.rtsThresh.toString()
                fields["${prefix}TxBurst"] = if (config.txBurst) "1" else "0"
                fields["${prefix}greenap"] = if (config.greenAp) "1" else "0"
                fields["${prefix}TxPower"] = config.txPower.toString()
                fields["${prefix}mcs_mode"] = config.mcsMode
                fields["${prefix}KickStaRssiLow"] = config.kickStaRssiLow.toString()
                fields["${prefix}AssocReqRssiThres"] = config.assocReqRssiThres.toString()
                fields["${prefix}country_code"] = config.countryCode
                fields["${prefix}stream_tx"] = config.streamTx
                fields["${prefix}stream_rx"] = config.streamRx
                fields["${prefix}preamble"] = config.preamble
                fields["${prefix}PktAggregate"] = if (config.pktAggregate) "1" else "0"
                fields["${prefix}HT_RDG"] = if (config.htRdg) "1" else "0"
                fields["${prefix}HT_AutoBA"] = if (config.htAutoBA) "1" else "0"
                fields["${prefix}HT_AMSDU"] = if (config.htAmsdu) "1" else "0"
                fields["${prefix}APSDCapable"] = if (config.wmmApsd) "1" else "0"
            } else {
                fields["${prefix}radio_x"] = if (config.isEnabled) "1" else "0"
                fields["${prefix}ssid"] = config.ssid
                fields["${prefix}closed"] = if (config.isClosed) "1" else "0"
                fields["${prefix}gmode"] = config.wirelessMode
                fields["${prefix}HT_BW"] = config.bandwidth
                fields["${prefix}channel"] = config.channel
                fields["${prefix}auth_mode"] = config.authMode
                fields["${prefix}wpa_mode"] = config.wpaMode
                fields["${prefix}crypto"] = config.crypto
                fields["${prefix}wpa_psk"] = config.wpaPsk
                fields["${prefix}radio_date_x"] = config.radioDate
                fields["${prefix}radio_time_x"] = config.radioTimeWorkweek
                fields["${prefix}radio_time2_x"] = config.radioTimeWeekend
                fields["${prefix}HT_EXTCHA"] = config.extChannel
                fields["${prefix}wpa_gtk_rekey"] = config.wpaGtkRekey.toString()
                fields["${prefix}mcs_mode"] = config.mcsMode
                fields["${prefix}KickStaRssiLow"] = config.kickStaRssiLow.toString()
                fields["${prefix}AssocReqRssiThres"] = config.assocReqRssiThres.toString()
                fields["${prefix}country_code"] = config.countryCode
                fields["${prefix}TxPower"] = config.txPower.toString()
            }

            val success = applySettingsAndVerify(fields)
            if (success) {
                if (is5GHz) cachedWireless5g = config else cachedWireless2g = config
                true
            } else {
                false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override fun getLanConfig(page: String): Flow<Result<com.example.padavancontrol.data.models.LanConfig>> = flow {
        try {
            val response = getService().getPageContent(page)
            if (response.isSuccessful && response.body() != null) {
                var config = PadavanResponseParser.parseLanConfig(response.body()!!, cachedLan)
                if (page.contains("Switch", ignoreCase = true)) {
                    // The switch page only stores the speed/flow selections.
                    // Live link state comes from status_lanlink.asp, which the
                    // stock page also polls separately.
                    try {
                        val linksResponse = getService().getLanLinkStatus()
                        if (linksResponse.isSuccessful) {
                            val links = PadavanResponseParser.parseLanLinks(
                                linksResponse.body().orEmpty(),
                                includeDefaultPorts = false
                            )
                            if (links.isNotEmpty()) {
                                config = config.copy(
                                    portsConfig = PadavanResponseParser.mergeSwitchPortLinks(
                                        config.portsConfig,
                                        links
                                    )
                                )
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
                cachedLan = config
                emit(Result.success(config))
            } else {
                emit(Result.failure(IOException("HTTP Error: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun saveLanConfig(page: String, config: com.example.padavancontrol.data.models.LanConfig): Boolean {
        return try {
            val fields = mutableMapOf<String, String>()
            fields["action_mode"] = " Apply "
            fields["current_page"] = page
            fields["next_page"] = ""
            
            if (page.contains("LAN", ignoreCase = true)) {
                fields["action_mode"] = " Apply "
                fields["action_script"] = ""
                fields["sid_list"] = "LANHostConfig;"
                fields["lan_ipaddr"] = config.lanIpAddr
                fields["lan_netmask"] = config.lanNetmask
                fields["lan_gateway"] = config.lanGateway
                fields["lan_stp"] = if (config.lanStp) "1" else "0"
                fields["dhcp_start"] = config.dhcpStart
                fields["dhcp_end"] = config.dhcpEnd
            } else if (page.contains("DHCP", ignoreCase = true)) {
                fields["action_mode"] = " Restart "
                fields["action_script"] = ""
                fields["sid_list"] = "LANHostConfig;"
                fields["next_page"] = "Advanced_GWStaticRoute_Content.asp"
                // Removed invalid group_id="ManualDHCPList"
                fields["lan_ipaddr"] = config.lanIpAddr
                fields["lan_netmask"] = config.lanNetmask
                fields["dhcp_enable_x"] = if (config.dhcpEnabled) "1" else "0"
                fields["lan_domain"] = config.dhcpDomain
                fields["dhcp_start"] = config.dhcpStart
                fields["dhcp_end"] = config.dhcpEnd
                fields["dhcp_lease"] = config.dhcpLease.toString()
                fields["dhcp_gateway_x"] = config.dhcpGateway
                fields["dhcp_dns1_x"] = config.dhcpDns1
                fields["dhcp_dns2_x"] = config.dhcpDns2
                fields["dhcp_dns3_x"] = config.dhcpDns3
                fields["dhcp_dnsv6_x"] = config.dhcpDnsv6
                fields["dhcp_wins_x"] = config.dhcpWins
                fields["dhcp_verbose"] = config.dhcpVerbose.toString()
                fields["dnsmasq.dnsmasq.conf"] = config.dnsmasqDnsmasqConf
                fields["dnsmasq.dhcp.conf"] = config.dnsmasqDhcpConf
                fields["dnsmasq.hosts"] = config.dnsmasqHosts
                fields["dhcp_static_x"] = if (config.dhcpStaticEnabled) "1" else "0"
                fields["dhcp_static_arp"] = if (config.dhcpStaticArp) "1" else "0"
                fields["dhcp_staticnum_x_0"] = "0"
            } else if (page.contains("IPTV", ignoreCase = true)) {
                fields["action_mode"] = " Apply "
                fields["action_script"] = ""
                fields["sid_list"] = "RouterConfig;LANHostConfig;WLANConfig11a;WLANConfig11b;"
                fields["mr_enable_x"] = if (config.mrEnable) "1" else "0"
                fields["force_igmp"] = config.forceIgmp.toString()
                fields["udpxy_enable_x"] = config.udpxyPort.toString()
                fields["xupnpd_enable_x"] = config.xupnpdPort.toString()
                fields["xupnpd_udpxy"] = if (config.xupnpdUdpxy) "1" else "0"
                fields["ether_igmp"] = if (config.igmpSnoop) "1" else "0"
                fields["ether_m2u"] = config.etherM2u.toString()
                fields["rt_IgmpSnEnable"] = config.rtIgmpSnEnable.toString()
                fields["wl_IgmpSnEnable"] = config.wlIgmpSnEnable.toString()
                fields["controlrate_broadcast"] = config.controlrateBroadcast.toString()
            } else if (page.contains("Route", ignoreCase = true)) {
                fields["action_mode"] = if (config.routeEnabled) " Restart " else " Apply "
                fields["action_script"] = ""
                fields["sid_list"] = "RouterConfig;"
                fields["group_id"] = "GWStatic"
                fields["dr_enable_x"] = if (config.useDhcpRoutes) "1" else "0"
                fields["sr_enable_x"] = if (config.routeEnabled) "1" else "0"
                fields["sr_num_x_0"] = "0"
            } else if (page.contains("Switch", ignoreCase = true)) {
                fields["action_mode"] = " Apply "
                fields["action_script"] = ""
                fields["sid_list"] = "LANHostConfig;"
                fields["ether_green"] = if (config.greenEthernet) "1" else "0"
                fields["ether_eee"] = if (config.eeeEnabled) "1" else "0"
                fields["ether_jumbo"] = config.etherJumbo.toString()
                
                config.portsConfig.forEach { portConfig ->
                    val suffix = portConfig.portName.lowercase()
                    fields["ether_flow_$suffix"] = portConfig.flowControl.toString()
                    fields["ether_link_$suffix"] = portConfig.speedDuplex.toString()
                }
            }
            
            val success = applySettingsAndVerify(fields)
            if (success) {
                cachedLan = config
                true
            } else {
                false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun addStaticLease(mac: String, ip: String, name: String): Boolean {
        return try {
            val fields = mutableMapOf<String, String>()
            fields["action_mode"] = " Add "
            fields["group_id"] = "ManualDHCPList"
            fields["current_page"] = "Advanced_DHCP_Content.asp"
            fields["next_page"] = ""
            fields["sid_list"] = "LANHostConfig;"
            fields["dhcp_staticmac_x_0"] = mac
            fields["dhcp_staticip_x_0"] = ip
            fields["dhcp_staticname_x_0"] = name

            applySettingsAndVerify(fields) &&
                restartGroup(
                    groupId = "ManualDHCPList",
                    currentPage = "Advanced_DHCP_Content.asp",
                    sidList = "LANHostConfig;"
                )
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun deleteStaticLease(index: Int): Boolean {
        return try {
            val fields = mutableMapOf<String, String>()
            fields["action_mode"] = " Del "
            fields["group_id"] = "ManualDHCPList"
            fields["current_page"] = "Advanced_DHCP_Content.asp"
            fields["next_page"] = ""
            fields["sid_list"] = "LANHostConfig;"
            fields["ManualDHCPList"] = ""
            fields["ManualDHCPList_s"] = index.toString()

            applySettingsAndVerify(fields) &&
                restartGroup(
                    groupId = "ManualDHCPList",
                    currentPage = "Advanced_DHCP_Content.asp",
                    sidList = "LANHostConfig;"
                )
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun addStaticRoute(dest: String, mask: String, gw: String, metric: Int, iface: String): Boolean {
        return try {
            applySettingsAndVerify(buildAddStaticRouteFields(dest, mask, gw, metric, iface)) &&
                applySettingsAndVerify(buildStaticRouteRestartFields(), requireGroupRestartCommit = true)
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun deleteStaticRoute(index: Int): Boolean {
        return try {
            applySettingsAndVerify(buildDeleteStaticRouteFields(index)) &&
                applySettingsAndVerify(buildStaticRouteRestartFields(), requireGroupRestartCommit = true)
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private suspend fun getOrFetchPage(page: String, forceRefresh: Boolean): com.example.padavancontrol.data.models.WanConfig? {
        if (!forceRefresh && loadedWanPages.contains(page)) {
            return cachedWan
        }

        var deferred = activeFetches[page]
        if (deferred == null || forceRefresh) {
            if (forceRefresh) {
                deferred?.cancel()
            }

            val newDeferred = repositoryScope.async {
                try {
                    val response = getService().getPageContent(page)
                    if (response.isSuccessful && response.body() != null) {
                        synchronized(this@DefaultPadavanRepository) {
                            val config = PadavanResponseParser.parseWanConfig(response.body()!!, cachedWan)
                            cachedWan = config
                            loadedWanPages.add(page)
                            config
                        }
                    } else {
                        null
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    null
                } finally {
                    activeFetches.remove(page)
                }
            }
            activeFetches[page] = newDeferred
            deferred = newDeferred
        }

        return try {
            deferred.await()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun triggerBackgroundPreFetch(currentPage: String, forceRefresh: Boolean) {
        repositoryScope.launch {
            val remainingPages = wanPages.filter { it != currentPage && (forceRefresh || !loadedWanPages.contains(it)) }
            remainingPages.forEach { page ->
                launch {
                    getOrFetchPage(page, forceRefresh = false)
                }
            }
        }
    }

    override fun getWanConfig(page: String, forceRefresh: Boolean): Flow<Result<com.example.padavancontrol.data.models.WanConfig>> = flow {
        if (!forceRefresh && loadedWanPages.contains(page)) {
            emit(Result.success(cachedWan.copy(loadProgress = 1.0f, loadStatus = "Loaded from cache")))
            repositoryScope.launch {
                getOrFetchPage(page, forceRefresh = true)
            }
            return@flow
        }

        emit(Result.success(cachedWan.copy(loadProgress = 0.1f, loadStatus = "Connecting to router gateway...")))

        emit(Result.success(cachedWan.copy(loadProgress = 0.2f, loadStatus = "Fetching active page settings...")))
        val config = getOrFetchPage(page, forceRefresh)
        if (config == null) {
            emit(Result.failure(IOException("Failed to fetch WAN configuration for $page")))
            return@flow
        }

        emit(Result.success(cachedWan.copy(loadProgress = 0.4f, loadStatus = "Active page loaded. Fetching remaining settings...")))

        val remainingPages = wanPages.filter { it != page }
        coroutineScope {
            val channel = Channel<Pair<String, Boolean>>()
            remainingPages.forEach { otherPage ->
                launch {
                    val success = getOrFetchPage(otherPage, forceRefresh) != null
                    channel.send(Pair(otherPage, success))
                }
            }

            repeat(remainingPages.size) { index ->
                val (completedPage, success) = channel.receive()
                val count = index + 1
                val nextProgress = 0.4f + (count * 0.15f)
                val progressVal = if (nextProgress > 1.0f) 1.0f else nextProgress
                val statusText = when (completedPage) {
                    "Advanced_WAN_Content.asp" -> "Internet Connection loaded..."
                    "Advanced_IPv6_Content.asp" -> "IPv6 Protocol settings loaded..."
                    "Advanced_VirtualServer_Content.asp" -> "Port Forwarding rules loaded..."
                    "Advanced_Exposed_Content.asp" -> "DMZ Host settings loaded..."
                    "Advanced_DDNS_Content.asp" -> "DDNS profile settings loaded..."
                    else -> "Settings page loaded..."
                }
                emit(Result.success(cachedWan.copy(loadProgress = progressVal, loadStatus = statusText)))
            }
            channel.close()
        }

        emit(Result.success(cachedWan.copy(loadProgress = 1.0f, loadStatus = "WAN Configuration successfully merged.")))
    }.flowOn(Dispatchers.IO)

    override suspend fun saveWanConfig(page: String, config: com.example.padavancontrol.data.models.WanConfig): Boolean {
        return try {
            val fields = mutableMapOf<String, String>()
            fields["action_mode"] = " Apply "
            fields["current_page"] = page
            fields["next_page"] = ""
            
            if (page.contains("WAN", ignoreCase = true)) {
                fields["action_script"] = ""
                fields["sid_list"] = "IPConnection;"
                fields["wan_proto"] = config.wanProto
                fields["wan_ipaddr"] = config.wanIpAddr
                fields["wan_netmask"] = config.wanNetmask
                fields["wan_gateway"] = config.wanGateway
                fields["wan_dnsenable_x"] = if (config.wanDnsEnable) "1" else "0"
                fields["wan_dns1_x"] = config.wanDns1
                fields["wan_dns2_x"] = config.wanDns2
                fields["hw_nat_mode"] = config.hwNatMode
                fields["sfe_enable"] = config.sfeEnable
                fields["gw_arp_ping"] = if (config.gwArpPing) "1" else "0"
                fields["wan_auth_mode"] = config.wanAuthMode
                fields["wan_hostname"] = config.wanHostname
                fields["wan_vci"] = config.wanVci
                fields["wan_hwaddr_x"] = config.wanHwaddr
                fields["wan_ttl_fix"] = if (config.wanTtlFix) "1" else "0"
                fields["wan_ttl_value"] = config.wanTtlValue
                fields["wan_stb_x"] = config.wanStbPort
                fields["wan_stb_iso"] = config.wanStbIso
                fields["vlan_filter"] = if (config.vlanFilter) "1" else "0"
                fields["vlan_vid_cpu"] = config.vlanVidCpu
                fields["vlan_pri_cpu"] = config.vlanPriCpu
                fields["vlan_vid_iptv"] = config.vlanVidIptv
                fields["vlan_pri_iptv"] = config.vlanPriIptv
                
                if (config.wanProto == "pppoe") {
                    fields["wan_pppoe_username"] = config.pppoeUser
                    fields["wan_pppoe_passwd"] = config.pppoePass
                    fields["wan_pppoe_mru"] = config.pppoeMru.toString()
                    fields["wan_pppoe_mtu"] = config.pppoeMtu.toString()
                    fields["wan_pppoe_service"] = config.pppoeService
                    fields["wan_pppoe_ac"] = config.pppoeAcName
                }
            } else if (page.contains("VirtualServer", ignoreCase = true)) {
                fields["action_mode"] = if (config.portForwardEnabled) " Restart " else " Apply "
                fields["action_script"] = ""
                fields["sid_list"] = "IPConnection;"
                fields["upnp_enable_x"] = if (config.upnpEnabled) "1" else "0"
                fields["upnp_proto"] = config.upnpProto
                fields["upnp_secure"] = if (config.upnpSecure) "1" else "0"
                fields["upnp_eport_min"] = config.upnpEportMin
                fields["upnp_eport_max"] = config.upnpEportMax
                fields["upnp_iport_min"] = config.upnpIportMin
                fields["upnp_iport_max"] = config.upnpIportMax
                fields["upnp_clean_int"] = config.upnpCleanInt
                fields["upnp_clean_min"] = config.upnpCleanMin
                fields["vts_enable_x"] = if (config.portForwardEnabled) "1" else "0"
            } else if (page.contains("Exposed", ignoreCase = true)) {
                fields["action_script"] = ""
                fields["sid_list"] = "IPConnection;PPPConnection;"
                fields["dmz_enable_x"] = if (config.dmzEnabled) "1" else "0"
                fields["dmz_ip"] = config.dmzIp
                fields["dmz_ipaddr"] = config.dmzIp
                fields["sp_battle_ips"] = if (config.dmzSpBattle) "1" else "0"
            } else if (page.contains("DDNS", ignoreCase = true)) {
                fields["action_script"] = ""
                fields["sid_list"] = "LANHostConfig;"
                fields["ddns_enable_x"] = if (config.ddnsEnabled) "1" else "0"
                fields["ddns_server_x"] = config.ddnsServer
                fields["ddns_username_x"] = config.ddnsUser
                fields["ddns_passwd_x"] = config.ddnsPass
                fields["ddns_hostname_x"] = config.ddnsHostName
                fields["ddns_hostname2_x"] = config.ddnsHostName2
                fields["ddns_hostname3_x"] = config.ddnsHostName3
                fields["ddns_ssl"] = config.ddnsSsl
                fields["ddns_wildcard_x"] = config.ddnsWildcard
                fields["ddns2_server"] = config.ddns2Server
                fields["ddns2_hname"] = config.ddns2HostName
                fields["ddns2_user"] = config.ddns2User
                fields["ddns2_pass"] = config.ddns2Pass
                fields["ddns2_ssl"] = config.ddns2Ssl
                fields["ddns2_wildcard_x"] = config.ddns2Wildcard
                fields["ddns_source"] = config.ddnsSource
                fields["ddns_checkip"] = config.ddnsCheckIp
                fields["ddns2_checkip"] = config.ddns2CheckIp
                fields["ddns_period"] = config.ddnsPeriod
                fields["ddns_forced"] = config.ddnsForced
                fields["ddns_ipv6"] = config.ddnsIpv6
                fields["ddns_verbose"] = config.ddnsVerbose
            } else if (page.contains("IPv6", ignoreCase = true)) {
                fields["action_script"] = ""
                fields["sid_list"] = "IP6Connection;"
                
                // Service Type
                val proto = if (config.ipv6Enabled) config.ipv6Proto else "disabled"
                fields["ip6_service"] = proto
                fields["ipv6_service"] = proto
                
                fields["ip6_wan_dhcp"] = config.ipv6WanDhcp
                fields["ip6_dns_auto"] = if (config.ipv6DnsAuto) "1" else "0"
                
                // DNS
                fields["ip6_dns1"] = config.ipv6Dns1
                fields["ipv6_dns1_x"] = config.ipv6Dns1
                fields["ip6_dns2"] = config.ipv6Dns2
                fields["ipv6_dns2_x"] = config.ipv6Dns2
                fields["ip6_dns3"] = config.ipv6Dns3
                fields["ipv6_dns3_x"] = config.ipv6Dns3
                
                // MTU & Tunnel Settings
                fields["ip6_sit_mtu"] = config.ipv6Mtu.toString()
                fields["ipv6_tun_mtu"] = config.ipv6Mtu.toString()
                
                fields["ip6_6to4_relay"] = config.ipv66to4Relay
                fields["ipv6_relay"] = config.ipv66to4Relay
                
                if (config.ipv6Proto == "6to4") {
                    fields["ip6_sit_mtu"] = config.ipv66to4Mtu.toString()
                    fields["ipv6_tun_v4mtu"] = config.ipv66to4Mtu.toString()
                }
                
                // 6rd settings
                fields["ip6_wan_addr"] = config.ipv66rdPrefix
                fields["ipv6_6rd_prefix"] = config.ipv66rdPrefix
                fields["ip6_wan_size"] = config.ipv66rdPrefixLen.toString()
                fields["ipv6_6rd_prefixlen"] = config.ipv66rdPrefixLen.toString()
                fields["ip6_6rd_relay"] = config.ipv66rdRouter
                fields["ipv6_6rd_router"] = config.ipv66rdRouter
                fields["ip6_6rd_size"] = config.ipv66rdIp4Mtu.toString()
                fields["ipv6_6rd_ip4size"] = config.ipv66rdIp4Mtu.toString()
                
                // LAN settings
                fields["ip6_lan_auto"] = if (config.ipv6LanAuto) "1" else "0"
                fields["ip6_lan_radv"] = if (config.ipv6LanRadv) "1" else "0"
                fields["ip6_lan_dhcp"] = config.ipv6LanDhcp
                fields["ip6_lan_sfps"] = config.ipv6LanSfps
                fields["ip6_lan_sfpe"] = config.ipv6LanSfpe
                fields["ip6_lan_sflt"] = config.ipv6LanSflt
            }
            
            val success = applySettingsAndVerify(fields)
            if (success) {
                cachedWan = config
                true
            } else {
                false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun addPortForwardRule(rule: com.example.padavancontrol.data.models.PortForwardRule): Boolean {
        return try {
            val fields = mutableMapOf<String, String>()
            fields["action_mode"] = " Add "
            fields["group_id"] = "VSList"
            fields["current_page"] = "Advanced_VirtualServer_Content.asp"
            fields["next_page"] = ""
            fields["sid_list"] = "IPConnection;"
            fields["vts_name_x_0"] = rule.name
            fields["vts_port_x_0"] = rule.extPort
            fields["vts_ipaddr_x_0"] = rule.intIp
            fields["vts_lport_x_0"] = rule.intPort
            fields["vts_proto_x_0"] = rule.protocol
            fields["vts_desc_x_0"] = rule.desc

            applySettingsAndVerify(fields) &&
                restartGroup(
                    groupId = "VSList",
                    currentPage = "Advanced_VirtualServer_Content.asp",
                    sidList = "IPConnection;"
                )
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun deletePortForwardRule(index: Int): Boolean {
        return try {
            val fields = mutableMapOf<String, String>()
            fields["action_mode"] = " Del "
            fields["group_id"] = "VSList"
            fields["current_page"] = "Advanced_VirtualServer_Content.asp"
            fields["next_page"] = ""
            fields["sid_list"] = "IPConnection;"
            fields["VSList"] = ""
            fields["VSList_s"] = index.toString()

            applySettingsAndVerify(fields) &&
                restartGroup(
                    groupId = "VSList",
                    currentPage = "Advanced_VirtualServer_Content.asp",
                    sidList = "IPConnection;"
                )
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun sendWolPacket(mac: String): Boolean {
        return try {
            val normalized = toPadavanMac(mac)
            if (normalized.length != 12 ||
                !normalized.all { it in '0'..'9' || it in 'A'..'F' }
            ) {
                return false
            }
            val response = getService().sendWolPacket(normalized)
            response.isSuccessful &&
                PadavanFormResponses.isWolSuccessful(response.body().orEmpty())
        } catch (e: Exception) {
            false
        }
    }

    override fun getAdblockPage(): Flow<Result<AdblockPage>> = flow {
        try {
            val response = getService().getPageContent("Advanced_Adblock_Content.asp")
            if (response.isSuccessful && response.body() != null) {
                emit(Result.success(PadavanResponseParser.parseAdblockPage(response.body()!!)))
            } else {
                emit(Result.failure(IOException("HTTP Error: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun applyAdblock(
        config: AdblockConfig,
        actionScript: String,
        pauseMinutes: Int?
    ): Boolean {
        return try {
            val fields = linkedMapOf(
                "action_mode" to " Apply ",
                "action_script" to actionScript,
                "current_page" to "Advanced_Adblock_Content.asp",
                "next_page" to "",
                "next_host" to "",
                "sid_list" to "General;",
                "group_id" to ""
            )
            if (actionScript != "adblock_pause.sh" && actionScript != "adblock_resume.sh") {
                fields["adblock_enable"] = if (config.enabled) "1" else "0"
                fields["adblock_interval"] = config.interval
                fields["adblock_update_hour"] = config.updateHour.toString()
                fields["adblock_update_min"] = config.updateMinute.toString()
                fields["adblock_presets"] = config.presetMask.toString()
                fields["adblock_extra_sources"] = config.extraSources.joinToString("\n")
                // The custom/allow/wildcard domain editors were removed from
                // the app. Do not resend values loaded from the router: a
                // stale or malformed wildcard line can make the firmware
                // reject the whole save. Omitting the fields leaves the
                // router's existing rules untouched.
                fields["adblock_doh_block"] = if (config.blockDoh) "1" else "0"
                fields["adblock_dns_redirect"] = if (config.dnsRedirect) "1" else "0"
                fields["adblock_rebind"] = if (config.rejectRebind) "1" else "0"
            }
            if (pauseMinutes != null) {
                fields["adblock_pause_minutes"] = pauseMinutes.toString()
            }
            // The adblock scripts restart the resolver and may take much
            // longer than the default five-second read timeout. A list rebuild
            // downloads and merges several blocklists, so give it more room.
            val readTimeoutMs = if (actionScript == "adblock_update.sh") {
                180_000L
            } else {
                60_000L
            }
            applySettingsAndVerify(fields, readTimeoutMs = readTimeoutMs)
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override fun getFirewallConfig(page: String): Flow<Result<FirewallConfig>> = flow {
        try {
            val response = getService().getPageContent(page)
            if (response.isSuccessful && response.body() != null) {
                val config = PadavanResponseParser.parseFirewallConfig(response.body()!!, cachedFirewall)
                cachedFirewall = config
                emit(Result.success(config))
            } else {
                emit(Result.failure(IOException("HTTP Error: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun saveFirewallConfig(page: String, config: FirewallConfig): Boolean {
        return try {
            val fields = mutableMapOf<String, String>()
            fields["action_mode"] = " Apply "
            fields["current_page"] = page
            fields["next_page"] = ""
            fields["sid_list"] = "FirewallConfig;"

            if (page.contains("BasicFirewall", ignoreCase = true)) {
                fields["action_script"] = ""
                fields["fw_enable_x"] = if (config.fwEnabled) "1" else "0"
                fields["fw_dos_x"] = if (config.fwDosEnabled) "1" else "0"
                fields["fw_syn_cook"] = if (config.fwSynCookEnabled) "1" else "0"
                fields["fw_log_x"] = config.fwLogMode
                fields["misc_ping_x"] = if (config.miscPingEnabled) "1" else "0"
                fields["misc_http_x"] = if (config.miscHttpEnabled) "1" else "0"
                fields["misc_httpport_x"] = config.miscHttpPort
                fields["https_wopen"] = if (config.httpsWopen) "1" else "0"
                fields["https_wport"] = config.httpsWport
                fields["sshd_wopen"] = if (config.sshdWopen) "1" else "0"
                fields["sshd_wport"] = config.sshdWport
                fields["sshd_wbfp"] = config.sshdWbfp
                fields["ftpd_wopen"] = if (config.ftpdWopen) "1" else "0"
                fields["ftpd_wport"] = config.ftpdWport
                fields["udpxy_wopen"] = if (config.udpxyWopen) "1" else "0"
                fields["udpxy_wport"] = config.udpxyWport
                fields["trmd_ropen"] = if (config.trmdRopen) "1" else "0"
                fields["aria_ropen"] = if (config.ariaRopen) "1" else "0"
            } else if (page.contains("Netfilter", ignoreCase = true)) {
                fields["action_script"] = ""
                fields["wan_nat_x"] = if (config.wanNatEnabled) "1" else "0"
                fields["nf_max_conn"] = config.nfMaxConn
                fields["nf_nat_type"] = config.nfNatType
                fields["nf_nat_loop"] = if (config.nfNatLoopback) "1" else "0"
                fields["fw_pt_pppoe"] = if (config.fwPtPppoe) "1" else "0"
                fields["nf_alg_ftp0"] = config.nfAlgFtp0
                fields["nf_alg_ftp1"] = config.nfAlgFtp1
                fields["nf_alg_pptp"] = if (config.nfAlgPptp) "1" else "0"
                fields["nf_alg_rtsp"] = if (config.nfAlgRtsp) "1" else "0"
                fields["nf_alg_h323"] = if (config.nfAlgH323) "1" else "0"
                fields["nf_alg_sip"] = if (config.nfAlgSip) "1" else "0"
            } else if (page.contains("URLFilter", ignoreCase = true)) {
                fields["action_mode"] = " Restart "
                fields["action_script"] = ""
                fields["group_id"] = "UrlList"
                fields["url_enable_x"] = if (config.urlFilterEnabled) "1" else "0"
                fields["url_date_x"] = config.urlFilterDate
                fields["url_time_x"] = config.urlFilterTime
                fields["url_mac_x"] = config.urlFilterMac
                fields["url_inv_x"] = if (config.urlFilterInvert) "1" else "0"
            } else if (page.contains("MACFilter", ignoreCase = true)) {
                fields["action_mode"] = if (config.macFilterMethod == "0") " Apply " else " Restart "
                fields["action_script"] = ""
                fields["group_id"] = "MFList"
                fields["macfilter_enable_x"] = config.macFilterMethod
                fields["fw_mac_drop"] = if (config.fwMacDrop) "1" else "0"
            } else if (page.contains("Advanced_Firewall", ignoreCase = true) || page.contains("Firewall_Content", ignoreCase = true)) {
                fields["action_mode"] = " Restart "
                fields["action_script"] = ""
                fields["group_id"] = "LWFilterList"
                fields["fw_lw_enable_x"] = if (config.fwLwEnabled) "1" else "0"
                fields["filter_lw_default_x"] = config.filterLwDefault
                fields["filter_lw_date_x"] = config.filterLwDate
                fields["filter_lw_time_x"] = config.filterLwTime
                fields["filter_lw_icmp_x"] = config.filterLwIcmp
            }

            val success = applySettingsAndVerify(fields)
            if (success) {
                cachedFirewall = config
                true
            } else {
                false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override fun getUsbShareConfig(page: String): Flow<Result<UsbShareConfig>> = flow {
        try {
            val response = getService().getPageContent(page)
            val body = response.body()
            if (response.isSuccessful && !body.isNullOrBlank()) {
                val config = PadavanResponseParser.parseUsbShareConfig(body, cachedUsbShare)
                cachedUsbShare = config
                emit(Result.success(config))
            } else {
                val message = if (response.isSuccessful) {
                    "USB storage is not supported by this router."
                } else {
                    "HTTP Error: ${response.code()}"
                }
                emit(Result.failure(IOException(message)))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun getUsbCapabilities(): UsbCapabilities? {
        cachedUsbCapabilities?.let { return it }
        return try {
            val response = getService().getStateScript()
            val body = response.body()
            if (response.isSuccessful && !body.isNullOrBlank()) {
                PadavanResponseParser.parseUsbCapabilities(body)?.also {
                    cachedUsbCapabilities = it
                }
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    override suspend fun saveUsbShareConfig(page: String, config: UsbShareConfig): Boolean {
        return try {
            val fields = mutableMapOf<String, String>()
            fields["action_mode"] = " Apply "
            fields["current_page"] = page
            fields["next_page"] = ""

            val section = usbConfigSection(page)
            if (section == UsbConfigSection.UNKNOWN) return false

            when (section) {
                UsbConfigSection.SAMBA_OR_COMMON -> {
                    fields["action_script"] = ""
                    fields["sid_list"] = "Storage;LANHostConfig;"
                    fields["usb3_disable"] = if (config.usb3Disable) "1" else "0"
                    fields["hdd_spindt"] = config.hddSpindown
                    fields["hdd_apmoff"] = if (config.hddApmOff) "1" else "0"
                    fields["achk_enable"] = if (config.achkEnable) "1" else "0"
                    fields["pcache_reclaim"] = config.pcacheReclaim
                    fields["optw_enable"] = config.optwEnable
                    fields["st_max_user"] = config.stMaxUser

                    fields["enable_samba"] = if (config.enableSamba) "1" else "0"
                    fields["st_samba_workgroup"] = config.sambaWorkgroup
                    fields["st_samba_mode"] = config.sambaMode
                    fields["st_samba_lmb"] = config.sambaLmb
                    fields["st_samba_fp"] = config.sambaFp

                    // Torrent Transmission
                    fields["trmd_enable"] = if (config.trmdEnable) "1" else "0"
                    fields["trmd_pport"] = config.trmdPport
                    fields["trmd_rport"] = config.trmdRport

                    // Download manager Aria2
                    fields["aria_enable"] = if (config.ariaEnable) "1" else "0"
                    fields["aria_pport"] = config.ariaPport
                    fields["aria_rport"] = config.ariaRport
                }

                UsbConfigSection.FTP -> {
                    fields["action_script"] = ""
                    fields["sid_list"] = "Storage;"
                    fields["enable_ftp"] = if (config.enableFtp) "1" else "0"
                    fields["st_ftp_mode"] = config.ftpMode
                    fields["st_ftp_log"] = if (config.ftpLog) "1" else "0"
                    fields["st_ftp_pmin"] = config.ftpPmin
                    fields["st_ftp_pmax"] = config.ftpPmax
                    fields["st_ftp_anmr"] = config.ftpAnmr
                }

                UsbConfigSection.PRINTER -> {
                    fields["action_script"] = ""
                    fields["sid_list"] = "General;"
                    fields["rawd_enable"] = config.rawdEnable
                    fields["lprd_enable"] = if (config.lprdEnable) "1" else "0"
                    fields["u2ec_enable"] = if (config.u2ecEnable) "1" else "0"
                }

                UsbConfigSection.MODEM -> {
                    fields["action_script"] = ""
                    fields["sid_list"] = "General;Layer3Forwarding;IPConnection;"
                    fields["modem_rule"] = if (config.modemRule) "1" else "0"
                    fields["modem_type"] = config.modemType
                    fields["modem_country"] = config.modemCountry
                    fields["modem_isp"] = config.modemIsp
                    fields["modem_apn"] = config.modemApn
                    fields["modem_pin"] = config.modemPin
                    fields["modem_dialnum"] = config.modemDialnum
                    fields["modem_user"] = config.modemUser
                    fields["modem_pass"] = config.modemPass
                    fields["modem_nets"] = config.modemNets
                    fields["modem_mtu"] = config.modemMtu.toString()
                    fields["modem_dnsa"] = if (config.modemDnsAuto) "1" else "0"
                    fields["wan_dns1_x"] = config.wanDns1
                    fields["wan_dns2_x"] = config.wanDns2
                    fields["wan_dns3_x"] = config.wanDns3
                    fields["modem_node"] = config.modemNode
                    fields["modem_cmd"] = config.modemCmd
                    fields["modem_zcd"] = config.modemZcd
                }

                UsbConfigSection.UNKNOWN -> Unit // rejected above
            }

            val success = applySettingsAndVerify(fields)
            if (success) {
                cachedUsbShare = config
                true
            } else {
                false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override fun getShareTree(layerOrder: String): Flow<Result<List<ShareNode>>> = flow {
        try {
            val fields = mapOf(
                "layer_order" to layerOrder,
                "motion" to "gettree"
            )
            val response = getService().getShareArray(fields)
            val body = response.body().orEmpty()
            if (response.isSuccessful && PadavanFormResponses.isAidiskShareTreeResponse(body)) {
                val nodes = PadavanResponseParser.parseShareTreeList(body)
                emit(Result.success(nodes))
            } else {
                emit(Result.failure(IOException("HTTP Error: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun createUsbAccount(account: String, pass: String): Boolean {
        return try {
            val fields = mapOf(
                "account" to account,
                "password" to pass,
                "confirm_password" to pass
            )
            val response = getService().createUsbAccount(fields)
            response.isSuccessful &&
                PadavanFormResponses.isAidiskSuccess(response.body().orEmpty(), "create_account")
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun deleteUsbAccount(account: String): Boolean {
        return try {
            val fields = mapOf(
                "account" to account
            )
            val response = getService().deleteUsbAccount(fields)
            response.isSuccessful &&
                PadavanFormResponses.isAidiskSuccess(response.body().orEmpty(), "delete_account")
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun modifyUsbAccount(account: String, newAccount: String, newPass: String): Boolean {
        return try {
            val fields = mapOf(
                "account" to account,
                "new_account" to newAccount,
                "new_password" to newPass,
                "confirm_password" to newPass
            )
            val response = getService().modifyUsbAccount(fields)
            response.isSuccessful &&
                PadavanFormResponses.isAidiskSuccess(response.body().orEmpty(), "modify_account")
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun createUsbFolder(pool: String, folder: String): Boolean {
        return try {
            val fields = mapOf(
                "pool" to pool,
                "folder" to folder
            )
            val response = getService().createUsbFolder(fields)
            response.isSuccessful &&
                PadavanFormResponses.isAidiskSuccess(response.body().orEmpty(), "create_sharedfolder")
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun deleteUsbFolder(pool: String, folder: String): Boolean {
        return try {
            val fields = mapOf(
                "pool" to pool,
                "folder" to folder
            )
            val response = getService().deleteUsbFolder(fields)
            response.isSuccessful &&
                PadavanFormResponses.isAidiskSuccess(response.body().orEmpty(), "delete_sharedfolder")
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun modifyUsbFolder(pool: String, folder: String, newFolder: String): Boolean {
        return try {
            val fields = mapOf(
                "pool" to pool,
                "folder" to folder,
                "new_folder" to newFolder
            )
            val response = getService().modifyUsbFolder(fields)
            response.isSuccessful &&
                PadavanFormResponses.isAidiskSuccess(response.body().orEmpty(), "modify_sharedfolder")
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun setUsbPermission(
        account: String,
        pool: String,
        folder: String,
        protocol: String,
        permission: String
    ): Boolean {
        return try {
            val fields = mapOf(
                "account" to account,
                "pool" to pool,
                "folder" to folder,
                "protocol" to protocol,
                "permission" to permission
            )
            val response = getService().setUsbPermission(fields)
            response.isSuccessful &&
                PadavanFormResponses.isAidiskSuccess(response.body().orEmpty(), "set_account_permission")
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun addServiceFilterRule(rule: ServiceFilterRule): Boolean {
        return try {
            val fields = mutableMapOf<String, String>()
            fields["action_mode"] = " Add "
            fields["group_id"] = "LWFilterList"
            fields["current_page"] = "Advanced_Firewall_Content.asp"
            fields["next_page"] = ""
            fields["sid_list"] = "FirewallConfig;"
            fields["filter_lw_srcip_x_0"] = rule.srcIp
            fields["filter_lw_srcport_x_0"] = rule.srcPort
            fields["filter_lw_dstip_x_0"] = rule.dstIp
            fields["filter_lw_dstport_x_0"] = rule.dstPort
            fields["filter_lw_proto_x_0"] = rule.proto
            fields["filter_lw_protono_x_0"] = rule.protoNo

            applySettingsAndVerify(fields) &&
                restartGroup(
                    groupId = "LWFilterList",
                    currentPage = "Advanced_Firewall_Content.asp",
                    sidList = "FirewallConfig;"
                )
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun deleteServiceFilterRule(index: Int): Boolean {
        return try {
            val fields = mutableMapOf<String, String>()
            fields["action_mode"] = " Del "
            fields["group_id"] = "LWFilterList"
            fields["current_page"] = "Advanced_Firewall_Content.asp"
            fields["next_page"] = ""
            fields["sid_list"] = "FirewallConfig;"
            fields["LWFilterList"] = ""
            fields["LWFilterList_s"] = index.toString()

            applySettingsAndVerify(fields) &&
                restartGroup(
                    groupId = "LWFilterList",
                    currentPage = "Advanced_Firewall_Content.asp",
                    sidList = "FirewallConfig;"
                )
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun addUrlKeyword(keyword: String): Boolean {
        return try {
            val fields = mutableMapOf<String, String>()
            fields["action_mode"] = " Add "
            fields["group_id"] = "UrlList"
            fields["current_page"] = "Advanced_URLFilter_Content.asp"
            fields["next_page"] = ""
            fields["sid_list"] = "FirewallConfig;"
            fields["url_keyword_x_0"] = keyword

            applySettingsAndVerify(fields) &&
                restartGroup(
                    groupId = "UrlList",
                    currentPage = "Advanced_URLFilter_Content.asp",
                    sidList = "FirewallConfig;"
                )
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun deleteUrlKeyword(index: Int): Boolean {
        return try {
            val fields = mutableMapOf<String, String>()
            fields["action_mode"] = " Del "
            fields["group_id"] = "UrlList"
            fields["current_page"] = "Advanced_URLFilter_Content.asp"
            fields["next_page"] = ""
            fields["sid_list"] = "FirewallConfig;"
            fields["UrlList"] = ""
            fields["UrlList_s"] = index.toString()

            applySettingsAndVerify(fields) &&
                restartGroup(
                    groupId = "UrlList",
                    currentPage = "Advanced_URLFilter_Content.asp",
                    sidList = "FirewallConfig;"
                )
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun addMacFilterRule(rule: MacFilterRule): Boolean {
        return try {
            val fields = mutableMapOf<String, String>()
            fields["action_mode"] = " Add "
            fields["group_id"] = "MFList"
            fields["current_page"] = "Advanced_MACFilter_Content.asp"
            fields["next_page"] = ""
            fields["sid_list"] = "FirewallConfig;"
            fields["macfilter_list_x_0"] = toPadavanMac(rule.mac)
            fields["macfilter_time_x_0"] = rule.time
            fields["macfilter_date_x_0"] = rule.date

            applySettingsAndVerify(fields) &&
                applySettingsAndVerify(buildAdvancedMacFilterRestartFields(), requireGroupRestartCommit = true)
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun deleteMacFilterRule(index: Int): Boolean {
        return try {
            val fields = mutableMapOf<String, String>()
            fields["action_mode"] = " Del "
            fields["group_id"] = "MFList"
            fields["current_page"] = "Advanced_MACFilter_Content.asp"
            fields["next_page"] = ""
            fields["sid_list"] = "FirewallConfig;"
            fields["MFList"] = ""
            fields["MFList_s"] = index.toString()

            applySettingsAndVerify(fields) &&
                applySettingsAndVerify(buildAdvancedMacFilterRestartFields(), requireGroupRestartCommit = true)
        } catch (e: Exception) {
            false
        }
    }

    override fun getAdminConfig(page: String): Flow<Result<AdminConfig>> = flow {
        try {
            val response = getService().getPageContent(page)
            if (response.isSuccessful && response.body() != null) {
                val config = PadavanResponseParser.parseAdminConfig(response.body()!!, cachedAdmin)
                cachedAdmin = config
                emit(Result.success(config))
            } else {
                emit(Result.failure(IOException("HTTP Error: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun saveAdminConfig(page: String, config: AdminConfig): Boolean {
        return try {
            val fields = mutableMapOf<String, String>()
            fields["action_mode"] = " Apply "
            fields["current_page"] = if (!page.startsWith("/")) "/$page" else page
            fields["next_page"] = ""

            if (page.contains("System", ignoreCase = true)) {
                fields["sid_list"] = "LANHostConfig;General;Storage;LANGUAGE;"
                fields["computer_name"] = config.deviceName
                fields["http_username"] = config.adminUser
                if (config.adminPass.isNotEmpty()) {
                    fields["http_passwd"] = config.adminPass
                    fields["http_passwd2"] = config.adminPass
                    fields["v_password2"] = config.adminPass
                }
                fields["time_zone"] = config.timezone
                fields["ntp_period"] = config.ntpPeriod
                fields["ntp_server0"] = config.ntpServer1
                fields["ntp_server1"] = config.ntpServer2
                fields["log_ipaddr"] = config.logIpAddr
                fields["log_port"] = config.logPort
                fields["log_float_ui"] = config.logFloatUi
                fields["select_lang"] = config.selectLang
                fields["preferred_lang"] = config.selectLang
                fields["help_enable"] = if (config.helpEnable) "1" else "0"
                fields["action_script"] = ""
            } else if (page.contains("Services", ignoreCase = true)) {
                fields["action_script"] = ""
                fields["sid_list"] = "LANHostConfig;General;Storage;"
                fields["telnetd"] = if (config.enableTelnet) "1" else "0"
                fields["sshd_enable"] = config.sshdEnable
                fields["sshd_port"] = config.sshPort
                fields["sshd_sftp"] = if (config.enableSftp) "1" else "0"
                fields["webdav_enable"] = if (config.enableWebdav) "1" else "0"
                fields["http_proto"] = config.httpProto
                fields["http_lanport"] = config.httpLanPort
                fields["https_lport"] = config.httpsLPort
                fields["http_access"] = config.httpAccess
                fields["wins_enable"] = if (config.winsEnable) "1" else "0"
                fields["st_samba_workgroup"] = config.stSambaWorkgroup
                fields["st_samba_lmb"] = config.stSambaLmb
                fields["ttyd_enable"] = if (config.ttydEnable) "1" else "0"
                fields["ttyd_port"] = config.ttydPort
                fields["vlmcsd_enable"] = if (config.vlmcsdEnable) "1" else "0"
                fields["napt66_enable"] = if (config.napt66Enable) "1" else "0"
                fields["lltd_enable"] = if (config.lltdEnable) "1" else "0"
                fields["adsc_enable"] = if (config.adscEnable) "1" else "0"
                fields["crond_enable"] = if (config.crondEnable) "1" else "0"
                fields["crontab.login"] = config.crontabLogin
                fields["watchdog_cpu"] = if (config.watchdogCpu) "1" else "0"
            } else if (page.contains("OperationMode", ignoreCase = true) || page.contains("OpMode", ignoreCase = true)) {
                fields["action_mode"] = " Apply "
                fields["action_script"] = ""
                fields["sid_list"] = "IPConnection;"
                fields["op_mode"] = config.opMode
                fields["sw_mode"] = config.opMode
            } else if (page.contains("Buttons", ignoreCase = true) || page.contains("Tweaks", ignoreCase = true)) {
                fields["action_script"] = ""
                fields["sid_list"] = "General;"
                fields["ez_action_short"] = config.btnWpsShort
                fields["ez_action_long"] = config.btnWpsLong
                fields["front_led_all"] = if (config.ledEnable) "1" else "0"
                fields["front_led_wan"] = config.ledInternet
                fields["front_led_usb"] = config.ledUsb
                fields["front_led_wif"] = config.ledWifi
                fields["front_led_pwr"] = config.ledPower
                fields["front_led_lan"] = config.ledEthernet
            } else if (page.contains("Backup", ignoreCase = true)) {
                fields["action_script"] = ""
                fields["sid_list"] = "General;"
                fields["nvram_manual"] = config.nvramManual
                fields["rstats_stored"] = config.rstatsStored
                fields["stime_stored"] = config.stimeStored
                fields["mtd_rwfs_mount"] = config.mtdRwfsMount
            }

            val success = applySettingsAndVerify(fields)
            if (success) {
                cachedAdmin = config
                
                // Update CredentialStore if username or password was changed
                if (page.contains("System", ignoreCase = true) && (config.adminPass.isNotEmpty() || config.adminUser != credentialStore.getUsername())) {
                    val newPass = if (config.adminPass.isNotEmpty()) config.adminPass else credentialStore.getPassword()
                    val newUser = config.adminUser
                    
                    credentialStore.saveCredentials(
                        newUser,
                        credentialStore.getRouterIp(),
                        newPass,
                        credentialStore.isRememberCredentials(),
                        credentialStore.isUseBiometric()
                    )
                    
                    // Force Retrofit to update its credentials for any subsequent calls
                    RetrofitClient.forceReinitialize(
                        credentialStore.getRouterIp(),
                        { newUser },
                        { newPass },
                        certificatePinStore = credentialStore
                    )
                }
                
                true
            } else {
                false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override fun getScriptConfig(page: String): Flow<Result<ScriptConfig>> = flow {
        try {
            val response = getService().getPageContent(page)
            if (response.isSuccessful && response.body() != null) {
                val config = PadavanResponseParser.parseScriptConfig(response.body()!!, cachedScript)
                cachedScript = config
                emit(Result.success(config))
            } else {
                emit(Result.failure(IOException("HTTP Error: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun saveScriptConfig(page: String, config: ScriptConfig): Boolean {
        return try {
            val fields = mutableMapOf<String, String>()
            fields["action_mode"] = " Apply "
            fields["current_page"] = page
            fields["next_page"] = ""

            if (page.contains("Scripts", ignoreCase = true)) {
                fields["action_script"] = ""
                fields["sid_list"] = "General;"
                fields["scripts.init_script.sh"] = config.scriptInit
                fields["scripts.start_script.sh"] = config.scriptStart
                fields["scripts.post_wan_script.sh"] = config.scriptWanUp
                fields["scripts.post_wandn_script.sh"] = config.scriptWanDown
                fields["scripts.ez_buttons_script.sh"] = config.scriptEzButton
                fields["scripts.shutdown_script.sh"] = config.scriptShutdown
                fields["scripts.post_iptables_script.sh"] = config.scriptIpRules
            } else if (page.contains("InetDetect", ignoreCase = true) || page.contains("Detector", ignoreCase = true)) {
                fields["action_script"] = ""
                fields["sid_list"] = "General;"
                fields["di_poll_mode"] = config.pingPollMode
                fields["di_addr0"] = config.pingHost1
                fields["di_addr1"] = config.pingHost2
                fields["di_addr2"] = config.pingHost3
                fields["di_addr3"] = config.pingHost4
                fields["di_addr4"] = config.pingHost5
                fields["di_addr5"] = config.pingHost6
                fields["di_time_done"] = config.pingIntervalSuccess.toString()
                fields["di_time_fail"] = config.pingIntervalFail.toString()
                fields["di_time_timeout"] = config.pingTimeout.toString()
                fields["di_lost_action"] = config.pingAction
            }

            val success = applySettingsAndVerify(fields)
            if (success) {
                cachedScript = config
                true
            } else {
                false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override fun scanWifiNetworks(is5GHz: Boolean): Flow<Result<List<com.example.padavancontrol.data.models.WifiNetwork>>> = flow {
        val page = if (is5GHz) "wds_aplist.asp" else "wds_aplist_2g.asp"
        val maxRetries = 6
        var currentAttempt = 0
        var lastException: Exception? = null

        while (currentAttempt < maxRetries) {
            try {
                if (currentAttempt > 0) {
                    delay(3000) // Wait for Wi-Fi to reconnect
                }
                
                val response = getService().getPageContent(page, "15000")
                if (response.isSuccessful && response.body() != null) {
                    val networks = PadavanResponseParser.parseWifiScan(response.body()!!)
                    emit(Result.success(networks))
                    return@flow
                } else {
                    lastException = IOException("HTTP Error: ${response.code()}")
                }
            } catch (e: Exception) {
                lastException = e
            }
            currentAttempt++
        }
        
        val errMsg = lastException?.message ?: "Unknown error"
        if (errMsg.contains("Software caused connection abort", ignoreCase = true) || 
            errMsg.contains("ECONNABORTED", ignoreCase = true) ||
            errMsg.contains("Software Aborted", ignoreCase = true)) {
            emit(Result.failure(IOException("Scan Failed: Router dropped the Wi-Fi connection to scan and could not reconnect in time.")))
        } else {
            emit(Result.failure(lastException ?: IOException("Scan failed after retries")))
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun saveWirelessAcl(
        page: String,
        config: WirelessConfig,
        is5GHz: Boolean
    ): Boolean {
        val prefix = if (is5GHz) "wl_" else "rt_"
        val sid = if (is5GHz) "DeviceSecurity11a;" else "DeviceSecurity11b;"
        val groupId = if (is5GHz) "ACLList" else "rt_ACLList"
        val service = getService()

        // Read the current rules first so stale entries are removed. If the
        // page can't be read, abort instead of appending duplicates.
        val currentRules = try {
            val response = service.getPageContent(page)
            if (!response.isSuccessful || response.body() == null) return false
            PadavanResponseParser.parseWirelessConfig(response.body()!!, is5GHz).macFilterRules
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }

        // Delete from the highest index so the remaining indices stay valid.
        var groupMutated = false
        for (index in currentRules.indices.reversed()) {
            val deleted = applySettingsAndVerify(
                mapOf(
                    "action_mode" to " Del ",
                    "current_page" to page,
                    "next_page" to "",
                    "sid_list" to sid,
                    "group_id" to groupId,
                    "${groupId}_s" to index.toString()
                )
            )
            if (!deleted) return false
            groupMutated = true
        }

        for (rule in config.macFilterRules) {
            val added = applySettingsAndVerify(
                mapOf(
                    "action_mode" to " Add ",
                    "current_page" to page,
                    "next_page" to "",
                    "sid_list" to sid,
                    "group_id" to groupId,
                    "${prefix}maclist_x_0" to rule.mac,
                    "${prefix}macdesc_x_0" to rule.desc
                )
            )
            if (!added) return false
            groupMutated = true
        }

        val fields = mapOf(
            "action_mode" to " Restart ",
            "action_script" to "",
            "current_page" to page,
            "next_page" to "",
            "sid_list" to sid,
            "group_id" to groupId,
            "${prefix}macmode" to config.macFilterMode
        )
        // With no rule changes there is no group marker to consume; the
        // Restart is then just an ordinary Apply for the macmode field.
        if (applySettingsAndVerify(fields, requireGroupRestartCommit = groupMutated)) {
            if (is5GHz) cachedWireless5g = config else cachedWireless2g = config
            return true
        }
        return false
    }

    /**
     * Posts a stock `start_apply.htm` form and validates the generated
     * JavaScript call in the response. Padavan answers HTTP 200 even when the
     * request was rejected, so the status code alone is not enough.
     *
     * Add/Del must return `done_validating(...)`; a Restart that follows a
     * group change must return `done_committing()`, which proves that the
     * pending group marker was consumed and NVRAM was committed.
     */
    private suspend fun applySettingsAndVerify(
        fields: Map<String, String>,
        requireGroupRestartCommit: Boolean = false,
        readTimeoutMs: Long? = null
    ): Boolean {
        return try {
            val response = getService().applySettings(fields, readTimeoutMs?.toString())
            if (!response.isSuccessful) return false

            val body = response.body().orEmpty()
            val actionMode = fields["action_mode"].orEmpty()

            when {
                actionMode == " Add " || actionMode == " Del " ->
                    PadavanFormResponses.isGroupMutationResponse(body)

                requireGroupRestartCommit ->
                    PadavanFormResponses.isGroupRestartCommitted(body)

                else ->
                    PadavanFormResponses.isApplyResponseSuccessful(body)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Activates a group table mutation. A stock ` Restart ` request is what
     * makes Padavan restart the owning service and commit NVRAM.
     */
    private suspend fun restartGroup(
        groupId: String,
        currentPage: String,
        sidList: String
    ): Boolean = applySettingsAndVerify(
        mapOf(
            "action_mode" to " Restart ",
            "action_script" to "",
            "current_page" to currentPage,
            "next_page" to "",
            "sid_list" to sidList,
            "group_id" to groupId
        ),
        requireGroupRestartCommit = true
    )

    override fun getHardwareInfo(): Flow<Result<com.example.padavancontrol.data.models.HardwareInfoData>> = flow {
        try {
            coroutineScope {
                val service = getService()
                val w2gDeferred = async { service.getWirelessStatus2g() }
                val w5gDeferred = async { service.getWirelessStatus5g() }
                val linksDeferred = async { service.getLanLinkStatus() }

                val w2gRes = w2gDeferred.await()
                val w5gRes = w5gDeferred.await()
                val linksRes = linksDeferred.await()

                if (!w2gRes.isSuccessful || !w5gRes.isSuccessful) {
                    emit(
                        Result.failure(
                            IOException(
                                "Failed to fetch hardware status. 2.4G: ${w2gRes.code()}, 5G: ${w5gRes.code()}"
                            )
                        )
                    )
                    return@coroutineScope
                }

                // status_lanlink.asp knows the board's real port count and
                // link speeds. status_eth_mib.asp returns only one port per
                // request and needs ?port_id=N (0 = WAN, 1+ = LAN).
                val links = if (linksRes.isSuccessful) {
                    PadavanResponseParser.parseLanLinks(
                        linksRes.body().orEmpty(),
                        includeDefaultPorts = false
                    )
                } else {
                    emptyList()
                }

                val ports = if (links.isNotEmpty()) {
                    val countersByPort = links.mapIndexed { index, _ ->
                        async {
                            // Disconnected ports can still have accumulated MIB
                            // counters; Padavan returns them when queried.
                            val mibRes = service.getEthMibStatus(index)
                            val counters = if (mibRes.isSuccessful) {
                                PadavanResponseParser.parseEthernetMibCounters(
                                    mibRes.body().orEmpty()
                                )
                            } else {
                                MibCounters()
                            }
                            index to counters
                        }
                    }.awaitAll().toMap()

                    links.mapIndexed { index, link ->
                        EthernetPortInfo(
                            portName = link.name,
                            portLink = link.speed,
                            mibCounters = countersByPort[index] ?: MibCounters()
                        )
                    }
                } else {
                    // Older/unsupported link page: still show the WAN port.
                    val mibRes = service.getEthMibStatus(0)
                    if (mibRes.isSuccessful) {
                        val body = mibRes.body().orEmpty()
                        listOf(
                            EthernetPortInfo(
                                portName = "WAN",
                                portLink = PadavanResponseParser.parseEthernetPortLink(body),
                                mibCounters = PadavanResponseParser.parseEthernetMibCounters(body)
                            )
                        )
                    } else {
                        emptyList()
                    }
                }

                val w2gInfo = PadavanResponseParser.parseWirelessStatusPage(w2gRes.body().orEmpty(), "2.4G")
                val w5gInfo = PadavanResponseParser.parseWirelessStatusPage(w5gRes.body().orEmpty(), "5G")

                emit(Result.success(com.example.padavancontrol.data.models.HardwareInfoData(w2gInfo, w5gInfo, ports)))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    override fun getVpnConfig(): Flow<Result<VpnConfig>> = flow {
        try {
            val response = getService().getPageContent("vpncli.asp")
            if (response.isSuccessful && response.body() != null) {
                val config = PadavanResponseParser.parseVpnConfig(response.body()!!, cachedVpn)
                cachedVpn = config
                emit(Result.success(config))
            } else {
                emit(Result.failure(IOException("HTTP Error: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun saveVpnConfig(config: VpnConfig): Boolean {
        return try {
            val fields = mutableMapOf<String, String>()
            fields["action_mode"] = " Apply "
            // Empty, matching vpncli.asp. The vpnc_* event masks restart the
            // VPN client; there is no `restart_vpncli` action script.
            fields["action_script"] = ""
            fields["current_page"] = "vpncli.asp"
            fields["next_page"] = ""
            fields["sid_list"] = "LANHostConfig;"
            
            fields["vpnc_enable"] = if (config.enable) "1" else "0"
            fields["vpnc_type"] = config.type
            fields["vpnc_peer"] = config.peer
            fields["vpnc_user"] = config.username
            fields["vpnc_pass"] = config.password
            fields["vpnc_auth"] = config.authType
            fields["vpnc_mppe"] = config.mppe
            fields["vpnc_mtu"] = config.mtu.toString()
            fields["vpnc_mru"] = config.mru.toString()
            fields["vpnc_pppd"] = config.pppdOptions
            fields["vpnc_sfw"] = config.firewall
            fields["vpnc_pdns"] = config.peerDns
            fields["vpnc_dgw"] = if (config.defaultGateway) "1" else "0"
            fields["vpnc_rnet"] = config.remoteNetwork
            fields["vpnc_rmsk"] = config.remoteMask
            
            fields["vpnc_ov_port"] = config.ovpnPort.toString()
            fields["vpnc_ov_prot"] = config.ovpnProtocol
            fields["vpnc_ov_mode"] = config.ovpnMode
            fields["vpnc_ov_auth"] = config.ovpnAuthType
            fields["vpnc_ov_mdig"] = config.ovpnDigest
            fields["vpnc_ov_ciph"] = config.ovpnCipher
            fields["vpnc_ov_clzo"] = config.ovpnLzo
            fields["vpnc_ov_atls"] = config.ovpnHmacSign
            fields["vpnc_ov_cnat"] = config.ovpnRouteOptions
            
            fields["ovpncli.client.conf"] = config.ovpnCustomConfig
            fields["ovpncli.ca.crt"] = config.caCert
            fields["ovpncli.client.crt"] = config.clientCert
            fields["ovpncli.client.key"] = config.clientKey
            fields["ovpncli.ta.key"] = config.tlsAuthKey
            
            fields["scripts.vpnc_server_script.sh"] = config.postScript
            
            val success = applySettingsAndVerify(fields)
            if (success) {
                cachedVpn = config
                true
            } else {
                false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override fun cancelActiveWork() {
        clearAllCaches()
        try {
            repositoryScope.cancel()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

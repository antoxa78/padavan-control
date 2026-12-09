package com.example.padavancontrol.discovery

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import com.example.padavancontrol.network.CertificatePinStore
import com.example.padavancontrol.network.RetrofitClient
import com.example.padavancontrol.network.buildTofuSslConfig
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

object RouterDiscoveryService {

    @Volatile
    private var certificatePinStore: CertificatePinStore? = null

    fun configureCertificatePinStore(store: CertificatePinStore) {
        certificatePinStore = store
    }

    // Discovery uses normal platform TLS validation. Self-signed routers are
    // accepted only when the caller supplies a pin store (manual login), not
    // while blindly sweeping the subnet.
    private val discoveryClient: OkHttpClient by lazy {
        buildClient(connectTimeoutMs = 2_000, readTimeoutMs = 2_000)
    }

    // Short-timeout client used when sweeping the local subnet.
    private val scanClient: OkHttpClient by lazy {
        buildClient(connectTimeoutMs = 400, readTimeoutMs = 500)
    }

    private fun buildClient(connectTimeoutMs: Long, readTimeoutMs: Long): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(connectTimeoutMs, TimeUnit.MILLISECONDS)
            .readTimeout(readTimeoutMs, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectionSpecs(listOf(RetrofitClient.customConnectionSpec, ConnectionSpec.CLEARTEXT))
            .build()

    private fun clientForUrl(url: String): OkHttpClient {
        val parsed = url.toHttpUrlOrNull() ?: return discoveryClient
        val pinStore = certificatePinStore
        if (parsed.scheme != "https" || pinStore == null) return discoveryClient

        val tlsConfig = buildTofuSslConfig(parsed.host, pinStore)
        return discoveryClient.newBuilder()
            .sslSocketFactory(tlsConfig.socketFactory, tlsConfig.trustManager)
            .hostnameVerifier(tlsConfig.hostnameVerifier)
            .build()
    }

    /**
     * Determines if a given IP address is in a private network range.
     */
    fun isPrivateIp(ip: String): Boolean {
        val cleanIp = ip.replace(Regex("^(https?://)?"), "").split(":")[0].split("/")[0]
        val privateRegex = Regex("^(127\\.0\\.0\\.1|10\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}|172\\.(1[6-9]|2\\d|3[0-1])\\.\\d{1,3}\\.\\d{1,3}|192\\.168\\.\\d{1,3}\\.\\d{1,3})$")
        return privateRegex.matches(cleanIp)
    }

    /**
     * Checks if a VPN is currently active on the device.
     */
    fun isVpnActive(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val activeNetwork = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
    }

    /**
     * Gets the connected Wi-Fi's DHCP Gateway IP Address.
     * Returns null if not on Wi-Fi or gateway is unrouteable.
     */
    @Suppress("DEPRECATION")
    fun getWifiGatewayIp(context: Context): String? {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return null

        val activeNetwork = connectivityManager.activeNetwork ?: return null
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return null

        // Ensure we are connected to Wi-Fi
        if (!capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            return null
        }

        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            ?: return null

        val dhcpInfo = try {
            wifiManager.dhcpInfo
        } catch (e: SecurityException) {
            null
        } ?: return null
        val gateway = dhcpInfo.gateway
        if (gateway == 0) return null

        // Convert Int IP to String
        return (gateway and 0xFF).toString() + "." +
                (gateway shr 8 and 0xFF) + "." +
                (gateway shr 16 and 0xFF) + "." +
                (gateway shr 24 and 0xFF)
    }

    /**
     * Returns the /24 candidates around the phone's current IPv4 address.
     * This makes discovery work when the Padavan device is an AP rather than
     * the DHCP gateway.
     */
    fun localSubnetIps(context: Context): List<String> {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return emptyList()
        val activeNetwork = connectivityManager.activeNetwork ?: return emptyList()
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return emptyList()
        // Only sweep a LAN. Scanning a cellular /24 is wasteful and can look
        // like abuse to the carrier.
        if (!capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            return emptyList()
        }
        val linkProperties = connectivityManager.getLinkProperties(activeNetwork) ?: return emptyList()
        val ipv4 = linkProperties.linkAddresses
            .map { it.address }
            .filterIsInstance<Inet4Address>()
            .firstOrNull() ?: return emptyList()
        val parts = ipv4.hostAddress?.split(".") ?: return emptyList()
        if (parts.size != 4)
            return emptyList()
        val prefix = parts.take(3).joinToString(".")
        return (1..254).map { "$prefix.$it" }
    }

    /**
     * Sweeps the phone's /24 in parallel. Detection is deliberately name
     * agnostic: any /index.asp that challenges with Basic auth, identifies
     * itself as httpd, or contains known Padavan UI markers is returned.
     *
     * The sweep is done with a deliberately small concurrency and a little
     * jitter. A 32-way burst can momentarily overload weak routers that also
     * serve DHCP/DNS for the LAN, causing browser DNS timeouts. HTTP is tried
     * first; HTTPS is only swept when nothing answered, so LANs with a normal
     * HTTP router are not probed twice.
     */
    suspend fun scanLocalSubnet(context: Context): List<String> = coroutineScope {
        val ips = localSubnetIps(context)
        if (ips.isEmpty())
            return@coroutineScope emptyList()

        val httpResults = sweepSubnet(ips, "http")

        // A strong Padavan marker (firmware page markers or the httpd server
        // header) means the router was found. A weak Basic-auth-only match can
        // be a NAS or printer, so in that case still probe HTTPS for hosts
        // that did not answer HTTP instead of letting it mask a TLS-only
        // Padavan.
        if (httpResults.any { it.strongMatch }) {
            return@coroutineScope httpResults
                .map { it.baseUrl }
                .distinct()
                .sortedBy { lastOctetOf(it) }
        }

        val httpHosts = httpResults.mapNotNull { it.baseUrl.toHttpUrlOrNull()?.host }.toSet()
        val remainingIps = ips.filter { it !in httpHosts }

        // Padavan can be configured to serve its admin UI over TLS only.
        val httpsResults = if (remainingIps.isEmpty()) {
            emptyList()
        } else {
            sweepSubnet(remainingIps, "https")
        }

        (httpResults + httpsResults)
            .map { it.baseUrl }
            .distinct()
            .sortedBy { lastOctetOf(it) }
    }

    private fun lastOctetOf(baseUrl: String): Int =
        baseUrl.toHttpUrlOrNull()?.host
            ?.substringAfterLast('.')
            ?.toIntOrNull()
            ?: 0

    private data class ProbeResult(val baseUrl: String, val strongMatch: Boolean)

    private suspend fun sweepSubnet(ips: List<String>, scheme: String): List<ProbeResult> = coroutineScope {
        val limiter = Semaphore(12)
        ips.map { ip ->
            async(Dispatchers.IO) {
                limiter.withPermit {
                    // Spread ARP/HTTP probes instead of firing them in a tight
                    // burst. This has negligible impact on total scan time.
                    delay(5L + kotlin.random.Random.nextLong(20L))
                    probeBaseUrl("$scheme://$ip", scanClient)
                }
            }
        }.awaitAll()
            .filterNotNull()
    }

    suspend fun probeIp(ip: String): Boolean = resolveRouterBaseUrl(ip) != null

    /**
     * Resolves the working base URL (scheme included) for a router address.
     * A bare IP or hostname is tried over HTTP first and then HTTPS, so a
     * router that only serves its web UI over TLS can still be reached.
     */
    suspend fun resolveRouterBaseUrl(address: String): String? {
        for (baseUrl in candidateBaseUrls(address)) {
            val resolved = probeBaseUrl(baseUrl, clientForUrl(baseUrl))
            if (resolved != null) return resolved.baseUrl
        }
        return null
    }

    /**
     * Returns the base URLs (possibly both HTTP and HTTPS) worth probing for
     * the supplied address. Explicit schemes and HTTPS-only ports are
     * respected, while bare addresses fall back to HTTPS after HTTP.
     */
    internal fun candidateBaseUrls(address: String): List<String> {
        val trimmed = address.trim().trimEnd('/')
        if (trimmed.isEmpty()) return emptyList()

        val scheme = when {
            trimmed.startsWith("http://", ignoreCase = true) -> "http"
            trimmed.startsWith("https://", ignoreCase = true) -> "https"
            else -> null
        }
        val withoutScheme = if (scheme != null) trimmed.substringAfter("://") else trimmed
        val authorityRaw = withoutScheme.substringBefore('/')
        if (authorityRaw.isBlank()) return emptyList()
        // Bare IPv6 literals must be bracketed in a URL authority.
        val authority = if (authorityRaw.count { it == ':' } > 1 && !authorityRaw.startsWith("[")) {
            "[$authorityRaw]"
        } else {
            authorityRaw
        }

        if (scheme != null) return listOf("$scheme://$authority")

        val isHttpsPort = authority.endsWith(":443") || authority.endsWith(":8443")
        return if (isHttpsPort) {
            listOf("https://$authority")
        } else {
            listOf("http://$authority", "https://$authority")
        }
    }

    /**
     * Name-agnostic router probe. Returns the canonical base URL that
     * answered, which may differ from [baseUrl] after a redirect.
     */
    private suspend fun probeBaseUrl(baseUrl: String, client: OkHttpClient): ProbeResult? =
        withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder().url("$baseUrl/index.asp").build()
                client.newCall(request).execute().use { response ->
                    val strongMatch = padavanMatchStrength(response) ?: return@withContext null

                    val finalUrl = response.request.url
                    val isDefaultPort =
                        (finalUrl.scheme == "http" && finalUrl.port == 80) ||
                            (finalUrl.scheme == "https" && finalUrl.port == 443)
                    val host = if (finalUrl.host.contains(':')) "[${finalUrl.host}]" else finalUrl.host
                    val port = if (isDefaultPort) "" else ":${finalUrl.port}"
                    return@withContext ProbeResult(
                        baseUrl = "${finalUrl.scheme}://$host$port",
                        strongMatch = strongMatch
                    )
                }
            } catch (e: Exception) {
                // Silently ignore connection errors during network discovery scans
                null
            }
        }

    /**
     * Returns true for a strong Padavan match (page markers or `Server: httpd`),
     * false for a Basic-auth-only challenge, and null when this is not Padavan.
     */
    private fun padavanMatchStrength(response: okhttp3.Response): Boolean? {
        val server = response.header("Server")
        val serverIsHttpd = server != null && server.contains("httpd", ignoreCase = true)

        if (response.isSuccessful) {
            val body = response.body.string()
            if (body.contains("<title>Padavan", ignoreCase = true) ||
                body.contains("Padavan", ignoreCase = true) ||
                body.contains("RT-N56U", ignoreCase = true) ||
                body.contains("RM-AC2100", ignoreCase = true) ||
                body.contains("/bootstrap.js", ignoreCase = true) ||
                body.contains("/bootstrap/js/bootstrap.min.js", ignoreCase = true) ||
                body.contains("/state.js", ignoreCase = true) ||
                body.contains("login.js", ignoreCase = true)
            ) {
                return true
            }
        }

        if (serverIsHttpd) {
            // Server: httpd is common to several embedded web servers. It is
            // only a strong match when it also issues a Basic-auth challenge
            // (Padavan's login page) or when the body already matched above.
            val authHeader = response.header("WWW-Authenticate")
            if (authHeader != null && authHeader.contains("Basic", ignoreCase = true)) {
                return true
            }
        }

        // A bare Basic challenge is only a candidate; the device may be a NAS
        // or printer rather than a Padavan router.
        val authHeader = response.header("WWW-Authenticate")
        if (authHeader != null && authHeader.contains("Basic", ignoreCase = true)) {
            return false
        }
        return null
    }

    /**
     * Broadcasts SSDP M-SEARCH packet to discover local devices.
     * Listens for replies up to 2.0s and parses locations.
     */
    suspend fun discoverViaSsdp(): List<String> = withContext(Dispatchers.IO) {
        val discoveredIps = mutableListOf<String>()
        val multicastGroup = "239.255.255.250"
        val port = 1900
        val timeoutMs = 2000

        val mSearchRequest = """
            M-SEARCH * HTTP/1.1
            HOST: $multicastGroup:$port
            MAN: "ssdp:discover"
            MX: 2
            ST: ssdp:all
            
            
        """.trimIndent().replace("\n", "\r\n")

        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket()
            socket.soTimeout = timeoutMs

            val groupAddress = InetAddress.getByName(multicastGroup)
            val sendData = mSearchRequest.toByteArray()
            val sendPacket = DatagramPacket(sendData, sendData.size, groupAddress, port)

            // Send discovery packet
            socket.send(sendPacket)

            // Buffer for receiving replies
            val receiveData = ByteArray(1024)
            val startTime = System.currentTimeMillis()

            while (System.currentTimeMillis() - startTime < timeoutMs) {
                val receivePacket = DatagramPacket(receiveData, receiveData.size)
                try {
                    socket.receive(receivePacket)
                    val response = String(receivePacket.data, 0, receivePacket.length)
                    val ip = receivePacket.address.hostAddress

                    if (ip != null && !discoveredIps.contains(ip)) {
                        // Scan headers of response for Location pointing to UPnP description
                        val lines = response.split("\r\n")
                        var locationUrl: String? = null
                        for (line in lines) {
                            if (line.startsWith("LOCATION:", ignoreCase = true)) {
                                locationUrl = line.substring(9).trim()
                                break
                            }
                        }

                        if (locationUrl != null) {
                            // Verify if it is Padavan
                            if (verifyUpnpDevice(locationUrl)) {
                                resolveRouterBaseUrl(ip)?.let { discoveredIps.add(it) }
                            }
                        } else {
                            // Fast check/probe if no LOCATION header (fallback)
                            resolveRouterBaseUrl(ip)?.let { discoveredIps.add(it) }
                        }
                    }
                } catch (e: SocketTimeoutException) {
                    break
                } catch (e: Exception) {
                    // Ignore packet parsing errors
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            socket?.close()
        }
        return@withContext discoveredIps
    }

    private suspend fun verifyUpnpDevice(locationUrl: String): Boolean = withContext(Dispatchers.IO) {
        val client = clientForUrl(locationUrl)
        try {
            val request = Request.Builder().url(locationUrl).build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val xml = response.body.string()
                    if (xml.contains("RT-N56U", ignoreCase = true) ||
                        xml.contains("Padavan", ignoreCase = true) ||
                        xml.contains("newifi", ignoreCase = true)) {
                        return@withContext true
                    }
                }
            }
        } catch (e: Exception) {
            // Fail silently
        }
        return@withContext false
    }
}

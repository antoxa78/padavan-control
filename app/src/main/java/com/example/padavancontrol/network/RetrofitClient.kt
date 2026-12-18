package com.example.padavancontrol.network

import okhttp3.ConnectionSpec
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.TlsVersion
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.scalars.ScalarsConverterFactory
import java.util.concurrent.TimeUnit

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.channels.BufferOverflow

/**
 * Thread-safe singleton managing OkHttp + Retrofit instances.
 *
 * Uses an idempotent [initialize] that only rebuilds when the IP address
 * actually changes, and a [forceReinitialize] escape-hatch for credential
 * rotations (e.g., after the user edits Settings → Router IP).
 */
object RetrofitClient {
    private val _unauthorizedEvents = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val unauthorizedEvents: SharedFlow<Unit> = _unauthorizedEvents.asSharedFlow()

    fun notifyUnauthorized() {
        _unauthorizedEvents.tryEmit(Unit)
    }

    @Volatile
    private var currentIp: String? = null

    @Volatile
    private var certificatePinStore: CertificatePinStore? = null

    @Volatile
    private var usernameProvider: () -> String = { "" }

    @Volatile
    private var passwordProvider: () -> String = { "" }

    @Volatile
    private var retrofitInstance: Retrofit? = null

    @Volatile
    private var apiServiceInstance: PadavanApiService? = null

    @Volatile
    private var activeClient: OkHttpClient? = null

    /**
     * Idempotent initialization. Only rebuilds the HTTP stack when the
     * resolved base URL differs from the one already in use.
     */
    fun initialize(
        ipAddress: String,
        usernameProvider: () -> String,
        passwordProvider: () -> String,
        certificatePinStore: CertificatePinStore? = null
    ) {
        val formattedIp = requireValidAddress(ipAddress)

        // Lock-free fast path for already initialized state
        if (formattedIp == currentIp && apiServiceInstance != null) {
            this.usernameProvider = usernameProvider
            this.passwordProvider = passwordProvider
            if (certificatePinStore != null) {
                this.certificatePinStore = certificatePinStore
            }
            return
        }

        synchronized(this) {
            // Double-check under lock
            if (formattedIp == currentIp && apiServiceInstance != null) {
                this.usernameProvider = usernameProvider
                this.passwordProvider = passwordProvider
                if (certificatePinStore != null) {
                    this.certificatePinStore = certificatePinStore
                }
                return
            }

            this.currentIp = formattedIp
            this.usernameProvider = usernameProvider
            this.passwordProvider = passwordProvider
            if (certificatePinStore != null) {
                this.certificatePinStore = certificatePinStore
            }
            rebuildClient()
        }
    }

    /**
     * Force a full rebuild regardless of whether the IP changed.
     * Use when credentials have been modified in SettingsScreen.
     */
    @Synchronized
    fun forceReinitialize(
        ipAddress: String,
        usernameProvider: () -> String,
        passwordProvider: () -> String,
        certificatePinStore: CertificatePinStore? = null
    ) {
        this.currentIp = requireValidAddress(ipAddress)
        this.usernameProvider = usernameProvider
        this.passwordProvider = passwordProvider
        if (certificatePinStore != null) {
            this.certificatePinStore = certificatePinStore
        }
        rebuildClient()
    }

    fun getApiService(): PadavanApiService {
        return apiServiceInstance
            ?: throw IllegalStateException("RetrofitClient.initialize() must be called before getApiService()")
    }

    /** Returns true if a valid API service has been built. */
    fun isInitialized(): Boolean = apiServiceInstance != null

    internal fun formatIp(ipAddress: String): String {
        val trimmed = ipAddress.trim()
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            val schemeEnd = trimmed.indexOf("://")
            val normalized = trimmed.substring(0, schemeEnd).lowercase() +
                trimmed.substring(schemeEnd)
            return if (normalized.endsWith("/")) normalized else "$normalized/"
        }
        val colonCount = trimmed.count { it == ':' }
        val isHttpsPort = colonCount == 1 &&
            (trimmed.endsWith(":443") || trimmed.contains(":443/") ||
                trimmed.endsWith(":8443") || trimmed.contains(":8443/"))
        val scheme = if (isHttpsPort) "https://" else "http://"
        val authority = trimmed.trimEnd('/')
        val urlAuthority = if (authority.count { it == ':' } > 1 && !authority.startsWith("[")) {
            "[$authority]"
        } else {
            authority
        }
        return "$scheme$urlAuthority/"
    }

    /**
     * Validates an address before it is stored in the singleton. Leaving the
     * previous, valid state intact on bad input prevents Retrofit from throwing
     * halfway through a rebuild and then continuing to use a stale client.
     */
    private fun requireValidAddress(ipAddress: String): String {
        require(RouterAddressValidator.isValid(ipAddress)) {
            "Invalid router address: ${ipAddress.ifBlank { "(blank)" }}"
        }
        val formatted = formatIp(ipAddress)
        require(formatted.toHttpUrlOrNull() != null) {
            "Invalid router address: ${ipAddress.ifBlank { "(blank)" }}"
        }
        return formatted
    }

    private val currentOrigin: HttpUrl?
        get() = currentIp?.toHttpUrlOrNull()

    private val allowedCipherSuites = listOf(
        // DH+AESGCM
        "TLS_ECDHE_ECDSA_WITH_AES_128_GCM_SHA256",
        "TLS_ECDHE_ECDSA_WITH_AES_256_GCM_SHA384",
        "TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256",
        "TLS_ECDHE_RSA_WITH_AES_256_GCM_SHA384",
        "TLS_DHE_RSA_WITH_AES_128_GCM_SHA256",
        "TLS_DHE_RSA_WITH_AES_256_GCM_SHA384",

        // DH+AES256
        "TLS_ECDHE_ECDSA_WITH_AES_256_CBC_SHA384",
        "TLS_ECDHE_ECDSA_WITH_AES_256_CBC_SHA",
        "TLS_ECDHE_RSA_WITH_AES_256_CBC_SHA384",
        "TLS_ECDHE_RSA_WITH_AES_256_CBC_SHA",
        "TLS_DHE_RSA_WITH_AES_256_CBC_SHA256",
        "TLS_DHE_RSA_WITH_AES_256_CBC_SHA",

        // DH+AES
        "TLS_ECDHE_ECDSA_WITH_AES_128_CBC_SHA256",
        "TLS_ECDHE_ECDSA_WITH_AES_128_CBC_SHA",
        "TLS_ECDHE_RSA_WITH_AES_128_CBC_SHA256",
        "TLS_ECDHE_RSA_WITH_AES_128_CBC_SHA",
        "TLS_DHE_RSA_WITH_AES_128_CBC_SHA256",
        "TLS_DHE_RSA_WITH_AES_128_CBC_SHA",

        // DH+3DES
        "TLS_ECDHE_RSA_WITH_3DES_EDE_CBC_SHA",
        "TLS_DHE_RSA_WITH_3DES_EDE_CBC_SHA",

        // RSA+AES
        "TLS_RSA_WITH_AES_128_GCM_SHA256",
        "TLS_RSA_WITH_AES_256_GCM_SHA384",
        "TLS_RSA_WITH_AES_128_CBC_SHA256",
        "TLS_RSA_WITH_AES_256_CBC_SHA256",
        "TLS_RSA_WITH_AES_128_CBC_SHA",
        "TLS_RSA_WITH_AES_256_CBC_SHA",

        // RSA+3DES
        "TLS_RSA_WITH_3DES_EDE_CBC_SHA"
    )

    val customConnectionSpec: ConnectionSpec by lazy {
        ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS)
            .tlsVersions(TlsVersion.TLS_1_2, TlsVersion.TLS_1_3)
            .cipherSuites(*allowedCipherSuites.toTypedArray())
            .build()
    }

    private fun rebuildClient() {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }

        val authInterceptor = BasicAuthInterceptor(
            usernameProvider = { this.usernameProvider() },
            passwordProvider = { this.passwordProvider() },
            targetOriginProvider = { currentOrigin }
        )

        val timeoutInterceptor = okhttp3.Interceptor { chain ->
            val request = chain.request()
            val timeoutHeader = request.header("Custom-Read-Timeout")
            if (timeoutHeader != null) {
                val timeoutMs = timeoutHeader.toLongOrNull() ?: 5000L
                chain.withReadTimeout(timeoutMs.toInt(), TimeUnit.MILLISECONDS)
                    .proceed(request.newBuilder().removeHeader("Custom-Read-Timeout").build())
            } else {
                chain.proceed(request)
            }
        }

        val authenticator = BasicAuthenticator(
            usernameProvider = { this.usernameProvider() },
            passwordProvider = { this.passwordProvider() },
            expectedOriginProvider = { currentOrigin }
        )

        val clientBuilder = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .authenticator(authenticator)
            .addInterceptor(timeoutInterceptor)
            .addInterceptor(logging)
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .connectionSpecs(listOf(customConnectionSpec, ConnectionSpec.CLEARTEXT))

        val origin = currentOrigin
        if (origin?.scheme == "https") {
            // Platform-trusted certificates are accepted normally. Padavan's
            // self-signed certificate is pinned on first use and must match
            // on every later connection; there is no trust-all path.
            val tlsConfig = buildTofuSslConfig(origin.host, certificatePinStore)
            clientBuilder.sslSocketFactory(tlsConfig.socketFactory, tlsConfig.trustManager)
            clientBuilder.hostnameVerifier(tlsConfig.hostnameVerifier)
        }

        val client = clientBuilder.build()

        activeClient?.let { oldClient ->
            try {
                oldClient.dispatcher.executorService.shutdown()
                oldClient.connectionPool.evictAll()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        activeClient = client

        val baseUrl = currentIp
            ?: throw IllegalStateException("RetrofitClient.initialize() must be called before building Retrofit")
        val retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(ScalarsConverterFactory.create())
            .build()

        retrofitInstance = retrofit
        apiServiceInstance = retrofit.create(PadavanApiService::class.java)
    }
}

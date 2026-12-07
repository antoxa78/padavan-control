package com.example.padavancontrol.network

import java.security.KeyStore
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManager
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

/**
 * Trust manager for Padavan routers that use self-signed certificates.
 *
 * Platform-trusted certificates are accepted normally. A certificate that
 * the platform does not trust is accepted only on first use for a host and
 * is then pinned; a later certificate for that host is rejected unless its
 * SHA-256 fingerprint matches the pin.
 */
internal class TofuTrustManager(
    private val expectedHost: String,
    private val pinStore: CertificatePinStore?
) : X509TrustManager {

    private val platformTrustManager: X509TrustManager = run {
        val factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        factory.init(null as KeyStore?)
        factory.trustManagers
            .filterIsInstance<X509TrustManager>()
            .firstOrNull()
            ?: throw IllegalStateException("No platform X509TrustManager available")
    }

    @Synchronized
    override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
        val certificates = chain ?: throw CertificateException("No server certificate")
        if (certificates.isEmpty()) throw CertificateException("No server certificate")

        try {
            platformTrustManager.checkServerTrusted(certificates, authType)
            return
        } catch (_: CertificateException) {
            // Self-signed or private CA. Fall back to the per-host pin below.
        }

        val host = expectedHost.lowercase()
        val fingerprint = certificates[0].sha256Fingerprint()
        val storedPin = pinStore?.getCertificatePin(host)

        when {
            pinStore == null -> throw CertificateException("Untrusted certificate for $host")
            storedPin == null -> pinStore.saveCertificatePin(host, fingerprint)
            !storedPin.equals(fingerprint, ignoreCase = true) ->
                throw CertificateException("Pinned certificate mismatch for $host")
        }
    }

    override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {
        val certificates = chain ?: throw CertificateException("No client certificate")
        platformTrustManager.checkClientTrusted(certificates, authType)
    }

    override fun getAcceptedIssuers(): Array<X509Certificate> = platformTrustManager.acceptedIssuers
}

internal data class TofuSslConfig(
    val socketFactory: SSLSocketFactory,
    val trustManager: X509TrustManager,
    val hostnameVerifier: HostnameVerifier
)

internal fun buildTofuSslConfig(
    host: String,
    pinStore: CertificatePinStore?
): TofuSslConfig {
    val trustManager = TofuTrustManager(host, pinStore)
    val sslContext = SSLContext.getInstance("TLS")
    sslContext.init(null, arrayOf<TrustManager>(trustManager), SecureRandom())

    val defaultHostnameVerifier = HttpsURLConnection.getDefaultHostnameVerifier()
    val hostnameVerifier = HostnameVerifier { hostname, session ->
        val certificate = session.peerCertificates
            .filterIsInstance<X509Certificate>()
            .firstOrNull()
        val storedPin = pinStore?.getCertificatePin(host.lowercase())
        val presentedPin = certificate?.sha256Fingerprint()

        // The per-host pin is the identity check for self-signed routers.
        if (storedPin != null && presentedPin != null &&
            storedPin.equals(presentedPin, ignoreCase = true)
        ) {
            true
        } else {
            defaultHostnameVerifier.verify(hostname, session)
        }
    }

    return TofuSslConfig(sslContext.socketFactory, trustManager, hostnameVerifier)
}

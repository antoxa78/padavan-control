package com.example.padavancontrol.network

import android.annotation.SuppressLint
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
// Custom validation is required to trust a Padavan self-signed certificate on
// first use. The platform trust manager still validates public certificates;
// self-signed certificates must be currently valid and then match the
// per-host SHA-256 pin, so this never becomes a trust-all manager.
@SuppressLint("CustomX509TrustManager")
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

    override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
        val certificates = chain ?: throw CertificateException("No server certificate")
        if (certificates.isEmpty()) throw CertificateException("No server certificate")

        val host = expectedHost.lowercase()
        certificates[0].checkValidity()
        val fingerprint = certificates[0].sha256Fingerprint()
        synchronized(pinLock) {
            val storedPin = pinStore?.getCertificatePin(host)
            if (storedPin != null) {
                if (!storedPin.equals(fingerprint, ignoreCase = true)) {
                    throw CertificateException("Pinned certificate mismatch for $host")
                }
                return
            }
            try {
                platformTrustManager.checkServerTrusted(certificates, authType)
            } catch (e: CertificateException) {
                if (pinStore == null) throw e
                pinStore.saveCertificatePin(host, fingerprint)
            }
        }
    }

    override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {
        val certificates = chain ?: throw CertificateException("No client certificate")
        platformTrustManager.checkClientTrusted(certificates, authType)
    }

    override fun getAcceptedIssuers(): Array<X509Certificate> = platformTrustManager.acceptedIssuers

    private companion object {
        // Discovery and the API client can create independent trust managers.
        val pinLock = Any()
    }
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
        if (!hostname.equals(host, ignoreCase = true)) return@HostnameVerifier false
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

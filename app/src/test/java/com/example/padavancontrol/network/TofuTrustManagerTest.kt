package com.example.padavancontrol.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.security.cert.CertificateException
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import javax.net.ssl.SSLSession
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class TofuTrustManagerTest {

    private class FakePinStore : CertificatePinStore {
        val pins = mutableMapOf<String, String>()
        var clearCount = 0

        override fun getCertificatePin(host: String): String? = pins[host]

        override fun saveCertificatePin(host: String, fingerprint: String) {
            pins[host] = fingerprint
        }

        override fun clearCertificatePins() {
            pins.clear()
            clearCount++
        }
    }

    private val host = "192.168.1.1"
    private val pinStore = FakePinStore()
    private val trustManager = TofuTrustManager(host, pinStore)

    private fun certificate(name: String): X509Certificate {
        val stream = checkNotNull(javaClass.classLoader?.getResourceAsStream("certs/$name")) {
            "Missing test certificate $name"
        }
        return stream.use {
            CertificateFactory.getInstance("X.509").generateCertificate(it) as X509Certificate
        }
    }

    @Test
    fun firstUsePinsTheSelfSignedCertificate() {
        val certificate = certificate("router1.pem")

        trustManager.checkServerTrusted(arrayOf(certificate), "RSA")

        val pin = pinStore.getCertificatePin(host)
        assertNotNull(pin)
        assertEquals(certificate.sha256Fingerprint(), pin)
    }

    @Test
    fun sameCertificateIsAcceptedOnLaterConnections() {
        val certificate = certificate("router1.pem")

        trustManager.checkServerTrusted(arrayOf(certificate), "RSA")
        trustManager.checkServerTrusted(arrayOf(certificate), "RSA")

        assertEquals(1, pinStore.pins.size)
    }

    @Test
    fun pinnedCertificateCannotAuthorizeADifferentHostname() {
        val certificate = certificate("router1.pem")
        trustManager.checkServerTrusted(arrayOf(certificate), "RSA")
        val session = mock(SSLSession::class.java)
        `when`(session.peerCertificates).thenReturn(arrayOf(certificate))
        val verifier = buildTofuSslConfig(host, pinStore).hostnameVerifier
        assertFalse(verifier.verify("another-router", session))
    }

    @Test
    fun changedCertificateIsRejected() {
        trustManager.checkServerTrusted(arrayOf(certificate("router1.pem")), "RSA")

        assertThrows(CertificateException::class.java) {
            trustManager.checkServerTrusted(arrayOf(certificate("router2.pem")), "RSA")
        }
    }

    @Test
    fun noPinStoreRejectsSelfSignedCertificate() {
        val trustWithoutStore = TofuTrustManager(host, null)

        assertThrows(CertificateException::class.java) {
            trustWithoutStore.checkServerTrusted(arrayOf(certificate("router1.pem")), "RSA")
        }
    }

    @Test
    fun resettingTheStoreAllowsTheNewCertificateToBePinned() {
        val first = certificate("router1.pem")
        trustManager.checkServerTrusted(arrayOf(first), "RSA")

        pinStore.clearCertificatePins()
        assertNull(pinStore.getCertificatePin(host))

        val second = certificate("router2.pem")
        trustManager.checkServerTrusted(arrayOf(second), "RSA")

        assertEquals(second.sha256Fingerprint(), pinStore.getCertificatePin(host))
    }
}

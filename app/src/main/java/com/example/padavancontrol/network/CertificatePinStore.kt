package com.example.padavancontrol.network

/**
 * Stores the SHA-256 fingerprint of the certificate trusted for a router
 * host. The first successful TLS connection pins the certificate; later
 * connections must present the same certificate.
 */
interface CertificatePinStore {
    fun getCertificatePin(host: String): String?
    fun saveCertificatePin(host: String, fingerprint: String)
    fun clearCertificatePins()
}

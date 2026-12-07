package com.example.padavancontrol.network

import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.util.Locale

internal fun X509Certificate.sha256Fingerprint(): String =
    MessageDigest.getInstance("SHA-256")
        .digest(encoded)
        .joinToString(":") { byte -> String.format(Locale.US, "%02X", byte) }

package com.example.padavancontrol.network

import okhttp3.HttpUrl

/**
 * Returns true only when both URLs use the same scheme, host and effective
 * port. Basic credentials must never be attached to a different origin, even
 * if the host name is the same (for example HTTP vs HTTPS or :80 vs :8080).
 */
internal fun HttpUrl.isSameOriginAs(other: HttpUrl?): Boolean {
    if (other == null) return false
    return scheme.equals(other.scheme, ignoreCase = true) &&
        host.equals(other.host, ignoreCase = true) &&
        port == other.port
}

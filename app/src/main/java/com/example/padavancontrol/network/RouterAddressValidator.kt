package com.example.padavancontrol.network

/**
 * Central validation for router addresses entered on the login and settings
 * screens. Accepts:
 *
 *  - IPv4 / IPv6 literals (including IPv4-mapped IPv6 and an optional port
 *    for IPv4/IPv6-in-brackets)
 *  - hostnames (including single-label LAN names and "localhost")
 *  - an optional http:// or https:// scheme and a trailing slash
 *
 * Paths, query strings, empty values, out-of-range IPv4 octets and invalid
 * ports are rejected so a typo can never be persisted as the router address.
 */
object RouterAddressValidator {

    private val ipv4 = Regex(
        "^(?:(?:25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}" +
            "(?:25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$"
    )

    private val hostLabel = "[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?"
    private val hostname = Regex("^$hostLabel(?:\\.$hostLabel)*$")

    // IPv6 validation: either eight groups without "::", or one "::"
    // compression with at most seven explicit groups.
    private fun isValidIpv6(host: String): Boolean {
        if (!host.contains(':')) return false
        // Zone IDs (fe80::1%wlan0) cannot be represented in an OkHttp URL; do
        // not accept them.
        if (host.contains('%')) return false
        if (host.contains(":::")) return false

        // An embedded IPv4 suffix is allowed (::ffff:192.168.1.1). Validate
        // the suffix, then treat it as two placeholder groups for the shape
        // check.
        if (host.contains('.')) {
            val lastColon = host.lastIndexOf(':')
            if (lastColon == -1) return false
            val ipv4Part = host.substring(lastColon + 1)
            if (!ipv4.matches(ipv4Part)) return false
            return isValidIpv6(host.substring(0, lastColon + 1) + "0:0")
        }

        val compression = host.indexOf("::")
        if (compression != -1 && host.indexOf("::", compression + 1) != -1) return false

        val grouped = if (compression != -1) host.replace("::", ":") else host
        val groups = grouped.split(':')
        if (compression == -1 && groups.size != 8) return false
        if (compression != -1 && groups.size > 8) return false
        return groups.all { group ->
            group.isEmpty() ||
                (group.length in 1..4 && group.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' })
        }
    }

    /**
     * Returns a normalized address (scheme, trailing slash and spaces removed)
     * or null when [input] is not a usable router address.
     */
    fun normalize(input: String): String? {
        var value = input.trim()
        if (value.isEmpty()) return null

        value = value.replaceFirst(Regex("^https?://", RegexOption.IGNORE_CASE), "")
        value = value.trimEnd('/')
        if (value.isEmpty() || value.contains('/') || value.contains('?') || value.contains('#')) {
            return null
        }

        val host: String
        val portText: String?

        if (value.startsWith("[")) {
            val closingBracket = value.indexOf(']')
            if (closingBracket <= 1) return null
            host = value.substring(1, closingBracket)
            val remainder = value.substring(closingBracket + 1)
            portText = when {
                remainder.isEmpty() -> null
                remainder.startsWith(":") -> remainder.substring(1)
                else -> return null
            }
        } else {
            when (value.count { it == ':' }) {
                0 -> {
                    host = value
                    portText = null
                }
                1 -> {
                    val separator = value.indexOf(':')
                    host = value.substring(0, separator)
                    portText = value.substring(separator + 1)
                }
                else -> {
                    // Bare IPv6 literal without a port.
                    host = value
                    portText = null
                }
            }
        }

        if (host.isEmpty()) return null
        if (portText != null) {
            val port = portText.toIntOrNull() ?: return null
            if (port !in 1..65535) return null
        }

        val looksLikeIpv4 = host.contains('.') && host.all { it.isDigit() || it == '.' }
        val validHost = host.equals("localhost", ignoreCase = true) ||
            ipv4.matches(host) ||
            isValidIpv6(host) ||
            // A dotted numeric string that failed the IPv4 range check must
            // not fall through to the hostname rule.
            (!looksLikeIpv4 && hostname.matches(host))

        return if (validHost) value else null
    }

    fun isValid(input: String): Boolean = normalize(input) != null

    /**
     * Like [normalize], but keeps an explicitly supplied scheme (lower-cased)
     * so an HTTPS-only router address is not silently downgraded to HTTP when
     * it is saved again.
     */
    fun canonicalize(input: String): String? {
        val authority = normalize(input) ?: return null
        val trimmed = input.trim()
        val scheme = when {
            trimmed.startsWith("https://", ignoreCase = true) -> "https"
            trimmed.startsWith("http://", ignoreCase = true) -> "http"
            else -> null
        }
        val urlAuthority = if (authority.count { it == ':' } > 1 && !authority.startsWith("[")) {
            // Bare IPv6 literals must be bracketed when used as a URL host.
            "[$authority]"
        } else {
            authority
        }
        return if (scheme != null) "$scheme://$urlAuthority" else urlAuthority
    }
}

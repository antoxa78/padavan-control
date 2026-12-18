package com.example.padavancontrol.ui.screens

internal data class WirelessAuthChoice(
    val label: String,
    val authMode: String,
    val wpaMode: String
)

/**
 * General-page wireless mode options as exposed by Padavan's
 * Advanced_Wireless_Content.asp (5 GHz) and Advanced_Wireless2g_Content.asp
 * (2.4 GHz).
 */
internal fun wirelessModeOptions(is5GHz: Boolean): List<Pair<String, String>> = if (is5GHz) {
    listOf(
        "a/n/ac/ax Mixed" to "5",
        "a/n/ac Mixed (*)" to "4",
        "n/ac Mixed" to "3",
        "a/n Mixed" to "2",
        "n Only" to "1",
        "a Only" to "0"
    )
} else {
    listOf(
        "b/g/n/ax Mixed" to "6",
        "b/g/n Mixed" to "2",
        "b/g Mixed" to "1",
        "g/n Mixed (*)" to "5",
        "n Only" to "3",
        "g Only" to "4",
        "b Only" to "0"
    )
}

/** Channel bandwidth options; 5 GHz adds the 160 MHz (value 3) mode. */
internal fun wirelessBandwidthOptions(is5GHz: Boolean): List<Pair<String, String>> = if (is5GHz) {
    listOf(
        "20 MHz" to "0",
        "20/40 MHz" to "1",
        "20/40/80 MHz" to "2",
        "20/40/80/160 MHz" to "3"
    )
} else {
    listOf(
        "20 MHz" to "0",
        "20/40 MHz" to "1"
    )
}

internal fun wirelessExtensionChannelOptions(is5GHz: Boolean): List<Pair<String, String>> = if (is5GHz) {
    listOf("Auto" to "1")
} else {
    listOf("Below" to "0", "Above" to "1")
}

/**
 * Mirrors the channel lists built by Padavan's wireless.js / wireless_2g.js
 * for the selected regulatory region. The current router value is appended
 * if the firmware reports a channel outside our generated list so the UI
 * never silently displays "Auto" for a configured channel.
 */
internal fun wirelessChannelOptions(
    is5GHz: Boolean,
    countryCode: String,
    currentChannel: String = ""
): List<Pair<String, String>> {
    val code = countryCode.trim().uppercase()
    val channels: List<Int> = if (is5GHz) {
        when (code) {
            "AL", "DZ", "AU", "BH", "BY", "CA", "CL", "CO", "CR", "DO", "SV",
            "GT", "HN", "HK", "IN", "IL", "JO", "KZ", "LB", "MO", "MK", "MY",
            "MX", "NZ", "NO", "OM", "PK", "PA", "PR", "QA", "CN", "RO", "RU",
            "SA", "SG", "SY", "TH", "UA", "AE", "US", "VN", "YE", "ZW" ->
                listOf(0, 36, 40, 44, 48, 149, 153, 157, 161, 165)
            "AT", "BE", "BR", "BG", "CY", "DK", "EE", "FI", "DE", "GR", "HU",
            "IS", "IE", "IT", "LV", "LI", "LT", "LU", "NL", "PL", "PT", "SK",
            "SI", "ZA", "ES", "SE", "CH", "GB", "UZ" ->
                listOf(0, 36, 40, 44, 48)
            "AM", "AZ", "HR", "CZ", "EG", "FR", "GE", "MC", "TT", "TN", "TR" ->
                listOf(0, 36, 40, 44, 48)
            "AR", "TW" ->
                listOf(0, 149, 153, 157, 161)
            "BZ", "BO", "BN", "ID", "IR", "PE", "PH" ->
                listOf(0, 149, 153, 157, 161, 165)
            "KP", "KR", "UY", "VE" ->
                listOf(0, 149, 153, 157, 161)
            "JP" ->
                listOf(0, 36, 40, 44, 48)
            else ->
                listOf(
                    0, 36, 40, 44, 48, 52, 56, 60, 64, 100, 104, 108, 112,
                    116, 120, 124, 128, 132, 136, 140, 149, 153, 157, 161, 165
                )
        }
    } else {
        when {
            code in setOf(
                "CA", "CO", "DO", "GT", "MX", "NO", "PA", "PR", "TW", "US", "UZ"
            ) -> (0..11).toList()
            code == "DB" -> (0..14).toList()
            else -> (0..13).toList()
        }
    }

    val options = channels.map { channel ->
        if (channel == 0) "Auto" to "0" else channel.toString() to channel.toString()
    }.toMutableList()

    val current = currentChannel.trim()
    if (current.isNotEmpty() && options.none { it.second == current }) {
        options.add(current to current)
    }
    return options
}

/**
 * Region choices exactly matching the stock Padavan General pages for each
 * band. Unknown codes coming from the router are kept as an extra option
 * instead of being mislabeled as USA.
 */
internal fun wirelessRegionOptions(
    is5GHz: Boolean,
    currentCode: String = ""
): List<Pair<String, String>> {
    val base = if (is5GHz) {
        listOf(
            "USA (US)" to "US",
            "Australia (AU)" to "AU",
            "Norway (NO)" to "NO",
            "France (FR)" to "FR",
            "Europe (GB)" to "GB",
            "Taiwan (TW)" to "TW",
            "China (CN)" to "CN",
            "Korea (KR)" to "KR",
            "Japan (JP)" to "JP",
            "All Channels Debug (DB)" to "DB"
        )
    } else {
        listOf(
            "USA (US)" to "US",
            "Taiwan (TW)" to "TW",
            "China (CN)" to "CN",
            "Japan (JP)" to "JP",
            "Australia (AU)" to "AU",
            "Europe (GB)" to "GB",
            "Russia (RU)" to "RU",
            "All Channels Debug (DB)" to "DB"
        )
    }

    val normalized = currentCode.trim().uppercase()
    if (normalized.isNotEmpty() && base.none { it.second.equals(normalized, ignoreCase = true) }) {
        return base + (normalized to normalized)
    }
    return base
}

internal fun wirelessAuthChoices(): List<WirelessAuthChoice> = listOf(
    WirelessAuthChoice("Open System", "open", "0"),
    WirelessAuthChoice("Shared Key", "shared", "0"),
    WirelessAuthChoice("WPA-Personal", "psk", "1"),
    WirelessAuthChoice("WPA2-Personal", "psk", "2"),
    WirelessAuthChoice("WPA-Auto-Personal", "psk", "0"),
    WirelessAuthChoice("WPA-Enterprise (Radius)", "wpa", "3"),
    WirelessAuthChoice("WPA2-Enterprise (Radius)", "wpa2", "2"),
    WirelessAuthChoice("WPA-Auto-Enterprise (Radius)", "wpa", "4"),
    WirelessAuthChoice("Radius with 802.1x", "radius", "0")
)

internal fun wirelessAuthSelectedLabel(authMode: String, wpaMode: String): String = when (authMode) {
    "psk" -> when (wpaMode) {
        "1" -> "WPA-Personal"
        "2" -> "WPA2-Personal"
        else -> "WPA-Auto-Personal"
    }
    "shared" -> "Shared Key"
    "wpa" -> if (wpaMode == "4") {
        "WPA-Auto-Enterprise (Radius)"
    } else {
        "WPA-Enterprise (Radius)"
    }
    "wpa2" -> "WPA2-Enterprise (Radius)"
    "radius" -> "Radius with 802.1x"
    else -> "Open System"
}

internal fun wirelessCryptoOptions(): List<Pair<String, String>> = listOf(
    "AES" to "aes",
    "TKIP" to "tkip",
    "TKIP+AES" to "tkip+aes"
)

internal fun wirelessCryptoSelectedLabel(crypto: String): String = when (crypto.trim().lowercase()) {
    "aes" -> "AES"
    "tkip" -> "TKIP"
    "tkip+aes" -> "TKIP+AES"
    else -> crypto.ifBlank { "AES" }
}

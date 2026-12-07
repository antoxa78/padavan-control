package com.example.padavancontrol.network

/**
 * Padavan's firewall generator (`mac_conv()` in the firmware) only accepts
 * MAC addresses written as 12 hex characters without separators. A value such
 * as "AA:BB:CC:DD:EE:FF" (17 characters) is stored in NVRAM but silently
 * skipped when the iptables rules are built, so it never blocks anything.
 *
 * Keep display/normalised MACs in colon form in the app, but convert them to
 * this firmware format whenever they are posted in a MAC-filter form.
 */
internal fun toPadavanMac(macAddress: String): String {
    val hex = macAddress.trim().filter { it in '0'..'9' || it.lowercaseChar() in 'a'..'f' }
    return if (hex.length == 12) hex.uppercase() else macAddress.trim().uppercase()
}

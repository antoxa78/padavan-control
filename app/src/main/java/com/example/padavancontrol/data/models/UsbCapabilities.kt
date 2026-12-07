package com.example.padavancontrol.data.models

/**
 * USB/storage capabilities reported by Padavan's `state.js`.
 *
 * Older Padavan builds do not expose these helpers at all; callers must treat
 * a null result as "unknown" and keep USB features visible.
 */
data class UsbCapabilities(
    val hasUsb: Boolean,
    val hasStorage: Boolean,
    val usbPortCount: Int,
    val hasUsb3: Boolean
)

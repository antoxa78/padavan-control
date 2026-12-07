package com.example.padavancontrol.data

/**
 * The Padavan USB pages that the app can save. The printer and modem pages
 * also contain "others" in their filenames, so they must be matched before
 * the generic AiDisk "others" page.
 */
internal enum class UsbConfigSection {
    SAMBA_OR_COMMON,
    FTP,
    PRINTER,
    MODEM,
    UNKNOWN
}

internal fun usbConfigSection(page: String): UsbConfigSection = when {
    page.contains("Printer", ignoreCase = true) -> UsbConfigSection.PRINTER
    page.contains("Modem", ignoreCase = true) -> UsbConfigSection.MODEM
    page.contains("samba", ignoreCase = true) ||
        page.contains("others", ignoreCase = true) -> UsbConfigSection.SAMBA_OR_COMMON
    page.contains("ftp", ignoreCase = true) -> UsbConfigSection.FTP
    else -> UsbConfigSection.UNKNOWN
}

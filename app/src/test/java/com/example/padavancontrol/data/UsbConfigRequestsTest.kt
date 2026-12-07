package com.example.padavancontrol.data

import org.junit.Assert.assertEquals
import org.junit.Test

class UsbConfigRequestsTest {

    @Test
    fun printerAndModemPagesWinOverGenericOthersPage() {
        assertEquals(
            UsbConfigSection.PRINTER,
            usbConfigSection("Advanced_Printer_others.asp")
        )
        assertEquals(
            UsbConfigSection.MODEM,
            usbConfigSection("Advanced_Modem_others.asp")
        )
    }

    @Test
    fun sambaAndCommonPagesUseTheSharedAiDiskForm() {
        assertEquals(
            UsbConfigSection.SAMBA_OR_COMMON,
            usbConfigSection("Advanced_AiDisk_samba.asp")
        )
        assertEquals(
            UsbConfigSection.SAMBA_OR_COMMON,
            usbConfigSection("Advanced_AiDisk_others.asp")
        )
    }

    @Test
    fun ftpPageUsesTheFtpForm() {
        assertEquals(
            UsbConfigSection.FTP,
            usbConfigSection("Advanced_AiDisk_ftp.asp")
        )
    }

    @Test
    fun unknownPageIsNotSilentlyTreatedAsCommon() {
        assertEquals(UsbConfigSection.UNKNOWN, usbConfigSection("status.asp"))
    }
}

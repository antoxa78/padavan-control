package com.example.padavancontrol

import com.example.padavancontrol.network.PadavanResponseParser
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UsbCapabilitiesParserTest {

    @Test
    fun unsupportedRouterIsDetected() {
        val stateJs = """
            function support_usb() { return 0;}
            function support_usb3() { return 0;}
            function support_num_usb() { return 0;}
            function support_storage() { return 0;}
        """.trimIndent()

        val capabilities = PadavanResponseParser.parseUsbCapabilities(stateJs)

        assertNotNull(capabilities)
        assertFalse(capabilities!!.hasUsb)
        assertFalse(capabilities.hasStorage)
        assertFalse(capabilities.hasUsb3)
    }

    @Test
    fun usbStorageRouterIsDetected() {
        val stateJs = """
            function support_usb() { return 1;}
            function support_usb3() { return 1;}
            function support_num_usb() { return 2;}
            function support_storage() { return 1;}
        """.trimIndent()

        val capabilities = PadavanResponseParser.parseUsbCapabilities(stateJs)

        assertNotNull(capabilities)
        assertTrue(capabilities!!.hasUsb)
        assertTrue(capabilities.hasStorage)
        assertTrue(capabilities.hasUsb3)
        assertTrue(capabilities.usbPortCount == 2)
    }

    @Test
    fun olderFirmwareWithoutHelpersIsUnknown() {
        val stateJs = "var board_boot_time = function(){ return 30; };"

        assertNull(PadavanResponseParser.parseUsbCapabilities(stateJs))
        assertNull(PadavanResponseParser.parseUsbCapabilities(""))
    }
}

package com.example.padavancontrol.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WirelessGeneralOptionsTest {

    @Test
    fun regionOptionsMatchStockPagesPerBand() {
        assertEquals(
            listOf("US", "AU", "NO", "FR", "GB", "TW", "CN", "KR", "JP", "DB"),
            wirelessRegionOptions(is5GHz = true).map { it.second }
        )
        assertEquals(
            listOf("US", "TW", "CN", "JP", "AU", "GB", "RU", "DB"),
            wirelessRegionOptions(is5GHz = false).map { it.second }
        )
    }

    @Test
    fun unknownRegionCodeIsPreservedInsteadOfFallingBackToUsa() {
        val options = wirelessRegionOptions(is5GHz = true, currentCode = " de ")
        assertEquals("DE", options.last().second)
        assertEquals("DE", options.last().first)
    }

    @Test
    fun bandwidthOptionsInclude160MHzOnlyOn5G() {
        assertTrue(wirelessBandwidthOptions(true).any { it.second == "3" })
        assertFalse(wirelessBandwidthOptions(false).any { it.second == "3" })
    }

    @Test
    fun modeOptionsMatchBandSpecificFirmwareValues() {
        assertEquals(
            listOf("5", "4", "3", "2", "1", "0"),
            wirelessModeOptions(is5GHz = true).map { it.second }
        )
        assertEquals(
            listOf("6", "2", "1", "5", "3", "4", "0"),
            wirelessModeOptions(is5GHz = false).map { it.second }
        )
    }

    @Test
    fun channelOptionsFollowRegulatoryRegion() {
        assertTrue(wirelessChannelOptions(true, "US").any { it.second == "149" })
        assertFalse(wirelessChannelOptions(true, "GB").any { it.second == "149" })
        assertTrue(wirelessChannelOptions(true, "TW").any { it.second == "149" })
        assertFalse(wirelessChannelOptions(true, "TW").any { it.second == "36" })
        assertTrue(wirelessChannelOptions(true, "XX").any { it.second == "52" })
        assertFalse(wirelessChannelOptions(false, "US").any { it.second == "12" })
        assertTrue(wirelessChannelOptions(false, "GB").any { it.second == "13" })
        assertTrue(wirelessChannelOptions(false, "DB").any { it.second == "14" })
    }

    @Test
    fun configuredChannelOutsideRegionListIsStillShown() {
        val options = wirelessChannelOptions(true, "GB", currentChannel = "149")
        assertEquals("149", options.last().second)
        assertEquals("149", options.last().first)
    }

    @Test
    fun authAndCryptoLabelsCoverEnterpriseAndTkip() {
        assertEquals("WPA-Enterprise (Radius)", wirelessAuthSelectedLabel("wpa", "3"))
        assertEquals("WPA-Auto-Enterprise (Radius)", wirelessAuthSelectedLabel("wpa", "4"))
        assertEquals("WPA2-Enterprise (Radius)", wirelessAuthSelectedLabel("wpa2", "2"))
        assertEquals("Radius with 802.1x", wirelessAuthSelectedLabel("radius", "0"))
        assertEquals("TKIP", wirelessCryptoSelectedLabel("tkip"))
    }
}

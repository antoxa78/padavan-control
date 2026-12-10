package com.example.padavancontrol

import com.example.padavancontrol.network.PadavanResponseParser
import org.junit.Test
import org.junit.Assert.*

class PadavanResponseParserTest {
    @Test
    fun testParseTrafficStats() {
        val html = """
            netdevs={
            'eth2':{rx:0x00000000,tx:0x00000000,rx_bytes:0x0000000000000000,tx_bytes:0x0000000000000000},
            'eth3':{rx:0x00000000,tx:0x00000000,rx_bytes:0x0000000000000000,tx_bytes:0x0000000000000000},
            'br0':{rx:0x000005C8,tx:0x0000021A,rx_bytes:0x00000000000005C8,tx_bytes:0x000000000000021A}
            };
        """.trimIndent()

        val stats = PadavanResponseParser.parseTrafficStats(html)
        println(stats)
        assertTrue(stats.isNotEmpty())
    }

    @Test
    fun testParseSystemStatus() {
        val html = """
            var si_new = {
                "cpu": {
                    "total": 10000,
                    "busy": 1000,
                    "user": 500,
                    "sys": 300,
                    "nice": 100,
                    "idle": 9000,
                    "irq": 50,
                    "sirq": 50
                },
                "ram": {
                    "total": 512000,
                    "free": 256000,
                    "cached": 128000,
                    "buffers": 64000
                },
                "swap": {
                    "total": 256000,
                    "used": 0
                },
                "lavg": "0.05 0.12 0.08",
                "uptime": {
                    "days": 1,
                    "hours": 2,
                    "minutes": 3,
                    "seconds": 4
                },
                "cpu_temp": "52°C",
                "wifi_temp": "43°C"
            };
        """.trimIndent()

        val status = PadavanResponseParser.parseSystemStatus(html)
        assertNotNull(status)
        assertEquals(10000L, status!!.cpuTotal)
        assertEquals(1000L, status.cpuBusy)
        assertEquals(500L, status.cpuUserTicks)
        assertEquals(300L, status.cpuSysTicks)
        assertEquals(100L, status.cpuNiceTicks)
        assertEquals(9000L, status.cpuIdleTicks)
        assertEquals(50L, status.cpuIrqTicks)
        assertEquals(50L, status.cpuSirqTicks)
        assertEquals(512000L * 1024, status.ramTotal)
        assertEquals(256000L * 1024, status.ramFree)
        assertEquals(128000L * 1024, status.ramCached)
        assertEquals(64000L * 1024, status.ramBuffers)
        assertEquals(256000L * 1024, status.swapTotal)
        assertEquals(0L, status.swapUsed)
        assertEquals("0.05 0.12 0.08", status.loadAvg)
        val expectedUptime = 1L * 86400 + 2L * 3600 + 3L * 60 + 4L
        assertEquals(expectedUptime, status.uptime)
        assertEquals(52f, status.cpuTemp!!, 0.001f)
        assertEquals(43f, status.wifiTemp!!, 0.001f)
    }

    @Test
    fun testParseLanClientsClassification() {
        val html = """
            var ipmonitor = [
                ['192.168.2.10', 'AA:BB:CC:DD:EE:FF', 'iPhone-5G', '1', '0', '0'],
                ['192.168.2.11', '11:22:33:44:55:66', 'Android-2G', '1', '0', '0'],
                ['192.168.2.12', '55:66:77:88:99:AA', 'Desktop-Wired', '1', '0', '0'],
                ['192.168.2.13', 'FF:EE:DD:CC:BB:AA', 'Offline-Device', '1', '0', '1']
            ];
            var wireless = {};
            var list_of_BlockedClient = [];
        """.trimIndent()

        val w2gHtml = """
            11:22:33:44:55:66  associated  signal -55dBm
        """.trimIndent()

        val w5gHtml = """
            AA:BB:CC:DD:EE:FF  associated  signal -40dBm
        """.trimIndent()

        val clients = PadavanResponseParser.parseLanClients(html, w2gHtml, w5gHtml)
        assertEquals(4, clients.size)

        val client5G = clients.find { it.macAddress == "AA:BB:CC:DD:EE:FF" }
        assertNotNull(client5G)
        assertEquals("5G", client5G!!.connectionType)

        val client2G = clients.find { it.macAddress == "11:22:33:44:55:66" }
        assertNotNull(client2G)
        assertEquals("2.4G", client2G!!.connectionType)

        val clientWired = clients.find { it.macAddress == "55:66:77:88:99:AA" }
        assertNotNull(clientWired)
        assertEquals("Wired", clientWired!!.connectionType)

        val clientOffline = clients.find { it.macAddress == "FF:EE:DD:CC:BB:AA" }
        assertNotNull(clientOffline)
        assertFalse(clientOffline!!.isOnline)
    }

    @Test
    fun testParseLanClients_normalizesWirelessMacFormats() {
        val html = """
            var ipmonitor = [
                ['192.168.2.20', 'aa-bb-cc-dd-ee-01', 'Laptop', '0', '1', '0'],
                ['192.168.2.21', 'AABBCCDDEE02', 'Phone', '0', '1', '0'],
                ['192.168.2.22', 'AA:BB:CC:DD:EE:03', 'CablePC', '0', '1', '0']
            ];
            var wireless = {'AA:BB:CC:DD:EE:01':-48, 'AA:BB:CC:DD:EE:02':-61};
            var list_of_BlockedClient = [['AA:BB:CC:DD:EE:03']];
        """.trimIndent()

        val clients = PadavanResponseParser.parseLanClients(html)

        val laptop = clients.find { it.hostname == "Laptop" }!!
        assertEquals("AA:BB:CC:DD:EE:01", laptop.macAddress)
        assertEquals("Wireless", laptop.connectionType)
        assertEquals("-48", laptop.rssi)

        val phone = clients.find { it.hostname == "Phone" }!!
        assertEquals("AA:BB:CC:DD:EE:02", phone.macAddress)
        assertEquals("Wireless", phone.connectionType)
        assertEquals("-61", phone.rssi)

        val wiredPc = clients.find { it.hostname == "CablePC" }!!
        assertEquals("Wired", wiredPc.connectionType)
        assertEquals(0, wiredPc.blockIndex)
    }

    @Test
    fun testParseLanClients_usesStaticLeaseNameWhenLiveNameIsUnknown() {
        val html = """
            var ipmonitor = [
                ['192.168.2.50', 'AA:BB:CC:DD:EE:50', '*', '0', '0', '0'],
                ['192.168.2.51', 'AA:BB:CC:DD:EE:51', '', '0', '0', '0']
            ];
            var wireless = {};
            var m_dhcp = [
                ['AABBCCDDEE50', '192.168.2.50', 'Living Room TV'],
                ['AA:BB:CC:DD:EE:51', '192.168.2.51', 'Office PC']
            ];
        """.trimIndent()

        val clients = PadavanResponseParser.parseLanClients(html)

        assertEquals(
            "Living Room TV",
            clients.find { it.macAddress == "AA:BB:CC:DD:EE:50" }?.hostname
        )
        assertEquals(
            "Office PC",
            clients.find { it.macAddress == "AA:BB:CC:DD:EE:51" }?.hostname
        )
    }

    @Test
    fun testParseLanClients_keepsBlockedListIndexIncludingOfflineDevices() {
        val html = """
            var ipmonitor = [
                ['192.168.2.40', 'AA:BB:CC:DD:EE:40', 'Online', '0', '1', '0']
            ];
            var wireless = {};
            var list_of_BlockedClient = [
                ['AA:BB:CC:DD:EE:41', '00002359', '1111111'],
                ['AA:BB:CC:DD:EE:42', '00002359', '1111111'],
                ['AA:BB:CC:DD:EE:43', '00002359', '1111111']
            ];
        """.trimIndent()

        val clients = PadavanResponseParser.parseLanClients(html)

        // The index must match the position in list_of_BlockedClient, because
        // the unblock form posts that number in MFList_s.
        val blocked = clients.find { it.macAddress == "AA:BB:CC:DD:EE:43" }
        assertNotNull(blocked)
        assertEquals(2, blocked!!.blockIndex)
        assertFalse(blocked.isOnline)

        // Entries that are blocked but no longer online still need a row so
        // the user can unblock them.
        assertEquals(3, clients.count { it.blockIndex >= 0 })
    }

    @Test
    fun testParseHardwareModel_variousFormats() {
        val htmlDoubleQuotes = """
            var product_id = "NEWIFI3";
            var some_other_val = "123";
        """.trimIndent()
        assertEquals("NEWIFI3", PadavanResponseParser.parseHardwareModel(htmlDoubleQuotes))

        val htmlSingleQuotes = """
            var product_id = 'MI-R3G';
        """.trimIndent()
        assertEquals("MI-R3G", PadavanResponseParser.parseHardwareModel(htmlSingleQuotes))

        val htmlVaryingSpaces = """
            var   product_id   =   "RT-N56U"  ;
        """.trimIndent()
        assertEquals("RT-N56U", PadavanResponseParser.parseHardwareModel(htmlVaryingSpaces))

        val htmlNoVarKeyword = """
            product_id = "K2P"
        """.trimIndent()
        assertEquals("K2P", PadavanResponseParser.parseHardwareModel(htmlNoVarKeyword))

        val htmlModelNameFallback = """
            var model_name = "Xiaomi-R3G";
        """.trimIndent()
        assertEquals("Xiaomi-R3G", PadavanResponseParser.parseHardwareModel(htmlModelNameFallback))

        val htmlProductidFallback = """
            var productid = "RT-N56U_B1";
        """.trimIndent()
        assertEquals("RT-N56U_B1", PadavanResponseParser.parseHardwareModel(htmlProductidFallback))

        val htmlNone = """
            var something_else = "NEWIFI3";
        """.trimIndent()
        assertNull(PadavanResponseParser.parseHardwareModel(htmlNone))
    }

    @Test
    fun testParseRouterName_fromPageTitle() {
        val newifi = """
            <!DOCTYPE html>
            <html>
            <head><title>NEWIFI3 Wireless Router</title></head>
            <body></body>
            </html>
        """.trimIndent()
        assertEquals("NEWIFI3", PadavanResponseParser.parseRouterName(newifi))

        val rmAc2100 = """
            <html><head><title>RM-AC2100 Wireless Router - System</title></head></html>
        """.trimIndent()
        assertEquals("RM-AC2100", PadavanResponseParser.parseRouterName(rmAc2100))

        val withEntity = """
            <html><head><title>Home &amp; Office Wireless Router</title></head></html>
        """.trimIndent()
        assertEquals("Home & Office", PadavanResponseParser.parseRouterName(withEntity))
    }

    @Test
    fun testParseRouterName_prefersConfiguredComputerName() {
        val html = """
            <title>NEWIFI3 Wireless Router - System</title>
            <input type="hidden" name="computer_name2" value="Living Room Router">
        """.trimIndent()
        assertEquals("Living Room Router", PadavanResponseParser.parseRouterName(html))

        val reversedAttributes = """
            <input type="hidden" value="Attic AP" name="computer_name2">
        """.trimIndent()
        assertEquals("Attic AP", PadavanResponseParser.parseRouterName(reversedAttributes))
    }

    @Test
    fun testParseRouterName_ignoresPlaceholdersAndDefaults() {
        val placeholder = """<html><head><title><#Web_Title#></title></head></html>"""
        assertNull(PadavanResponseParser.parseRouterName(placeholder))

        val defaultName = """<html><head><title>Router</title></head></html>"""
        assertNull(PadavanResponseParser.parseRouterName(defaultName))

        assertNull(PadavanResponseParser.parseRouterName("<html><head></head></html>"))
    }
}

package com.example.padavancontrol.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdblockParserTest {

    private val html = """
        <html>
        <head>
        <script>
        var presetMask = parseInt('52');
        var currentPhase = 'idle';
        var configDirty = '1' === '1';
        var pauseUntil = parseInt('123456', 10);
        </script>
        </head>
        <body>
        <form name="form" action="/start_apply.htm">
            <input type="hidden" name="adblock_presets" value="">
            <input type="hidden" name="adblock_extra_sources" id="extraSourcesValue" value="">
            <textarea id="presetConfigData" style="display:none;">0|AnudeepND|https://example.com/a.txt|0
2|StevenBlack|https://example.com/b.txt|1</textarea>
            <textarea id="sourceStatusData" style="display:none;">https://example.com/a.txt|12345|ok|2026-11-30 04:10|2026-11-29 12:00</textarea>
            <textarea id="extraSourcesData" style="display:none;">https://example.com/extra1.txt
https://example.com/extra2.txt</textarea>

            <select name="adblock_enable">
                <option value="1" selected>Enabled</option>
                <option value="0">Disabled</option>
            </select>
            <select name="adblock_interval">
                <option value="weekly">Weekly</option>
                <option value="daily" selected>Daily</option>
            </select>
            <input type="text" name="adblock_update_hour" value="5">
            <input type="text" name="adblock_update_min" value="30">
            <textarea name="adblock_custom">ads.example.com</textarea>
            <textarea name="adblock_allow">ok.example.com</textarea>
            <textarea name="adblock_wildcard">doubleclick.net</textarea>
            <select name="adblock_doh_block">
                <option value="1">Enabled</option>
                <option value="0" selected>Disabled</option>
            </select>
            <select name="adblock_dns_redirect">
                <option value="1">Enabled</option>
                <option value="0" selected>Disabled</option>
            </select>
            <select name="adblock_rebind">
                <option value="0">Disabled</option>
                <option value="1" selected>Enabled</option>
            </select>

            <span id="lastUpdate">2026-11-30 04:15</span>
            <span id="lastAttempt">2026-11-30 04:15</span>
            <span id="blockedStats">Blocked today: 12 &middot; this month: 345</span>
            <span id="statusText">ready</span>
            <span id="phaseText"></span>
            <span id="scheduleShort">Daily at 05:30</span>
        </form>
        </body>
        </html>
    """.trimIndent()

    @Test
    fun parseAdblockPage_readsAllPadavan4Settings() {
        val page = PadavanResponseParser.parseAdblockPage(html)

        assertEquals(52, page.config.presetMask)
        assertEquals("daily", page.config.interval)
        assertEquals(5, page.config.updateHour)
        assertEquals(30, page.config.updateMinute)
        assertFalse(page.config.blockDoh)
        assertFalse(page.config.dnsRedirect)
        assertTrue(page.config.rejectRebind)
        assertEquals("ads.example.com", page.config.customDomains)
        assertEquals("ok.example.com", page.config.allowedDomains)
        assertEquals("doubleclick.net", page.config.wildcardDomains)
        assertEquals(
            listOf("https://example.com/extra1.txt", "https://example.com/extra2.txt"),
            page.config.extraSources
        )
    }

    @Test
    fun parseAdblockPage_readsPresetSourcesAndStatus() {
        val page = PadavanResponseParser.parseAdblockPage(html)

        assertEquals(2, page.sources.size)
        val first = page.sources.first { it.index == 0 }
        val recommended = page.sources.first { it.index == 2 }

        assertFalse(first.enabled)
        assertEquals("AnudeepND", first.label)
        assertEquals("12345", first.lineCount)
        assertEquals("ok", first.state)
        assertEquals("2026-11-30 04:10", first.updatedAt)
        assertEquals("2026-11-29 12:00", first.sourceUpdatedAt)

        assertTrue(recommended.enabled)
        assertTrue(recommended.recommended)
        assertEquals("StevenBlack", recommended.label)
    }

    @Test
    fun parseAdblockPage_readsPauseAndDirtyState() {
        val page = PadavanResponseParser.parseAdblockPage(html)

        assertEquals(123456L, page.status.pausedUntil)
        assertEquals("idle", page.status.currentPhase)
        assertTrue(page.status.configDirty)
        assertEquals("2026-11-30 04:15", page.status.lastUpdate)
        assertTrue(page.status.blockedStats.contains("Blocked today"))
    }
}

package com.example.padavancontrol.ui

import com.example.padavancontrol.data.t
import com.example.padavancontrol.data.models.AdminConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class LanguageIntegrationTest {

    @Test
    fun testEnglishOnlyStrings() {
        // The app is English-only, so every key is returned unchanged.
        assertEquals("Admin - System Settings", t("Admin - System Settings"))
        assertEquals("Device Name", t("Device Name"))
        assertEquals("Unknown Key Test", t("Unknown Key Test"))
    }

    @Test
    fun testLanguageConfigState() {
        val config = AdminConfig(selectLang = "CN")
        assertEquals("CN", config.selectLang)
    }
}

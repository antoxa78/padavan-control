package com.example.padavancontrol.network

import org.junit.Assert.assertEquals
import org.junit.Test

class RetrofitClientTest {

    @Test
    fun testFormatIp_standardHttp() {
        assertEquals("http://192.168.2.1/", RetrofitClient.formatIp("192.168.2.1"))
        assertEquals("http://192.168.2.1/", RetrofitClient.formatIp("http://192.168.2.1"))
        assertEquals("http://192.168.2.1/", RetrofitClient.formatIp("http://192.168.2.1/"))
    }

    @Test
    fun testFormatIp_standardHttps() {
        assertEquals("https://192.168.2.1/", RetrofitClient.formatIp("https://192.168.2.1"))
        assertEquals("https://192.168.2.1/", RetrofitClient.formatIp("https://192.168.2.1/"))
    }

    @Test
    fun testFormatIp_normalizesUppercaseScheme() {
        assertEquals("https://192.168.2.1/", RetrofitClient.formatIp("HTTPS://192.168.2.1"))
        assertEquals("http://router.local/", RetrofitClient.formatIp("HTTP://router.local/"))
    }

    @Test
    fun testFormatIp_bracketsBareIpv6() {
        assertEquals("http://[fe80::1]/", RetrofitClient.formatIp("fe80::1"))
        assertEquals("https://[fe80::1]/", RetrofitClient.formatIp("https://[fe80::1]"))
        assertEquals("http://[::ffff:192.168.1.1]/", RetrofitClient.formatIp("::ffff:192.168.1.1"))
    }

    @Test
    fun testFormatIp_httpsPorts_defaultsToHttps() {
        assertEquals("https://192.168.2.1:443/", RetrofitClient.formatIp("192.168.2.1:443"))
        assertEquals("https://192.168.2.1:8443/", RetrofitClient.formatIp("192.168.2.1:8443"))
        assertEquals("https://192.168.2.1:443/", RetrofitClient.formatIp("192.168.2.1:443/"))
        assertEquals("https://192.168.2.1:8443/", RetrofitClient.formatIp("192.168.2.1:8443/"))
    }

    @Test
    fun testFormatIp_explicitHttpOnHttpsPort() {
        assertEquals("http://192.168.2.1:443/", RetrofitClient.formatIp("http://192.168.2.1:443"))
        assertEquals("http://192.168.2.1:8443/", RetrofitClient.formatIp("http://192.168.2.1:8443"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun testInitializeRejectsBlankAddress() {
        RetrofitClient.initialize("", { "" }, { "" }, null)
    }

    @Test(expected = IllegalArgumentException::class)
    fun testInitializeRejectsInvalidIpv4() {
        RetrofitClient.initialize("999.999.999.999", { "" }, { "" }, null)
    }
}

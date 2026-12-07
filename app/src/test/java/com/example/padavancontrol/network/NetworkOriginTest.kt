package com.example.padavancontrol.network

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkOriginTest {

    @Test
    fun sameSchemeHostAndPort_isSameOrigin() {
        assertTrue(
            "https://router.local:8443/index.asp".toHttpUrl()
                .isSameOriginAs("https://ROUTER.local:8443/".toHttpUrl())
        )
    }

    @Test
    fun defaultPortsAreNormalised() {
        assertTrue(
            "https://router.local/index.asp".toHttpUrl()
                .isSameOriginAs("https://router.local:443/".toHttpUrl())
        )
        assertTrue(
            "http://router.local/index.asp".toHttpUrl()
                .isSameOriginAs("http://router.local:80/".toHttpUrl())
        )
    }

    @Test
    fun differentScheme_isNotSameOrigin() {
        assertFalse(
            "http://router.local/index.asp".toHttpUrl()
                .isSameOriginAs("https://router.local/".toHttpUrl())
        )
    }

    @Test
    fun differentPort_isNotSameOrigin() {
        assertFalse(
            "https://router.local:8443/".toHttpUrl()
                .isSameOriginAs("https://router.local/".toHttpUrl())
        )
    }

    @Test
    fun differentHost_isNotSameOrigin() {
        assertFalse(
            "https://router.local/".toHttpUrl()
                .isSameOriginAs("https://evil.example/".toHttpUrl())
        )
    }

    @Test
    fun nullExpectedOrigin_isNotSameOrigin() {
        assertFalse("https://router.local/".toHttpUrl().isSameOriginAs(null))
    }
}

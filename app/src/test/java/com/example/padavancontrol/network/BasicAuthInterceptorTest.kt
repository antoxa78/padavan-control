package com.example.padavancontrol.network

import okhttp3.Credentials
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Test

class BasicAuthInterceptorTest {

    private val routerOrigin = "http://192.168.1.1/".toHttpUrl()

    @Test
    fun routerRequestGetsBasicAuthAndSameOriginReferer() {
        val request = Request.Builder()
            .url("http://192.168.1.1/start_apply.htm")
            .build()

        val result = request.withRouterHeaders(
            Credentials.basic("admin", "secret", Charsets.UTF_8),
            routerOrigin
        )

        assertEquals(
            Credentials.basic("admin", "secret", Charsets.UTF_8),
            result.header("Authorization")
        )
        assertEquals("http://192.168.1.1/", result.header("Referer"))
        assertEquals("http://192.168.1.1/", result.header("Origin"))
    }

    @Test
    fun refererUsesTheConfiguredOriginNotTheRequestPath() {
        val request = Request.Builder()
            .url("http://192.168.1.1/device-map/clients.asp")
            .header("Referer", "http://evil.example/")
            .build()

        val result = request.withRouterHeaders("Basic x", routerOrigin)

        assertEquals("http://192.168.1.1/", result.header("Referer"))
    }
}

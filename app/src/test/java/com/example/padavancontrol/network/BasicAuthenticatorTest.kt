package com.example.padavancontrol.network

import okhttp3.Credentials
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BasicAuthenticatorTest {

    private val routerOrigin = "https://192.168.2.1/".toHttpUrl()

    private fun responseFor(request: Request): Response =
        Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(401)
            .message("Unauthorized")
            .body("".toResponseBody(null))
            .build()

    @Test
    fun sameOriginChallenge_addsCredentials() {
        val request = Request.Builder().url(routerOrigin).build()
        val authenticator = BasicAuthenticator(
            usernameProvider = { "admin" },
            passwordProvider = { "secret" },
            expectedOriginProvider = { routerOrigin }
        )

        val retry = authenticator.authenticate(null, responseFor(request))

        assertNotNull(retry)
        assertEquals(
            Credentials.basic("admin", "secret", Charsets.UTF_8),
            retry!!.header("Authorization")
        )
    }

    @Test
    fun crossOriginChallenge_doesNotAddCredentials() {
        val otherOrigin = "https://evil.example/".toHttpUrl()
        val request = Request.Builder().url(otherOrigin).build()
        val authenticator = BasicAuthenticator(
            usernameProvider = { "admin" },
            passwordProvider = { "secret" },
            expectedOriginProvider = { routerOrigin }
        )

        assertNull(authenticator.authenticate(null, responseFor(request)))
    }

    @Test
    fun differentPortChallenge_doesNotAddCredentials() {
        val otherPort = "https://192.168.2.1:8443/".toHttpUrl()
        val request = Request.Builder().url(otherPort).build()
        val authenticator = BasicAuthenticator(
            usernameProvider = { "admin" },
            passwordProvider = { "secret" },
            expectedOriginProvider = { routerOrigin }
        )

        assertNull(authenticator.authenticate(null, responseFor(request)))
    }

    @Test
    fun alreadyAuthenticatedChallenge_doesNotRetryAgain() {
        val request = Request.Builder()
            .url(routerOrigin)
            .header("Authorization", Credentials.basic("admin", "old"))
            .build()
        val authenticator = BasicAuthenticator(
            usernameProvider = { "admin" },
            passwordProvider = { "new-secret" },
            expectedOriginProvider = { routerOrigin }
        )

        assertNull(authenticator.authenticate(null, responseFor(request)))
    }

    @Test
    fun noExpectedOrigin_doesNotAddCredentials() {
        val request = Request.Builder().url(routerOrigin).build()
        val authenticator = BasicAuthenticator(
            usernameProvider = { "admin" },
            passwordProvider = { "secret" },
            expectedOriginProvider = { null }
        )

        assertNull(authenticator.authenticate(null, responseFor(request)))
    }
}

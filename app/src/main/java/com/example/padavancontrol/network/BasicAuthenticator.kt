package com.example.padavancontrol.network

import okhttp3.Authenticator
import okhttp3.Credentials
import okhttp3.HttpUrl
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

class BasicAuthenticator(
    private val usernameProvider: () -> String,
    private val passwordProvider: () -> String,
    private val expectedOriginProvider: () -> HttpUrl?
) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        val expectedOrigin = expectedOriginProvider() ?: return null

        // Never retry against a different scheme, host or port. This is the
        // last line of defence against a 401 from an unrelated redirect
        // target receiving the router's Basic credentials.
        if (!response.request.url.isSameOriginAs(expectedOrigin)) return null

        // If this origin already rejected these credentials, don't loop.
        if (response.request.header("Authorization") != null) {
            RetrofitClient.notifyUnauthorized()
            return null
        }

        // Only retry the original unauthenticated request once. A follow-up
        // response means a redirect/retry already happened.
        if (response.priorResponse != null) return null

        val username = usernameProvider()
        val password = passwordProvider()

        if (username.isEmpty() && password.isEmpty()) {
            return null
        }

        val credential = Credentials.basic(
            username,
            password,
            java.nio.charset.StandardCharsets.UTF_8
        )
        return response.request.newBuilder()
            .header("Authorization", credential)
            .build()
    }
}

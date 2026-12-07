package com.example.padavancontrol.network

import okhttp3.Credentials
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Response

class BasicAuthInterceptor(
    private val usernameProvider: () -> String,
    private val passwordProvider: () -> String,
    private val targetOriginProvider: () -> HttpUrl?
) : Interceptor {

    @Volatile
    private var cachedUsername: String? = null

    @Volatile
    private var cachedPassword: String? = null

    @Volatile
    private var cachedCredential: String? = null

    private fun credentialHeader(username: String, password: String): String {
        val cached = cachedCredential
        if (cached != null && username == cachedUsername && password == cachedPassword) {
            return cached
        }

        val credential = Credentials.basic(
            username,
            password,
            java.nio.charset.StandardCharsets.UTF_8
        )
        cachedUsername = username
        cachedPassword = password
        cachedCredential = credential
        return credential
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val targetOrigin = targetOriginProvider()

        val username = usernameProvider()
        val password = passwordProvider()

        if (username.isEmpty() && password.isEmpty()) {
            return chain.proceed(originalRequest)
        }

        // Only attach Basic credentials to the configured router origin.
        if (targetOrigin == null || !originalRequest.url.isSameOriginAs(targetOrigin)) {
            return chain.proceed(originalRequest)
        }

        val credential = credentialHeader(username, password)
        val authenticatedRequest = originalRequest.withRouterHeaders(credential, targetOrigin)

        // A terminal 401 is reported by BasicAuthenticator when it can no
        // longer retry. Reporting here as well produces duplicate logout
        // events during a failed login.
        return chain.proceed(authenticatedRequest)
    }
}

/**
 * Recent Padavan builds reject state-changing POSTs without a same-origin
 * Referer/Origin ("Cross-origin request rejected"). Native clients do not
 * send either automatically, unlike browser form submissions.
 */
internal fun okhttp3.Request.withRouterHeaders(credential: String, targetOrigin: HttpUrl): okhttp3.Request =
    newBuilder()
        .header("Authorization", credential)
        .header("Referer", targetOrigin.toString())
        .header("Origin", targetOrigin.toString())
        .build()

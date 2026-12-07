package com.example.padavancontrol.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

class PadavanApiServiceTest {

    @Test
    fun wolUsesPostWithDstmacField() {
        val method = PadavanApiService::class.java.declaredMethods.first {
            it.name == "sendWolPacket"
        }

        val post = method.getAnnotation(POST::class.java)
        assertNotNull(post)
        assertEquals("wol_action.asp", post!!.value)

        // Recent Padavan builds answer 405 to GET on this endpoint.
        assertNotNull(method.getAnnotation(FormUrlEncoded::class.java))
        val parameterAnnotations = method.parameterAnnotations[0]
        assertTrue(
            parameterAnnotations.any { annotation ->
                annotation is Field && annotation.value == "dstmac"
            }
        )
    }
}

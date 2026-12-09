package com.example.padavancontrol.ui

import com.example.padavancontrol.ui.screens.ipToLong
import com.example.padavancontrol.ui.screens.isValidDnsDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationHelpersTest {

    @Test
    fun ipv4OrderingHelper() {
        assertEquals(0xC0A80201L, ipToLong("192.168.2.1"))
        assertEquals(0xC0A802F4L, ipToLong("192.168.2.244"))
        assertTrue(ipToLong("192.168.2.2")!! < ipToLong("192.168.2.244")!!)
        assertNull(ipToLong("999.168.2.1"))
        assertNull(ipToLong("192.168.2"))
    }

    @Test
    fun dnsDomainValidation() {
        assertTrue(isValidDnsDomain("example.com"))
        assertTrue(isValidDnsDomain("sub.example.com"))
        assertTrue(isValidDnsDomain("router"))
        assertFalse(isValidDnsDomain(""))
        assertFalse(isValidDnsDomain("-bad.com"))
        assertFalse(isValidDnsDomain("bad-.com"))
        assertFalse(isValidDnsDomain("bad_domain.com"))
        assertFalse(isValidDnsDomain("bad domain.com"))
        assertFalse(isValidDnsDomain("bad#domain.com"))
    }
}

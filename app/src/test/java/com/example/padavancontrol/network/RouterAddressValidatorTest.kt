package com.example.padavancontrol.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RouterAddressValidatorTest {

    @Test
    fun acceptsIpv4HostnamesAndOptionalPort() {
        assertTrue(RouterAddressValidator.isValid("192.168.2.1"))
        assertTrue(RouterAddressValidator.isValid("192.168.2.1:8080"))
        assertTrue(RouterAddressValidator.isValid("router.asus.com"))
        assertTrue(RouterAddressValidator.isValid("router.asus.com:8443"))
        assertTrue(RouterAddressValidator.isValid("localhost"))
        assertTrue(RouterAddressValidator.isValid("router"))
    }

    @Test
    fun acceptsIpv6AndSchemes() {
        assertTrue(RouterAddressValidator.isValid("http://192.168.2.1/"))
        assertTrue(RouterAddressValidator.isValid("https://router.local"))
        assertTrue(RouterAddressValidator.isValid("[fe80::1]"))
        assertTrue(RouterAddressValidator.isValid("[fe80::1]:8080"))
        assertTrue(RouterAddressValidator.isValid("fe80::1"))
        assertTrue(RouterAddressValidator.isValid("::ffff:192.168.1.1"))
    }

    @Test
    fun rejectsInvalidValues() {
        assertFalse(RouterAddressValidator.isValid(""))
        assertFalse(RouterAddressValidator.isValid("   "))
        assertFalse(RouterAddressValidator.isValid("999.999.999.999"))
        assertFalse(RouterAddressValidator.isValid("192.168.2.1:0"))
        assertFalse(RouterAddressValidator.isValid("192.168.2.1:70000"))
        assertFalse(RouterAddressValidator.isValid("192.168.2.1/path"))
        assertFalse(RouterAddressValidator.isValid("router..local"))
        assertFalse(RouterAddressValidator.isValid("bad host"))
        assertFalse(RouterAddressValidator.isValid("abc:"))
        assertFalse(RouterAddressValidator.isValid("1:2:3"))
        assertFalse(RouterAddressValidator.isValid(":::"))
    }

    @Test
    fun canonicalizePreservesExplicitScheme() {
        assertEquals("https://192.168.2.1", RouterAddressValidator.canonicalize("https://192.168.2.1/"))
        assertEquals("http://router.local", RouterAddressValidator.canonicalize("HTTP://router.local"))
        assertEquals("192.168.2.1:8080", RouterAddressValidator.canonicalize("192.168.2.1:8080"))
        assertEquals("[fe80::1]", RouterAddressValidator.canonicalize("fe80::1"))
        assertNull(RouterAddressValidator.canonicalize("999.999.999.999"))
    }
}

package com.sloth.ping.util

import org.junit.Assert.*
import org.junit.Test

class NetworkUtilsTest {

    @Test
    fun `isValidIPv4 accepts valid IPv4 addresses`() {
        assertTrue(NetworkUtils.isValidIPv4("192.168.1.1"))
        assertTrue(NetworkUtils.isValidIPv4("0.0.0.0"))
        assertTrue(NetworkUtils.isValidIPv4("255.255.255.255"))
        assertTrue(NetworkUtils.isValidIPv4("8.8.8.8"))
        assertTrue(NetworkUtils.isValidIPv4(" 10.0.0.1 "))
    }

    @Test
    fun `isValidIPv4 rejects invalid IPv4 addresses`() {
        assertFalse(NetworkUtils.isValidIPv4("256.1.1.1"))
        assertFalse(NetworkUtils.isValidIPv4("1.1.1"))
        assertFalse(NetworkUtils.isValidIPv4("1.1.1.1.1"))
        assertFalse(NetworkUtils.isValidIPv4("abc.def.ghi.jkl"))
        assertFalse(NetworkUtils.isValidIPv4(""))
        assertFalse(NetworkUtils.isValidIPv4("google.com"))
    }

    @Test
    fun `isValidDomain accepts valid domain names`() {
        assertTrue(NetworkUtils.isValidDomain("google.com"))
        assertTrue(NetworkUtils.isValidDomain("sub.example.org"))
        assertTrue(NetworkUtils.isValidDomain("a.bc.cd.ef"))
        assertTrue(NetworkUtils.isValidDomain(" google.com "))
    }

    @Test
    fun `isValidDomain rejects invalid domain names`() {
        assertFalse(NetworkUtils.isValidDomain("invalid"))
        assertFalse(NetworkUtils.isValidDomain(""))
        assertFalse(NetworkUtils.isValidDomain("-invalid.com"))
        assertFalse(NetworkUtils.isValidDomain("192.168.1.1"))
    }

    @Test
    fun `isValidTarget accepts both IPv4 and domain`() {
        assertTrue(NetworkUtils.isValidTarget("8.8.8.8"))
        assertTrue(NetworkUtils.isValidTarget("google.com"))
    }

    @Test
    fun `isValidTarget rejects invalid input`() {
        assertFalse(NetworkUtils.isValidTarget(""))
        assertFalse(NetworkUtils.isValidTarget("invalid"))
        assertFalse(NetworkUtils.isValidTarget("::1"))
    }
}

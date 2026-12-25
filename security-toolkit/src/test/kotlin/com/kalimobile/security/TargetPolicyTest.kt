package com.kalimobile.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TargetPolicyTest {
    @Test
    fun acceptsLocalAddresses() {
        listOf("127.0.0.1", "10.0.0.5", "172.16.0.1", "172.31.255.255", "192.168.1.1", "169.254.3.4")
            .forEach { assertTrue(it, TargetPolicy.isLocalTarget(it)) }
    }

    @Test
    fun rejectsPublicAndMalformedInput() {
        listOf(
            "8.8.8.8", "172.15.0.1", "172.32.0.1", "192.169.0.1", "example.com", "",
            "10.0.0", "10.0.0.256", "010.0.0.1", "10.0.0.+1", "10.0.0.1 ", "::1",
        ).forEach { assertFalse(it, TargetPolicy.isLocalTarget(it)) }
    }
}

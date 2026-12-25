package com.kalimobile.core

import org.junit.Assert.assertEquals
import org.junit.Test

class CapabilityTest {
    @Test
    fun lowLevelRadioAndPacketFeaturesAreNeverAdvertisedWithoutRoot() {
        listOf(Capability.MONITOR_MODE, Capability.PACKET_INJECTION, Capability.RAW_SOCKETS)
            .forEach { assertEquals(Support.NEEDS_ROOT, it.support) }
    }
}

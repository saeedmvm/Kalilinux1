package com.kalimobile.linux

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KaliArchTest {
    @Test
    fun picksTheFirstSupportedAbi() {
        assertEquals(KaliArch.ARM64, KaliArch.fromAbis(listOf("arm64-v8a", "armeabi-v7a")))
        assertEquals(KaliArch.ARMHF, KaliArch.fromAbis(listOf("armeabi-v7a", "armeabi")))
    }

    @Test
    fun unknownAbiGivesNull() {
        assertNull(KaliArch.fromAbis(listOf("mips")))
        assertNull(KaliArch.fromAbis(emptyList()))
    }
}

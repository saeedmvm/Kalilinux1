package com.kalimobile.core

import org.junit.Assert.assertEquals
import org.junit.Test

class AudioLevelTest {
    @Test
    fun measuresSilenceAndFullScale() {
        assertEquals(-90.0, AudioLevel.dbfs(ShortArray(8), 8), 0.001)
        assertEquals(-90.0, AudioLevel.dbfs(ShortArray(8), 0), 0.001)
        assertEquals(0.0, AudioLevel.dbfs(ShortArray(8) { Short.MIN_VALUE }, 8), 0.001)
        assertEquals(-6.02, AudioLevel.dbfs(ShortArray(8) { 16384 }, 8), 0.01)
    }
}

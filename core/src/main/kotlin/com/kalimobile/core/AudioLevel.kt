package com.kalimobile.core

import kotlin.math.log10
import kotlin.math.sqrt

/** Loudness of 16-bit samples in dB relative to full scale: 0 is the maximum, silence is -90. */
object AudioLevel {
    const val SILENCE = -90.0

    fun dbfs(samples: ShortArray, count: Int): Double {
        if (count <= 0) return SILENCE
        var sum = 0.0
        for (i in 0 until count) {
            val value = samples[i] / 32768.0
            sum += value * value
        }
        return (20 * log10(sqrt(sum / count))).coerceAtLeast(SILENCE)
    }
}

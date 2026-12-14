package com.livesub.feature.audio

import kotlin.math.sqrt

/**
 * Lightweight, low-battery RMS energy + zero-crossing rate VAD operating on 16kHz PCM16 audio.
 * Filters silence and steady non-speech noise before invoking STT.
 */
class VoiceActivityDetector(
    private val energyThresholdRms: Double = 420.0,
    private val minZcr: Double = 0.015,
    private val maxZcr: Double = 0.45
) {
    fun hasSpeech(pcm16: ShortArray, length: Int = pcm16.size): Boolean {
        if (length <= 1) return false

        var sumSquares = 0.0
        var zeroCrossings = 0
        var prev = pcm16[0].toInt()

        for (i in 0 until length) {
            val sample = pcm16[i].toInt()
            sumSquares += sample.toDouble() * sample.toDouble()
            if (i > 0 && ((prev >= 0 && sample < 0) || (prev < 0 && sample >= 0))) {
                zeroCrossings++
            }
            prev = sample
        }

        val rms = sqrt(sumSquares / length)
        val zcr = zeroCrossings.toDouble() / length

        return rms >= energyThresholdRms && zcr in minZcr..maxZcr
    }
}

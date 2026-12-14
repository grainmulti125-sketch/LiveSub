package com.livesub

import com.livesub.feature.audio.VoiceActivityDetector
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class VoiceActivityDetectorTest {

    private val vad = VoiceActivityDetector()

    @Test
    fun `silence is rejected`() {
        val silence = ShortArray(1600) { 0 }
        assertFalse(vad.hasSpeech(silence))
    }

    @Test
    fun `speech-band 500Hz sine wave is detected`() {
        val sampleRate = 16_000
        val wave = ShortArray(1600) { i ->
            (sin(2.0 * PI * 500.0 * i / sampleRate) * 6000.0).toInt().toShort()
        }
        assertTrue(vad.hasSpeech(wave))
    }

    @Test
    fun `low amplitude background hiss is rejected`() {
        val hiss = ShortArray(1600) { if (it % 2 == 0) 25 else -25 }
        assertFalse(vad.hasSpeech(hiss))
    }
}

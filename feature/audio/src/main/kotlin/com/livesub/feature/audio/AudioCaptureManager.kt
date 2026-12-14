package com.livesub.feature.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import javax.inject.Inject

data class AudioChunk(
    val pcm16: ShortArray,
    val sampleRate: Int = 16_000,
    val timestampMs: Long = System.currentTimeMillis()
)

class AudioCaptureManager @Inject constructor() {

    companion object {
        const val SAMPLE_RATE = 16_000
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        private const val FRAME_MS = 100
        private const val OVERLAP_MS = 250
    }

    /**
     * Streams speech-containing PCM16 chunks sized dynamically by [chunkDurationMsProvider] (1000..3000ms).
     * Includes a 250ms trailing overlap to prevent splitting words across chunk boundaries.
     */
    @SuppressLint("MissingPermission")
    fun captureFlow(
        mediaProjection: MediaProjection?,
        useMicrophone: Boolean,
        chunkDurationMsProvider: () -> Long,
        vad: VoiceActivityDetector = VoiceActivityDetector()
    ): Flow<AudioChunk> = flow {
        val audioRecord = buildAudioRecord(mediaProjection, useMicrophone)
        val frameSamples = SAMPLE_RATE * FRAME_MS / 1000
        val overlapSamples = SAMPLE_RATE * OVERLAP_MS / 1000
        val readBuffer = ShortArray(frameSamples)
        val accumulator = ArrayList<Short>(SAMPLE_RATE * 4)

        var silentFramesInRow = 0
        var hasVoiceInChunk = false

        try {
            audioRecord.startRecording()
            while (currentCoroutineContext().isActive) {
                val readCount = audioRecord.read(readBuffer, 0, readBuffer.size, AudioRecord.READ_BLOCKING)
                if (readCount <= 0) continue

                val frameHasSpeech = vad.hasSpeech(readBuffer, readCount)
                if (frameHasSpeech) {
                    hasVoiceInChunk = true
                    silentFramesInRow = 0
                } else {
                    silentFramesInRow++
                }

                // Avoid accumulating pure silence indefinitely
                if (hasVoiceInChunk || accumulator.size < overlapSamples) {
                    for (i in 0 until readCount) accumulator.add(readBuffer[i])
                } else {
                    // Keep sliding pre-roll buffer of 250ms so word onsets aren't clipped
                    val excess = (accumulator.size + readCount) - overlapSamples
                    if (excess > 0) accumulator.subList(0, excess.coerceAtMost(accumulator.size)).clear()
                    for (i in 0 until readCount) accumulator.add(readBuffer[i])
                }

                val targetSamples = (SAMPLE_RATE * chunkDurationMsProvider().coerceIn(1000L, 3000L) / 1000L).toInt()
                val minFlushSamples = SAMPLE_RATE * 800 / 1000
                val naturalPause = hasVoiceInChunk && silentFramesInRow >= 4 && accumulator.size >= minFlushSamples
                val reachedLimit = hasVoiceInChunk && accumulator.size >= targetSamples

                if (naturalPause || reachedLimit) {
                    val out = ShortArray(accumulator.size) { accumulator[it] }
                    emit(AudioChunk(pcm16 = out, sampleRate = SAMPLE_RATE))

                    // Retain small overlap if cut mid-speech
                    val retain = if (reachedLimit && !naturalPause) {
                        out.takeLast(overlapSamples.coerceAtMost(out.size))
                    } else {
                        emptyList()
                    }
                    accumulator.clear()
                    accumulator.addAll(retain)
                    hasVoiceInChunk = false
                    silentFramesInRow = 0
                }
            }
        } finally {
            runCatching { audioRecord.stop() }
            runCatching { audioRecord.release() }
        }
    }.flowOn(Dispatchers.IO)

    @SuppressLint("MissingPermission")
    private fun buildAudioRecord(
        mediaProjection: MediaProjection?,
        useMicrophone: Boolean
    ): AudioRecord {
        val minBuf = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
            .coerceAtLeast(SAMPLE_RATE * 2)
        val audioFormat = AudioFormat.Builder()
            .setEncoding(AUDIO_FORMAT)
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(CHANNEL_CONFIG)
            .build()

        return if (!useMicrophone && mediaProjection != null) {
            val captureConfig = AudioPlaybackCaptureConfiguration.Builder(mediaProjection)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .addMatchingUsage(AudioAttributes.USAGE_GAME)
                .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                .build()

            AudioRecord.Builder()
                .setAudioFormat(audioFormat)
                .setBufferSizeInBytes(minBuf * 2)
                .setAudioPlaybackCaptureConfig(captureConfig)
                .build()
        } else {
            AudioRecord.Builder()
                .setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION)
                .setAudioFormat(audioFormat)
                .setBufferSizeInBytes(minBuf * 2)
                .build()
        }
    }
}

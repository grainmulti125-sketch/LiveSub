package com.livesub.feature.stt

data class SttResult(
    val text: String,
    val detectedLanguageCode: String? = null
)

interface SttEngine {
    suspend fun transcribe(
        pcm16: ShortArray,
        sampleRate: Int,
        languageCode: String
    ): SttResult

    fun release() = Unit
}

internal object WavEncoder {
    fun pcm16ToWav(pcm: ShortArray, sampleRate: Int): ByteArray {
        val dataSize = pcm.size * 2
        val out = ByteArray(44 + dataSize)
        fun writeStr(offset: Int, s: String) = s.forEachIndexed { i, c -> out[offset + i] = c.code.toByte() }
        fun writeInt(offset: Int, v: Int) {
            out[offset] = (v and 0xff).toByte()
            out[offset + 1] = ((v shr 8) and 0xff).toByte()
            out[offset + 2] = ((v shr 16) and 0xff).toByte()
            out[offset + 3] = ((v shr 24) and 0xff).toByte()
        }
        fun writeShort(offset: Int, v: Int) {
            out[offset] = (v and 0xff).toByte()
            out[offset + 1] = ((v shr 8) and 0xff).toByte()
        }

        writeStr(0, "RIFF")
        writeInt(4, 36 + dataSize)
        writeStr(8, "WAVE")
        writeStr(12, "fmt ")
        writeInt(16, 16)
        writeShort(20, 1) // PCM
        writeShort(22, 1) // Mono
        writeInt(24, sampleRate)
        writeInt(28, sampleRate * 2)
        writeShort(32, 2)
        writeShort(34, 16)
        writeStr(36, "data")
        writeInt(40, dataSize)

        var idx = 44
        for (sample in pcm) {
            out[idx++] = (sample.toInt() and 0xff).toByte()
            out[idx++] = ((sample.toInt() shr 8) and 0xff).toByte()
        }
        return out
    }
}

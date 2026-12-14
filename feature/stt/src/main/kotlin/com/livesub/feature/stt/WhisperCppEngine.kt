package com.livesub.feature.stt

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

internal object WhisperCppBridge {
    init {
        runCatching { System.loadLibrary("livesub_whisper") }
    }
    external fun initContext(modelPath: String): Long
    external fun transcribe(ctxPtr: Long, audioData: FloatArray, langCode: String, threads: Int): String
    external fun freeContext(ctxPtr: Long)
}

@Singleton
class WhisperCppEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : SttEngine {

    private val mutex = Mutex()
    private var contextPtr: Long = 0L

    fun modelFile(): File = File(context.filesDir, "models/ggml-base.bin")

    fun isModelInstalled(): Boolean = modelFile().exists() && modelFile().length() > 1_000_000L

    override suspend fun transcribe(
        pcm16: ShortArray,
        sampleRate: Int,
        languageCode: String
    ): SttResult = withContext(Dispatchers.Default) {
        mutex.withLock {
            if (contextPtr == 0L) {
                val file = modelFile()
                if (!file.exists()) {
                    throw IllegalStateException("Offline Whisper model missing. Download ggml-base.bin in Settings.")
                }
                contextPtr = WhisperCppBridge.initContext(file.absolutePath)
            }
            if (contextPtr == 0L) {
                throw IllegalStateException("Whisper native library unavailable.")
            }

            val floatPcm = FloatArray(pcm16.size) { pcm16[it] / 32768.0f }
            val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
            val raw = WhisperCppBridge.transcribe(contextPtr, floatPcm, languageCode, threads).trim()
            SttResult(text = raw, detectedLanguageCode = if (languageCode == "auto") null else languageCode)
        }
    }

    override fun release() {
        if (contextPtr != 0L) {
            WhisperCppBridge.freeContext(contextPtr)
            contextPtr = 0L
        }
    }
}

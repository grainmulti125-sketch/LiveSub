package com.livesub.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class OperationMode { OFFLINE, ONLINE }

@Serializable
enum class SttEngineType(val label: String, val isOffline: Boolean) {
    WHISPER_CPP("Whisper.cpp (On-device)", true),
    OPENAI_WHISPER_API("OpenAI Whisper API", false),
    GOOGLE_CLOUD_STT("Google Cloud Speech", false)
}

@Serializable
enum class TranslationEngineType(val label: String, val isOffline: Boolean) {
    ML_KIT("ML Kit (On-device)", true),
    GOOGLE_CLOUD_TRANSLATE("Google Cloud Translate", false),
    DEEPL("DeepL API", false)
}

@Serializable
enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Serializable
data class AppSettings(
    val onboardingCompleted: Boolean = false,
    val sourceLanguageCode: String = SupportedLanguages.AUTO.code,
    val targetLanguageCode: String = "en",
    val mode: OperationMode = OperationMode.OFFLINE,
    val sttEngine: SttEngineType = SttEngineType.WHISPER_CPP,
    val translationEngine: TranslationEngineType = TranslationEngineType.ML_KIT,
    val useMicrophoneFallback: Boolean = false,
    val showDualLine: Boolean = true,
    val showFloatingBubble: Boolean = false,
    val latencyAccuracyBalance: Float = 0.35f, // 0.0 = lowest latency (1s), 1.0 = highest accuracy (3s)
    val themeMode: AppThemeMode = AppThemeMode.DARK
) {
    /** Chunk duration in milliseconds mapped from 1000ms to 3000ms. */
    val chunkDurationMs: Long
        get() = (1000L + (latencyAccuracyBalance.coerceIn(0f, 1f) * 2000L)).toLong()
}

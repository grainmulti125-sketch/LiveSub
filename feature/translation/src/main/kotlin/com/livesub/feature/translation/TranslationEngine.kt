package com.livesub.feature.translation

data class TranslationResult(
    val translatedText: String,
    val detectedSourceLanguage: String? = null
)

interface TranslationEngine {
    suspend fun translate(
        text: String,
        sourceLanguageCode: String,
        targetLanguageCode: String
    ): TranslationResult

    fun close() = Unit
}

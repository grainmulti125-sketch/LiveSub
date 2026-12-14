package com.livesub.feature.translation

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import com.livesub.core.model.SupportedLanguages
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MlKitTranslationEngine @Inject constructor() : TranslationEngine {

    private val mutex = Mutex()
    private val modelManager = RemoteModelManager.getInstance()
    private val languageIdentifier = LanguageIdentification.getClient()

    private var cachedKey: Pair<String, String>? = null
    private var cachedTranslator: Translator? = null

    override suspend fun translate(
        text: String,
        sourceLanguageCode: String,
        targetLanguageCode: String
    ): TranslationResult {
        if (text.isBlank()) return TranslationResult("")

        val resolvedSource = if (sourceLanguageCode == "auto") {
            val id = languageIdentifier.identifyLanguage(text).await()
            if (id == "und") "en" else id
        } else {
            sourceLanguageCode
        }

        val srcLang = SupportedLanguages.byCode(resolvedSource)
        val dstLang = SupportedLanguages.byCode(targetLanguageCode)

        if (srcLang.code == dstLang.code) {
            return TranslationResult(text, srcLang.code)
        }

        val mlSrc = srcLang.mlKitCode?.let { TranslateLanguage.fromLanguageTag(it) }
            ?: error("ML Kit offline translation unavailable for ${srcLang.displayName}. Switch to Online mode.")
        val mlDst = dstLang.mlKitCode?.let { TranslateLanguage.fromLanguageTag(it) }
            ?: error("ML Kit offline translation unavailable for ${dstLang.displayName}. Switch to Online mode.")

        val translator = getOrCreateTranslator(mlSrc, mlDst)
        val conditions = DownloadConditions.Builder().build()
        translator.downloadModelIfNeeded(conditions).await()

        val output = translator.translate(text).await()
        return TranslationResult(translatedText = output, detectedSourceLanguage = srcLang.code)
    }

    private suspend fun getOrCreateTranslator(src: String, dst: String): Translator = mutex.withLock {
        val key = src to dst
        if (cachedKey == key && cachedTranslator != null) return cachedTranslator!!
        cachedTranslator?.close()
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(src)
            .setTargetLanguage(dst)
            .build()
        return Translation.getClient(options).also {
            cachedKey = key
            cachedTranslator = it
        }
    }

    suspend fun getDownloadedLanguageCodes(): Set<String> {
        val models = modelManager.getDownloadedModels(TranslateRemoteModel::class.java).await()
        return models.map { it.language }.toSet()
    }

    suspend fun downloadLanguagePack(mlKitCode: String, wifiOnly: Boolean = false) {
        val tag = TranslateLanguage.fromLanguageTag(mlKitCode) ?: return
        val model = TranslateRemoteModel.Builder(tag).build()
        val conditions = DownloadConditions.Builder().apply {
            if (wifiOnly) requireWifi()
        }.build()
        modelManager.download(model, conditions).await()
    }

    suspend fun deleteLanguagePack(mlKitCode: String) {
        val tag = TranslateLanguage.fromLanguageTag(mlKitCode) ?: return
        val model = TranslateRemoteModel.Builder(tag).build()
        modelManager.deleteDownloadedModel(model).await()
    }

    override fun close() {
        cachedTranslator?.close()
        cachedTranslator = null
        cachedKey = null
    }
}

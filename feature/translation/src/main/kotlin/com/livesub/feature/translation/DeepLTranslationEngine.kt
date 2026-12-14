package com.livesub.feature.translation

import com.livesub.core.data.ApiKeySlot
import com.livesub.core.data.SecureKeyStore
import com.livesub.core.model.SupportedLanguages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject

@Serializable
private data class DeepLItem(
    @SerialName("detected_source_language") val detectedSource: String? = null,
    val text: String = ""
)

@Serializable
private data class DeepLResponse(val translations: List<DeepLItem> = emptyList())

class DeepLTranslationEngine @Inject constructor(
    private val httpClient: OkHttpClient,
    private val keyStore: SecureKeyStore
) : TranslationEngine {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun translate(
        text: String,
        sourceLanguageCode: String,
        targetLanguageCode: String
    ): TranslationResult = withContext(Dispatchers.IO) {
        val apiKey = keyStore.getKey(ApiKeySlot.DEEPL)
        require(apiKey.isNotBlank()) { "DeepL API key not configured in Settings." }

        val target = SupportedLanguages.byCode(targetLanguageCode)
        val deepLTarget = target.deepLCode
            ?: error("DeepL does not support ${target.displayName}. Choose Google Cloud Translate.")

        val baseUrl = if (apiKey.endsWith(":fx")) "https://api-free.deepl.com/v2/translate"
        else "https://api.deepl.com/v2/translate"

        val form = FormBody.Builder()
            .add("text", text)
            .add("target_lang", deepLTarget)
        if (sourceLanguageCode != "auto") {
            SupportedLanguages.byCode(sourceLanguageCode).deepLCode?.take(2)?.let {
                form.add("source_lang", it)
            }
        }

        val request = Request.Builder()
            .url(baseUrl)
            .header("Authorization", "DeepL-Auth-Key $apiKey")
            .post(form.build())
            .build()

        httpClient.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("DeepL HTTP ${resp.code}: $raw")
            val item = json.decodeFromString<DeepLResponse>(raw).translations.firstOrNull()
            TranslationResult(
                translatedText = item?.text.orEmpty(),
                detectedSourceLanguage = item?.detectedSource?.lowercase()
            )
        }
    }
}

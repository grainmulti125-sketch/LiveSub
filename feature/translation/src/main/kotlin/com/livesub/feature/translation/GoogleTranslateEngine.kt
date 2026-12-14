package com.livesub.feature.translation

import com.livesub.core.data.ApiKeySlot
import com.livesub.core.data.SecureKeyStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

@Serializable private data class GTranslateReq(
    val q: String,
    val target: String,
    val source: String? = null,
    val format: String = "text"
)
@Serializable private data class GTranslateItem(
    val translatedText: String = "",
    val detectedSourceLanguage: String? = null
)
@Serializable private data class GTranslateData(val translations: List<GTranslateItem> = emptyList())
@Serializable private data class GTranslateResp(val data: GTranslateData = GTranslateData())

class GoogleTranslateEngine @Inject constructor(
    private val httpClient: OkHttpClient,
    private val keyStore: SecureKeyStore
) : TranslationEngine {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    override suspend fun translate(
        text: String,
        sourceLanguageCode: String,
        targetLanguageCode: String
    ): TranslationResult = withContext(Dispatchers.IO) {
        val apiKey = keyStore.getKey(ApiKeySlot.GOOGLE_CLOUD)
        require(apiKey.isNotBlank()) { "Google Cloud API key not configured in Settings." }

        val target = when (targetLanguageCode) {
            "zh-Hans" -> "zh-CN"
            "zh-Hant" -> "zh-TW"
            else -> targetLanguageCode
        }
        val source = if (sourceLanguageCode == "auto") null else sourceLanguageCode

        val payload = json.encodeToString(GTranslateReq(q = text, target = target, source = source))
        val request = Request.Builder()
            .url("https://translation.googleapis.com/language/translate/v2?key=$apiKey")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("Google Translate HTTP ${resp.code}: $raw")
            val item = json.decodeFromString<GTranslateResp>(raw).data.translations.firstOrNull()
            TranslationResult(
                translatedText = item?.translatedText.orEmpty(),
                detectedSourceLanguage = item?.detectedSourceLanguage
            )
        }
    }
}

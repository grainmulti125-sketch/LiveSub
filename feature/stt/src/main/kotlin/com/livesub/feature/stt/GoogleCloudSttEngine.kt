package com.livesub.feature.stt

import android.util.Base64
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

@Serializable private data class GcpConfig(
    val encoding: String = "LINEAR16",
    val sampleRateHertz: Int,
    val languageCode: String,
    val enableAutomaticPunctuation: Boolean = true
)
@Serializable private data class GcpAudio(val content: String)
@Serializable private data class GcpRecognizeRequest(val config: GcpConfig, val audio: GcpAudio)
@Serializable private data class GcpAlternative(val transcript: String = "")
@Serializable private data class GcpResultItem(val alternatives: List<GcpAlternative> = emptyList())
@Serializable private data class GcpRecognizeResponse(val results: List<GcpResultItem> = emptyList())

class GoogleCloudSttEngine @Inject constructor(
    private val httpClient: OkHttpClient,
    private val keyStore: SecureKeyStore
) : SttEngine {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    override suspend fun transcribe(
        pcm16: ShortArray,
        sampleRate: Int,
        languageCode: String
    ): SttResult = withContext(Dispatchers.IO) {
        val apiKey = keyStore.getKey(ApiKeySlot.GOOGLE_CLOUD)
        require(apiKey.isNotBlank()) { "Google Cloud API key not configured in Settings." }

        val bytes = ByteArray(pcm16.size * 2)
        for (i in pcm16.indices) {
            bytes[i * 2] = (pcm16[i].toInt() and 0xff).toByte()
            bytes[i * 2 + 1] = ((pcm16[i].toInt() shr 8) and 0xff).toByte()
        }
        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        val lang = if (languageCode == "auto") "en-US" else languageCode

        val payload = json.encodeToString(
            GcpRecognizeRequest(
                config = GcpConfig(sampleRateHertz = sampleRate, languageCode = lang),
                audio = GcpAudio(content = b64)
            )
        )

        val request = Request.Builder()
            .url("https://speech.googleapis.com/v1/speech:recognize?key=$apiKey")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("Google STT HTTP ${resp.code}: $raw")
            val parsed = json.decodeFromString<GcpRecognizeResponse>(raw)
            val transcript = parsed.results
                .mapNotNull { it.alternatives.firstOrNull()?.transcript }
                .joinToString(" ")
                .trim()
            SttResult(text = transcript, detectedLanguageCode = lang)
        }
    }
}

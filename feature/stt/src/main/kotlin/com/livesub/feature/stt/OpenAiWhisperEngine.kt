package com.livesub.feature.stt

import com.livesub.core.data.ApiKeySlot
import com.livesub.core.data.SecureKeyStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

@Serializable
private data class WhisperApiResponse(
    val text: String = "",
    val language: String? = null
)

class OpenAiWhisperEngine @Inject constructor(
    private val httpClient: OkHttpClient,
    private val keyStore: SecureKeyStore
) : SttEngine {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun transcribe(
        pcm16: ShortArray,
        sampleRate: Int,
        languageCode: String
    ): SttResult = withContext(Dispatchers.IO) {
        val apiKey = keyStore.getKey(ApiKeySlot.OPENAI)
        require(apiKey.isNotBlank()) { "OpenAI API key not configured in Settings." }

        val wavBytes = WavEncoder.pcm16ToWav(pcm16, sampleRate)
        val bodyBuilder = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("model", "whisper-1")
            .addFormDataPart("response_format", "verbose_json")
            .addFormDataPart(
                "file", "chunk.wav",
                wavBytes.toRequestBody("audio/wav".toMediaType())
            )
        if (languageCode != "auto") {
            bodyBuilder.addFormDataPart("language", languageCode)
        }

        val request = Request.Builder()
            .url("https://api.openai.com/v1/audio/transcriptions")
            .header("Authorization", "Bearer $apiKey")
            .post(bodyBuilder.build())
            .build()

        httpClient.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("OpenAI Whisper HTTP ${resp.code}: $raw")
            val parsed = json.decodeFromString<WhisperApiResponse>(raw)
            SttResult(text = parsed.text.trim(), detectedLanguageCode = parsed.language)
        }
    }
}

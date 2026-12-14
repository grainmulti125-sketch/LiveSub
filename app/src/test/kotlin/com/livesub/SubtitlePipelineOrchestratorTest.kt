package com.livesub

import com.livesub.core.model.AppSettings
import com.livesub.core.model.OperationMode
import com.livesub.feature.audio.AudioCaptureManager
import com.livesub.feature.stt.GoogleCloudSttEngine
import com.livesub.feature.stt.OpenAiWhisperEngine
import com.livesub.feature.stt.SttResult
import com.livesub.feature.stt.WhisperCppEngine
import com.livesub.feature.translation.DeepLTranslationEngine
import com.livesub.feature.translation.GoogleTranslateEngine
import com.livesub.feature.translation.MlKitTranslationEngine
import com.livesub.feature.translation.TranslationResult
import com.livesub.pipeline.SubtitlePipelineOrchestrator
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SubtitlePipelineOrchestratorTest {

    @Test
    fun `offline chunk transcribes and translates into live subtitle state`() = runTest {
        val whisper = mockk<WhisperCppEngine>()
        val mlKit = mockk<MlKitTranslationEngine>()

        coEvery { whisper.transcribe(any(), 16_000, "auto") } returns SttResult("おはようございます", "ja")
        coEvery { mlKit.translate("おはようございます", "ja", "en") } returns TranslationResult("Good morning", "ja")

        val orchestrator = SubtitlePipelineOrchestrator(
            audioCaptureManager = mockk<AudioCaptureManager>(),
            whisperCppEngine = whisper,
            openAiWhisperEngine = mockk<OpenAiWhisperEngine>(),
            googleCloudSttEngine = mockk<GoogleCloudSttEngine>(),
            mlKitTranslationEngine = mlKit,
            googleTranslateEngine = mockk<GoogleTranslateEngine>(),
            deepLTranslationEngine = mockk<DeepLTranslationEngine>()
        )

        orchestrator.processChunk(
            pcm16 = ShortArray(1600) { 1000 },
            sampleRate = 16_000,
            cfg = AppSettings(mode = OperationMode.OFFLINE, sourceLanguageCode = "auto", targetLanguageCode = "en")
        )

        val live = orchestrator.subtitle.value
        assertEquals("おはようございます", live.originalText)
        assertEquals("Good morning", live.translatedText)
        assertEquals("ja", live.detectedLanguageCode)
        coVerify(exactly = 1) { mlKit.translate("おはようございます", "ja", "en") }
    }

    @Test
    fun `blank transcription skips translation call`() = runTest {
        val whisper = mockk<WhisperCppEngine>()
        val mlKit = mockk<MlKitTranslationEngine>()
        coEvery { whisper.transcribe(any(), any(), any()) } returns SttResult("   ", null)

        val orchestrator = SubtitlePipelineOrchestrator(
            audioCaptureManager = mockk(),
            whisperCppEngine = whisper,
            openAiWhisperEngine = mockk(),
            googleCloudSttEngine = mockk(),
            mlKitTranslationEngine = mlKit,
            googleTranslateEngine = mockk(),
            deepLTranslationEngine = mockk()
        )

        orchestrator.processChunk(ShortArray(1600), 16_000, AppSettings())
        coVerify(exactly = 0) { mlKit.translate(any(), any(), any()) }
    }
}

package com.livesub.pipeline

import com.livesub.core.model.AppSettings
import com.livesub.core.model.LiveSubtitle
import com.livesub.core.model.OperationMode
import com.livesub.core.model.PipelineState
import com.livesub.core.model.ServiceStatus
import com.livesub.core.model.SttEngineType
import com.livesub.core.model.TranslationEngineType
import com.livesub.feature.audio.AudioCaptureManager
import com.livesub.feature.stt.GoogleCloudSttEngine
import com.livesub.feature.stt.OpenAiWhisperEngine
import com.livesub.feature.stt.SttEngine
import com.livesub.feature.stt.WhisperCppEngine
import com.livesub.feature.translation.DeepLTranslationEngine
import com.livesub.feature.translation.GoogleTranslateEngine
import com.livesub.feature.translation.MlKitTranslationEngine
import com.livesub.feature.translation.TranslationEngine
import android.media.projection.MediaProjection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SubtitlePipelineOrchestrator @Inject constructor(
    private val audioCaptureManager: AudioCaptureManager,
    private val whisperCppEngine: WhisperCppEngine,
    private val openAiWhisperEngine: OpenAiWhisperEngine,
    private val googleCloudSttEngine: GoogleCloudSttEngine,
    private val mlKitTranslationEngine: MlKitTranslationEngine,
    private val googleTranslateEngine: GoogleTranslateEngine,
    private val deepLTranslationEngine: DeepLTranslationEngine
) {
    private val _state = MutableStateFlow(PipelineState())
    val state: StateFlow<PipelineState> = _state.asStateFlow()

    private val _subtitle = MutableStateFlow(LiveSubtitle())
    val subtitle: StateFlow<LiveSubtitle> = _subtitle.asStateFlow()

    private var pipelineJob: Job? = null
    private var paused = false

    fun start(
        scope: CoroutineScope,
        mediaProjection: MediaProjection?,
        settingsProvider: () -> AppSettings
    ) {
        stop()
        paused = false
        _state.update { it.copy(status = ServiceStatus.RUNNING, errorMessage = null) }

        pipelineJob = scope.launch {
            var backoffMs = 1_000L
            while (true) {
                try {
                    val initialSettings = settingsProvider()
                    audioCaptureManager.captureFlow(
                        mediaProjection = mediaProjection,
                        useMicrophone = initialSettings.useMicrophoneFallback,
                        chunkDurationMsProvider = { settingsProvider().chunkDurationMs }
                    ).collect { chunk ->
                        if (paused) return@collect
                        val cfg = settingsProvider()
                        processChunk(chunk.pcm16, chunk.sampleRate, cfg)
                        backoffMs = 1_000L
                    }
                    break
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    _state.update {
                        it.copy(status = ServiceStatus.ERROR, errorMessage = e.message ?: "Pipeline error")
                    }
                    delay(backoffMs)
                    backoffMs = (backoffMs * 2).coerceAtMost(10_000L)
                    _state.update { it.copy(status = ServiceStatus.RUNNING) }
                }
            }
        }
    }

    internal suspend fun processChunk(pcm16: ShortArray, sampleRate: Int, cfg: AppSettings) {
        val stt = resolveStt(cfg)
        val sttResult = stt.transcribe(pcm16, sampleRate, cfg.sourceLanguageCode)
        val transcript = sttResult.text.trim()
        if (transcript.isBlank()) return

        val sourceCode = if (cfg.sourceLanguageCode == "auto") {
            sttResult.detectedLanguageCode ?: "auto"
        } else {
            cfg.sourceLanguageCode
        }

        val translator = resolveTranslator(cfg)
        val translation = translator.translate(transcript, sourceCode, cfg.targetLanguageCode)

        val live = LiveSubtitle(
            originalText = transcript,
            translatedText = translation.translatedText.ifBlank { transcript },
            detectedLanguageCode = translation.detectedSourceLanguage ?: sttResult.detectedLanguageCode,
            timestampMs = System.currentTimeMillis()
        )
        _subtitle.value = live
        _state.update { it.copy(subtitle = live, errorMessage = null) }
    }

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
        _state.update {
            it.copy(status = if (isPaused) ServiceStatus.PAUSED else ServiceStatus.RUNNING)
        }
    }

    fun stop() {
        pipelineJob?.cancel()
        pipelineJob = null
        paused = false
        _state.update { PipelineState(status = ServiceStatus.STOPPED) }
        _subtitle.value = LiveSubtitle()
    }

    private fun resolveStt(cfg: AppSettings): SttEngine =
        if (cfg.mode == OperationMode.OFFLINE) whisperCppEngine
        else when (cfg.sttEngine) {
            SttEngineType.WHISPER_CPP -> whisperCppEngine
            SttEngineType.OPENAI_WHISPER_API -> openAiWhisperEngine
            SttEngineType.GOOGLE_CLOUD_STT -> googleCloudSttEngine
        }

    private fun resolveTranslator(cfg: AppSettings): TranslationEngine =
        if (cfg.mode == OperationMode.OFFLINE) mlKitTranslationEngine
        else when (cfg.translationEngine) {
            TranslationEngineType.ML_KIT -> mlKitTranslationEngine
            TranslationEngineType.GOOGLE_CLOUD_TRANSLATE -> googleTranslateEngine
            TranslationEngineType.DEEPL -> deepLTranslationEngine
        }
}

package com.livesub.core.model

enum class ServiceStatus { STOPPED, RUNNING, PAUSED, ERROR }

data class LiveSubtitle(
    val originalText: String = "",
    val translatedText: String = "",
    val detectedLanguageCode: String? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

data class PipelineState(
    val status: ServiceStatus = ServiceStatus.STOPPED,
    val subtitle: LiveSubtitle = LiveSubtitle(),
    val isOverlayUnlocked: Boolean = false,
    val errorMessage: String? = null
)

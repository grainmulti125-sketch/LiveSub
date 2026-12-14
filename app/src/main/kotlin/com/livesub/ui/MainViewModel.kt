package com.livesub.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.livesub.core.data.ApiKeySlot
import com.livesub.core.data.PreferencesRepository
import com.livesub.core.data.SecureKeyStore
import com.livesub.core.model.AppSettings
import com.livesub.core.model.StylePreset
import com.livesub.core.model.SubtitleStyle
import com.livesub.feature.stt.WhisperCppEngine
import com.livesub.feature.translation.MlKitTranslationEngine
import com.livesub.pipeline.SubtitlePipelineOrchestrator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val prefs: PreferencesRepository,
    private val keyStore: SecureKeyStore,
    private val orchestrator: SubtitlePipelineOrchestrator,
    private val mlKitTranslationEngine: MlKitTranslationEngine,
    private val whisperCppEngine: WhisperCppEngine
) : ViewModel() {

    val settings: StateFlow<AppSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val style: StateFlow<SubtitleStyle> = prefs.styleFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SubtitleStyle())

    val presets: StateFlow<List<StylePreset>> = prefs.presetsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pipelineState = orchestrator.state

    private val _downloadedPacks = MutableStateFlow<Set<String>>(emptySet())
    val downloadedPacks: StateFlow<Set<String>> = _downloadedPacks.asStateFlow()

    private val _packOperationMsg = MutableStateFlow<String?>(null)
    val packOperationMsg: StateFlow<String?> = _packOperationMsg.asStateFlow()

    val isWhisperModelInstalled: Boolean get() = whisperCppEngine.isModelInstalled()

    init {
        refreshDownloadedPacks()
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { prefs.updateSettings(transform) }
    }

    fun updateStyle(transform: (SubtitleStyle) -> SubtitleStyle) {
        viewModelScope.launch { prefs.updateStyle(transform) }
    }

    fun applyPreset(preset: StylePreset) {
        viewModelScope.launch { prefs.updateStyle { preset.style } }
    }

    fun savePreset(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { prefs.saveCustomPreset(StylePreset(name.trim(), style.value)) }
    }

    fun getApiKey(slot: ApiKeySlot): String = keyStore.getKey(slot)

    fun saveApiKey(slot: ApiKeySlot, value: String) = keyStore.setKey(slot, value)

    fun refreshDownloadedPacks() {
        viewModelScope.launch {
            runCatching { mlKitTranslationEngine.getDownloadedLanguageCodes() }
                .onSuccess { _downloadedPacks.value = it }
        }
    }

    fun downloadPack(mlKitCode: String) {
        viewModelScope.launch {
            _packOperationMsg.value = "Downloading $mlKitCode..."
            runCatching { mlKitTranslationEngine.downloadLanguagePack(mlKitCode) }
                .onSuccess {
                    refreshDownloadedPacks()
                    _packOperationMsg.value = "Downloaded $mlKitCode"
                }
                .onFailure { _packOperationMsg.value = "Download failed: ${it.message}" }
        }
    }

    fun deletePack(mlKitCode: String) {
        viewModelScope.launch {
            runCatching { mlKitTranslationEngine.deleteLanguagePack(mlKitCode) }
                .onSuccess { refreshDownloadedPacks() }
        }
    }
}

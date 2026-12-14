package com.livesub.core.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.livesub.core.model.AppSettings
import com.livesub.core.model.DefaultStylePresets
import com.livesub.core.model.StylePreset
import com.livesub.core.model.SubtitleStyle
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "livesub_prefs")

@Singleton
class PreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private object Keys {
        val SETTINGS = stringPreferencesKey("app_settings_json")
        val STYLE = stringPreferencesKey("subtitle_style_json")
        val PRESETS = stringPreferencesKey("custom_presets_json")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        prefs[Keys.SETTINGS]?.let { runCatching { json.decodeFromString<AppSettings>(it) }.getOrNull() }
            ?: AppSettings()
    }

    val styleFlow: Flow<SubtitleStyle> = context.dataStore.data.map { prefs ->
        prefs[Keys.STYLE]?.let { runCatching { json.decodeFromString<SubtitleStyle>(it) }.getOrNull() }
            ?: SubtitleStyle()
    }

    val presetsFlow: Flow<List<StylePreset>> = context.dataStore.data.map { prefs ->
        val custom = prefs[Keys.PRESETS]?.let {
            runCatching { json.decodeFromString<List<StylePreset>>(it) }.getOrNull()
        }.orEmpty()
        DefaultStylePresets.BUILT_IN + custom
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.SETTINGS]?.let {
                runCatching { json.decodeFromString<AppSettings>(it) }.getOrNull()
            } ?: AppSettings()
            prefs[Keys.SETTINGS] = json.encodeToString(transform(current))
        }
    }

    suspend fun updateStyle(transform: (SubtitleStyle) -> SubtitleStyle) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.STYLE]?.let {
                runCatching { json.decodeFromString<SubtitleStyle>(it) }.getOrNull()
            } ?: SubtitleStyle()
            prefs[Keys.STYLE] = json.encodeToString(transform(current))
        }
    }

    suspend fun saveCustomPreset(preset: StylePreset) {
        context.dataStore.edit { prefs ->
            val existing = prefs[Keys.PRESETS]?.let {
                runCatching { json.decodeFromString<List<StylePreset>>(it) }.getOrNull()
            }.orEmpty().filterNot { it.name.equals(preset.name, ignoreCase = true) }
            prefs[Keys.PRESETS] = json.encodeToString(existing + preset)
        }
    }

    suspend fun deleteCustomPreset(name: String) {
        context.dataStore.edit { prefs ->
            val existing = prefs[Keys.PRESETS]?.let {
                runCatching { json.decodeFromString<List<StylePreset>>(it) }.getOrNull()
            }.orEmpty().filterNot { it.name.equals(name, ignoreCase = true) }
            prefs[Keys.PRESETS] = json.encodeToString(existing)
        }
    }
}

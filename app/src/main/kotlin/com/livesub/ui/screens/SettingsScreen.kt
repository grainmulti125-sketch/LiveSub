package com.livesub.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.livesub.core.data.ApiKeySlot
import com.livesub.core.model.AppThemeMode
import com.livesub.core.model.SttEngineType
import com.livesub.core.model.SupportedLanguages
import com.livesub.core.model.TranslationEngineType
import com.livesub.ui.MainViewModel

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    isIgnoringBatteryOptimizations: () -> Boolean,
    onRequestBatteryOptimization: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val downloadedPacks by viewModel.downloadedPacks.collectAsState()
    val packMsg by viewModel.packOperationMsg.collectAsState()

    var openAiKey by remember { mutableStateOf(viewModel.getApiKey(ApiKeySlot.OPENAI)) }
    var googleKey by remember { mutableStateOf(viewModel.getApiKey(ApiKeySlot.GOOGLE_CLOUD)) }
    var deepLKey by remember { mutableStateOf(viewModel.getApiKey(ApiKeySlot.DEEPL)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall)

        // Theme
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("App Theme", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { viewModel.updateSettings { it.copy(themeMode = mode) } },
                            label = { Text(mode.label) }
                        )
                    }
                }
            }
        }

        // Latency vs Accuracy
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Latency vs. Accuracy (${settings.chunkDurationMs} ms chunks)", style = MaterialTheme.typography.titleMedium)
                Slider(
                    value = settings.latencyAccuracyBalance,
                    onValueChange = { v -> viewModel.updateSettings { it.copy(latencyAccuracyBalance = v) } },
                    valueRange = 0f..1f
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Faster (1.0s)", style = MaterialTheme.typography.bodySmall)
                    Text("More Accurate (3.0s)", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Engines
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Speech-to-Text Engine", style = MaterialTheme.typography.titleMedium)
                SttEngineType.entries.forEach { engine ->
                    FilterChip(
                        selected = settings.sttEngine == engine,
                        onClick = { viewModel.updateSettings { it.copy(sttEngine = engine) } },
                        label = { Text(engine.label) }
                    )
                }
                Text("Translation Engine", style = MaterialTheme.typography.titleMedium)
                TranslationEngineType.entries.forEach { engine ->
                    FilterChip(
                        selected = settings.translationEngine == engine,
                        onClick = { viewModel.updateSettings { it.copy(translationEngine = engine) } },
                        label = { Text(engine.label) }
                    )
                }
            }
        }

        // API Keys
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Online API Keys (Encrypted on Device)", style = MaterialTheme.typography.titleMedium)
                ApiKeyField("OpenAI Whisper API Key", openAiKey, { openAiKey = it }) {
                    viewModel.saveApiKey(ApiKeySlot.OPENAI, openAiKey)
                }
                ApiKeyField("Google Cloud Speech/Translate Key", googleKey, { googleKey = it }) {
                    viewModel.saveApiKey(ApiKeySlot.GOOGLE_CLOUD, googleKey)
                }
                ApiKeyField("DeepL API Key", deepLKey, { deepLKey = it }) {
                    viewModel.saveApiKey(ApiKeySlot.DEEPL, deepLKey)
                }
            }
        }

        // Offline Packs
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Offline Models & Language Packs", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (viewModel.isWhisperModelInstalled) "Whisper.cpp model: Installed (ggml-base.bin)"
                    else "Whisper.cpp model: Copy ggml-base.bin into app files/models/",
                    style = MaterialTheme.typography.bodySmall
                )
                packMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }

                SupportedLanguages.ALL.filter { it.mlKitCode != null }.forEach { lang ->
                    val code = lang.mlKitCode!!
                    val installed = downloadedPacks.contains(code)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${lang.displayName} (${lang.nativeName})", modifier = Modifier.weight(1f))
                        if (installed) {
                            OutlinedButton(onClick = { viewModel.deletePack(code) }) { Text("Remove") }
                        } else {
                            Button(onClick = { viewModel.downloadPack(code) }) { Text("Download") }
                        }
                    }
                }
            }
        }

        // Battery Optimization
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Background Reliability", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (isIgnoringBatteryOptimizations()) "Battery optimization disabled (Recommended)."
                    else "Battery optimization is active; Android may kill subtitles during long videos.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedButton(onClick = onRequestBatteryOptimization) {
                    Text("Configure Battery Exemption")
                }
            }
        }
    }
}

@Composable
private fun ApiKeyField(label: String, value: String, onValueChange: (String) -> Unit, onSave: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        Button(onClick = onSave) { Text("Save") }
    }
}

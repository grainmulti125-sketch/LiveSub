package com.livesub.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.livesub.core.model.AppLanguage
import com.livesub.core.model.OperationMode
import com.livesub.core.model.ServiceStatus
import com.livesub.core.model.SupportedLanguages
import com.livesub.ui.MainViewModel

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onStartCapture: () -> Unit,
    onStopCapture: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val pipeline by viewModel.pipelineState.collectAsState()
    val isActive = pipeline.status == ServiceStatus.RUNNING || pipeline.status == ServiceStatus.PAUSED

    val buttonColor by animateColorAsState(
        targetValue = if (isActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        label = "startStopColor"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("LiveSub", style = MaterialTheme.typography.headlineMedium)

        // Big Start / Stop Button
        Button(
            onClick = { if (isActive) onStopCapture() else onStartCapture() },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = buttonColor),
            modifier = Modifier.size(148.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = if (isActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(44.dp)
                )
                Text(if (isActive) "STOP" else "START", style = MaterialTheme.typography.titleMedium)
            }
        }

        pipeline.errorMessage?.let { err ->
            Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        // Offline / Online Mode Chips
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OperationMode.entries.forEach { mode ->
                FilterChip(
                    selected = settings.mode == mode,
                    onClick = { viewModel.updateSettings { it.copy(mode = mode) } },
                    label = { Text(if (mode == OperationMode.OFFLINE) "Offline (On-Device)" else "Online (API)") }
                )
            }
        }

        // Language Selectors
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LanguageDropdown(
                    label = "Source Language",
                    selected = SupportedLanguages.byCode(settings.sourceLanguageCode),
                    options = SupportedLanguages.SOURCE_OPTIONS,
                    onSelected = { lang -> viewModel.updateSettings { it.copy(sourceLanguageCode = lang.code) } }
                )
                LanguageDropdown(
                    label = "Target Language",
                    selected = SupportedLanguages.byCode(settings.targetLanguageCode),
                    options = SupportedLanguages.TARGET_OPTIONS,
                    onSelected = { lang -> viewModel.updateSettings { it.copy(targetLanguageCode = lang.code) } }
                )
            }
        }

        // Quick Toggles
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ToggleRow(
                    title = "Dual-line subtitles",
                    subtitle = "Show original transcript above translation",
                    checked = settings.showDualLine,
                    onCheckedChange = { v -> viewModel.updateSettings { it.copy(showDualLine = v) } }
                )
                ToggleRow(
                    title = "Use microphone fallback",
                    subtitle = "Capture room audio instead of internal app audio",
                    checked = settings.useMicrophoneFallback,
                    onCheckedChange = { v -> viewModel.updateSettings { it.copy(useMicrophoneFallback = v) } }
                )
                ToggleRow(
                    title = "Floating control bubble",
                    subtitle = "Show quick move/lock handle over apps",
                    checked = settings.showFloatingBubble,
                    onCheckedChange = { v -> viewModel.updateSettings { it.copy(showFloatingBubble = v) } }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageDropdown(
    label: String,
    selected: AppLanguage,
    options: List<AppLanguage>,
    onSelected: (AppLanguage) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = "${selected.displayName} (${selected.nativeName})",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { lang ->
                DropdownMenuItem(
                    text = { Text("${lang.displayName} — ${lang.nativeName}") },
                    onClick = {
                        onSelected(lang)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
internal fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

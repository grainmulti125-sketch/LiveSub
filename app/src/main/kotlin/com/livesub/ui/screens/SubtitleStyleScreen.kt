package com.livesub.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.livesub.core.model.LiveSubtitle
import com.livesub.core.model.SubtitleAlignment
import com.livesub.core.model.SubtitleFontFamily
import com.livesub.core.model.SubtitlePositionPreset
import com.livesub.feature.overlay.SubtitleBannerContent
import com.livesub.ui.MainViewModel
import kotlin.math.roundToInt

private val SWATCH_COLORS = listOf(
    0xFFFFFFFF, 0xFFFFEB3B, 0xFF80DEEA, 0xFFA5D6A7, 0xFFFFAB91, 0xFF000000, 0xFF1A1D24, 0xFF0D47A1
)

@Composable
fun SubtitleStyleScreen(viewModel: MainViewModel) {
    val style by viewModel.style.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val presets by viewModel.presets.collectAsState()
    var presetNameInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Subtitle Style", style = MaterialTheme.typography.headlineSmall)

        // Live Preview Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF1F2937), Color(0xFF4B5563), Color(0xFF111827))))
                .padding(12.dp),
            contentAlignment = when {
                style.positionYFraction < 0.33f -> Alignment.TopCenter
                style.positionYFraction > 0.66f -> Alignment.BottomCenter
                else -> Alignment.Center
            }
        ) {
            Box(modifier = Modifier.fillMaxWidth(style.widthFraction)) {
                SubtitleBannerContent(
                    subtitle = LiveSubtitle(
                        originalText = "こんにちは • नमस्ते • നമസ്കാരം",
                        translatedText = "Live translated subtitles update here in real time."
                    ),
                    style = style,
                    showDualLine = settings.showDualLine,
                    visible = true,
                    isUnlocked = false
                )
            }
        }

        // Presets Row
        Text("Presets", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { preset ->
                FilterChip(
                    selected = false,
                    onClick = { viewModel.applyPreset(preset) },
                    label = { Text(preset.name) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = presetNameInput,
                onValueChange = { presetNameInput = it },
                label = { Text("Save current as preset") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = {
                viewModel.savePreset(presetNameInput)
                presetNameInput = ""
            }) { Text("Save") }
        }

        // Font Family
        Text("Font Family", style = MaterialTheme.typography.titleSmall)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SubtitleFontFamily.entries.forEach { fam ->
                FilterChip(
                    selected = style.fontFamily == fam,
                    onClick = { viewModel.updateStyle { it.copy(fontFamily = fam) } },
                    label = { Text(fam.label) }
                )
            }
        }

        // Typography toggles
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = style.isBold,
                onClick = { viewModel.updateStyle { it.copy(isBold = !it.isBold) } },
                label = { Text("Bold") }
            )
            FilterChip(
                selected = style.isItalic,
                onClick = { viewModel.updateStyle { it.copy(isItalic = !it.isItalic) } },
                label = { Text("Italic") }
            )
            FilterChip(
                selected = style.outlineEnabled,
                onClick = { viewModel.updateStyle { it.copy(outlineEnabled = !it.outlineEnabled) } },
                label = { Text("Outline") }
            )
            FilterChip(
                selected = style.shadowEnabled,
                onClick = { viewModel.updateStyle { it.copy(shadowEnabled = !it.shadowEnabled) } },
                label = { Text("Shadow") }
            )
        }

        // Sliders
        LabeledSlider("Font Size", "${style.fontSizeSp.roundToInt()} sp", style.fontSizeSp, 12f..36f) { v ->
            viewModel.updateStyle { it.copy(fontSizeSp = v) }
        }
        LabeledSlider("Text Opacity", "${(style.textOpacity * 100).roundToInt()}%", style.textOpacity, 0.2f..1f) { v ->
            viewModel.updateStyle { it.copy(textOpacity = v) }
        }
        LabeledSlider("Background Opacity", "${(style.backgroundOpacity * 100).roundToInt()}%", style.backgroundOpacity, 0f..1f) { v ->
            viewModel.updateStyle { it.copy(backgroundOpacity = v) }
        }
        LabeledSlider("Overlay Width", "${(style.widthFraction * 100).roundToInt()}%", style.widthFraction, 0.45f..0.98f) { v ->
            viewModel.updateStyle { it.copy(widthFraction = v) }
        }
        LabeledSlider("Max Lines", "${style.maxLines}", style.maxLines.toFloat(), 1f..4f, steps = 2) { v ->
            viewModel.updateStyle { it.copy(maxLines = v.roundToInt()) }
        }
        LabeledSlider("Corner Radius", "${style.cornerRadiusDp.roundToInt()} dp", style.cornerRadiusDp, 0f..28f) { v ->
            viewModel.updateStyle { it.copy(cornerRadiusDp = v) }
        }
        LabeledSlider("Padding", "${style.paddingHorizontalDp.roundToInt()} dp", style.paddingHorizontalDp, 4f..28f) { v ->
            viewModel.updateStyle { it.copy(paddingHorizontalDp = v, paddingVerticalDp = v * 0.6f) }
        }
        LabeledSlider("Auto-hide Silence", "${style.autoHideSeconds}s", style.autoHideSeconds.toFloat(), 0f..15f) { v ->
            viewModel.updateStyle { it.copy(autoHideSeconds = v.roundToInt()) }
        }

        // Colors
        ColorRow("Text Color", style.textColorArgb) { c -> viewModel.updateStyle { it.copy(textColorArgb = c) } }
        ColorRow("Background Color", style.backgroundColorArgb) { c -> viewModel.updateStyle { it.copy(backgroundColorArgb = c) } }

        // Position & Alignment
        Text("Position Preset", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SubtitlePositionPreset.entries.forEach { pos ->
                FilterChip(
                    selected = kotlin.math.abs(style.positionYFraction - pos.normalizedY) < 0.08f,
                    onClick = { viewModel.updateStyle { it.copy(positionYFraction = pos.normalizedY) } },
                    label = { Text(pos.label) }
                )
            }
        }

        Text("Text Alignment", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SubtitleAlignment.entries.forEach { align ->
                FilterChip(
                    selected = style.alignment == align,
                    onClick = { viewModel.updateStyle { it.copy(alignment = align) } },
                    label = { Text(align.label) }
                )
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(valueText, style = MaterialTheme.typography.bodySmall)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range, steps = steps)
    }
}

@Composable
private fun ColorRow(label: String, selectedArgb: Long, onSelect: (Long) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SWATCH_COLORS.forEach { argb ->
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (argb == selectedArgb) 3.dp else 1.dp,
                            color = if (argb == selectedArgb) MaterialTheme.colorScheme.primary else Color.Gray,
                            shape = CircleShape
                        )
                        .clickable { onSelect(argb) }
                )
            }
        }
    }
}

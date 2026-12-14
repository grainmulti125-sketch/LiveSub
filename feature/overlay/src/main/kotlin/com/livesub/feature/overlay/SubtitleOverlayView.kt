package com.livesub.feature.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.livesub.core.model.LiveSubtitle
import com.livesub.core.model.SubtitleAlignment
import com.livesub.core.model.SubtitleFontFamily
import com.livesub.core.model.SubtitleStyle

@Composable
fun SubtitleBannerContent(
    subtitle: LiveSubtitle,
    style: SubtitleStyle,
    showDualLine: Boolean,
    visible: Boolean,
    isUnlocked: Boolean,
    onDragDelta: (dx: Float, dy: Float) -> Unit = { _, _ -> },
    onResizeWidthDelta: (dx: Float) -> Unit = {},
    onLockToggle: () -> Unit = {}
) {
    val fontFamily = when (style.fontFamily) {
        SubtitleFontFamily.SYSTEM_SANS, SubtitleFontFamily.NOTO_CJK_INDIC -> FontFamily.SansSerif
        SubtitleFontFamily.SYSTEM_SERIF -> FontFamily.Serif
        SubtitleFontFamily.MONOSPACE -> FontFamily.Monospace
    }
    val textAlign = when (style.alignment) {
        SubtitleAlignment.START -> TextAlign.Start
        SubtitleAlignment.CENTER -> TextAlign.Center
        SubtitleAlignment.END -> TextAlign.End
    }
    val bgColor = Color(style.backgroundColorArgb).copy(alpha = style.backgroundOpacity)
    val fgColor = Color(style.textColorArgb).copy(alpha = style.textOpacity)
    val outlineColor = Color(style.outlineColorArgb).copy(alpha = style.textOpacity)

    val baseTextStyle = TextStyle(
        fontSize = style.fontSizeSp.sp,
        fontFamily = fontFamily,
        fontWeight = if (style.isBold) FontWeight.Bold else FontWeight.Normal,
        fontStyle = if (style.isItalic) FontStyle.Italic else FontStyle.Normal,
        textAlign = textAlign,
        shadow = if (style.shadowEnabled) Shadow(Color.Black, Offset(2f, 2f), 4f) else null
    )

    AnimatedVisibility(
        visible = visible || isUnlocked,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(style.cornerRadiusDp.dp))
                .background(bgColor)
                .then(
                    if (isUnlocked) Modifier
                        .border(1.5.dp, Color(0xFF64B5F6), RoundedCornerShape(style.cornerRadiusDp.dp))
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                onDragDelta(dragAmount.x, dragAmount.y)
                            }
                        }
                    else Modifier
                )
                .padding(horizontal = style.paddingHorizontalDp.dp, vertical = style.paddingVerticalDp.dp)
        ) {
            if (isUnlocked) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.DragIndicator, contentDescription = "Drag", tint = Color(0xFF90CAF9), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Drag to move • Drag corner to resize", color = Color(0xFF90CAF9), fontSize = 11.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = onLockToggle, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Lock, contentDescription = "Lock overlay", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    Icon(
                        Icons.Default.OpenInFull,
                        contentDescription = "Resize",
                        tint = Color(0xFF90CAF9),
                        modifier = Modifier
                            .size(18.dp)
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    onResizeWidthDelta(dragAmount.x)
                                }
                            }
                    )
                }
                Spacer(Modifier.height(4.dp))
            }

            if (showDualLine && subtitle.originalText.isNotBlank()) {
                OutlinedSubtitleText(
                    text = subtitle.originalText,
                    style = baseTextStyle.copy(fontSize = (style.fontSizeSp * 0.78f).sp),
                    color = fgColor.copy(alpha = (style.textOpacity * 0.8f)),
                    outlineColor = outlineColor,
                    outlineEnabled = style.outlineEnabled,
                    maxLines = (style.maxLines / 2).coerceAtLeast(1)
                )
                Spacer(Modifier.height(2.dp))
            }

            val mainText = subtitle.translatedText.ifBlank {
                if (isUnlocked) "LiveSub preview — lock handle to resume click-through" else ""
            }
            if (mainText.isNotBlank()) {
                OutlinedSubtitleText(
                    text = mainText,
                    style = baseTextStyle,
                    color = fgColor,
                    outlineColor = outlineColor,
                    outlineEnabled = style.outlineEnabled,
                    maxLines = style.maxLines
                )
            }
        }
    }
}

@Composable
private fun OutlinedSubtitleText(
    text: String,
    style: TextStyle,
    color: Color,
    outlineColor: Color,
    outlineEnabled: Boolean,
    maxLines: Int
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        if (outlineEnabled) {
            Text(
                text = text,
                style = style.copy(
                    color = outlineColor,
                    drawStyle = Stroke(width = 4f, join = StrokeJoin.Round)
                ),
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Text(
            text = text,
            style = style.copy(color = color),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

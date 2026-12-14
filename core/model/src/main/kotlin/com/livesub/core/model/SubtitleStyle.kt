package com.livesub.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class SubtitleFontFamily(val label: String) {
    SYSTEM_SANS("System Sans (All Scripts)"),
    SYSTEM_SERIF("System Serif"),
    MONOSPACE("Monospace"),
    NOTO_CJK_INDIC("Noto Universal (CJK + Indic)")
}

@Serializable
enum class SubtitlePositionPreset(val label: String, val normalizedY: Float) {
    TOP("Top", 0.12f),
    MIDDLE("Middle", 0.48f),
    BOTTOM("Bottom", 0.82f)
}

@Serializable
enum class SubtitleAlignment(val label: String) {
    START("Left"),
    CENTER("Center"),
    END("Right")
}

@Serializable
data class SubtitleStyle(
    val fontSizeSp: Float = 18f,
    val fontFamily: SubtitleFontFamily = SubtitleFontFamily.SYSTEM_SANS,
    val isBold: Boolean = true,
    val isItalic: Boolean = false,
    val textColorArgb: Long = 0xFFFFFFFF,
    val outlineEnabled: Boolean = true,
    val shadowEnabled: Boolean = true,
    val outlineColorArgb: Long = 0xFF000000,
    val backgroundColorArgb: Long = 0xFF101014,
    val backgroundOpacity: Float = 0.72f,
    val textOpacity: Float = 1.0f,
    val positionXFraction: Float = 0.5f,
    val positionYFraction: Float = SubtitlePositionPreset.BOTTOM.normalizedY,
    val widthFraction: Float = 0.88f,
    val maxLines: Int = 3,
    val cornerRadiusDp: Float = 12f,
    val paddingHorizontalDp: Float = 14f,
    val paddingVerticalDp: Float = 8f,
    val alignment: SubtitleAlignment = SubtitleAlignment.CENTER,
    val autoHideSeconds: Int = 5
)

@Serializable
data class StylePreset(
    val name: String,
    val style: SubtitleStyle
)

object DefaultStylePresets {
    val MOVIE = StylePreset(
        name = "Movie",
        style = SubtitleStyle(
            fontSizeSp = 20f,
            isBold = true,
            textColorArgb = 0xFFFFEB3B,
            outlineEnabled = true,
            shadowEnabled = true,
            backgroundColorArgb = 0xFF000000,
            backgroundOpacity = 0.35f,
            positionYFraction = 0.85f,
            maxLines = 2,
            cornerRadiusDp = 8f
        )
    )

    val LECTURE = StylePreset(
        name = "Lecture",
        style = SubtitleStyle(
            fontSizeSp = 16f,
            isBold = false,
            textColorArgb = 0xFFFFFFFF,
            outlineEnabled = false,
            shadowEnabled = false,
            backgroundColorArgb = 0xFF1A1D24,
            backgroundOpacity = 0.88f,
            positionYFraction = 0.14f,
            widthFraction = 0.94f,
            maxLines = 4,
            cornerRadiusDp = 14f,
            alignment = SubtitleAlignment.START,
            autoHideSeconds = 10
        )
    )

    val BUILT_IN = listOf(MOVIE, LECTURE)
}

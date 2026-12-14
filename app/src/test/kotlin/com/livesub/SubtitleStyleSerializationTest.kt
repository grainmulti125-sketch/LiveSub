package com.livesub

import com.livesub.core.model.DefaultStylePresets
import com.livesub.core.model.StylePreset
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class SubtitleStyleSerializationTest {
    @Test
    fun `style preset round-trips cleanly through kotlinx serialization`() {
        val json = Json { encodeDefaults = true }
        val encoded = json.encodeToString(DefaultStylePresets.MOVIE)
        val decoded = json.decodeFromString<StylePreset>(encoded)
        assertEquals(DefaultStylePresets.MOVIE, decoded)
    }
}

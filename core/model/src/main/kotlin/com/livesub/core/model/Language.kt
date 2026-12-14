package com.livesub.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class LanguageGroup { INTERNATIONAL, INDIAN }

@Serializable
data class AppLanguage(
    val code: String,          // BCP-47 / ISO-639-1 (e.g., "zh-Hans", "ml")
    val sttCode: String,       // Whisper / Google STT code
    val mlKitCode: String?,    // Null if ML Kit on-device lacks pack (requires online fallback)
    val deepLCode: String?,    // DeepL target code if supported
    val displayName: String,
    val nativeName: String,
    val group: LanguageGroup
)

object SupportedLanguages {
    val AUTO = AppLanguage(
        code = "auto", sttCode = "auto", mlKitCode = null, deepLCode = null,
        displayName = "Auto-detect", nativeName = "Auto", group = LanguageGroup.INTERNATIONAL
    )

    val ALL: List<AppLanguage> = listOf(
        // International
        AppLanguage("en", "en", "en", "EN-US", "English", "English", LanguageGroup.INTERNATIONAL),
        AppLanguage("ja", "ja", "ja", "JA", "Japanese", "日本語", LanguageGroup.INTERNATIONAL),
        AppLanguage("ko", "ko", "ko", "KO", "Korean", "한국어", LanguageGroup.INTERNATIONAL),
        AppLanguage("zh-Hans", "zh", "zh", "ZH-HANS", "Chinese (Simplified)", "简体中文", LanguageGroup.INTERNATIONAL),
        AppLanguage("zh-Hant", "zh", "zh", "ZH-HANT", "Chinese (Traditional)", "繁體中文", LanguageGroup.INTERNATIONAL),
        AppLanguage("es", "es", "es", "ES", "Spanish", "Español", LanguageGroup.INTERNATIONAL),
        AppLanguage("fr", "fr", "fr", "FR", "French", "Français", LanguageGroup.INTERNATIONAL),
        AppLanguage("de", "de", "de", "DE", "German", "Deutsch", LanguageGroup.INTERNATIONAL),
        AppLanguage("it", "it", "it", "IT", "Italian", "Italiano", LanguageGroup.INTERNATIONAL),
        AppLanguage("pt", "pt", "pt", "PT-BR", "Portuguese", "Português", LanguageGroup.INTERNATIONAL),
        AppLanguage("ru", "ru", "ru", "RU", "Russian", "Русский", LanguageGroup.INTERNATIONAL),
        AppLanguage("ar", "ar", "ar", "AR", "Arabic", "العربية", LanguageGroup.INTERNATIONAL),
        AppLanguage("tr", "tr", "tr", "TR", "Turkish", "Türkçe", LanguageGroup.INTERNATIONAL),
        AppLanguage("id", "id", "id", "ID", "Indonesian", "Bahasa Indonesia", LanguageGroup.INTERNATIONAL),
        AppLanguage("th", "th", "th", null, "Thai", "ไทย", LanguageGroup.INTERNATIONAL),
        AppLanguage("vi", "vi", "vi", null, "Vietnamese", "Tiếng Việt", LanguageGroup.INTERNATIONAL),
        AppLanguage("nl", "nl", "nl", "NL", "Dutch", "Nederlands", LanguageGroup.INTERNATIONAL),
        AppLanguage("pl", "pl", "pl", "PL", "Polish", "Polski", LanguageGroup.INTERNATIONAL),

        // Indian
        AppLanguage("hi", "hi", "hi", null, "Hindi", "हिन्दी", LanguageGroup.INDIAN),
        AppLanguage("ml", "ml", null, null, "Malayalam", "മലയാളം", LanguageGroup.INDIAN),
        AppLanguage("ta", "ta", "ta", null, "Tamil", "தமிழ்", LanguageGroup.INDIAN),
        AppLanguage("te", "te", "te", null, "Telugu", "తెలుగు", LanguageGroup.INDIAN),
        AppLanguage("kn", "kn", "kn", null, "Kannada", "ಕನ್ನಡ", LanguageGroup.INDIAN),
        AppLanguage("bn", "bn", "bn", null, "Bengali", "বাংলা", LanguageGroup.INDIAN),
        AppLanguage("mr", "mr", "mr", null, "Marathi", "मराठी", LanguageGroup.INDIAN),
        AppLanguage("gu", "gu", "gu", null, "Gujarati", "ગુજરાતી", LanguageGroup.INDIAN),
        AppLanguage("ur", "ur", "ur", null, "Urdu", "اردو", LanguageGroup.INDIAN)
    )

    val SOURCE_OPTIONS: List<AppLanguage> = listOf(AUTO) + ALL
    val TARGET_OPTIONS: List<AppLanguage> = ALL

    fun byCode(code: String): AppLanguage =
        SOURCE_OPTIONS.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ALL.first()
}

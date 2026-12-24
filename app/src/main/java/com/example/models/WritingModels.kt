package com.example.models

enum class WritingLanguage(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val shortBadge: String,
    val isRtl: Boolean = false
) {
    SONINKE("snk", "Soninke", "Sooninkanxanne", "SNK", false),
    ENGLISH("en", "English", "English", "EN", false),
    FRENCH("fr", "French", "Français", "FR", false),
    SPANISH("es", "Spanish", "Español", "ES", false),
    ARABIC("ar", "Arabic", "العربية", "AR", true);

    companion object {
        fun fromCode(code: String?): WritingLanguage {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SONINKE
        }
    }
}

enum class DocumentFormat(val code: String, val label: String) {
    RICH_TEXT("rich", "Rich Text"),
    PLAIN_TEXT("plain", "Plain Text");

    companion object {
        fun fromCode(code: String?): DocumentFormat {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: RICH_TEXT
        }
    }
}

enum class TextAlignMode(val code: String, val label: String) {
    START("start", "Start"),
    CENTER("center", "Center"),
    END("end", "End");

    companion object {
        fun fromCode(code: String?): TextAlignMode {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: START
        }
    }
}

enum class SortOption(val label: String) {
    MODIFIED_DESC("Last modified"),
    MODIFIED_ASC("Oldest modified"),
    CREATED_DESC("Newest created"),
    NAME_ASC("Name (A–Z)"),
    NAME_DESC("Name (Z–A)")
}

enum class AppThemeMode(val code: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromCode(code: String?): AppThemeMode {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
        }
    }
}

enum class KeyboardThemeMode(val code: String, val label: String) {
    VIOLET_PINK("violet_pink", "Violet Pink"),
    DARK_NAVY("navy", "SG Navy"),
    SKY_LIGHT("light", "Sky Light"),
    PINK_ACCENT("pink", "DeepPink Dark");

    companion object {
        fun fromCode(code: String?): KeyboardThemeMode {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: VIOLET_PINK
        }
    }
}

enum class KeyboardHeightMode(val code: String, val label: String, val keyHeightDp: Float) {
    COMPACT("compact", "Compact", 42f),
    NORMAL("normal", "Normal", 48f),
    TALL("tall", "Tall", 55f);

    companion object {
        fun fromCode(code: String?): KeyboardHeightMode {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: NORMAL
        }
    }
}

enum class WritingSystem(
    val code: String,
    val label: String,
    val scriptHint: String,
    val isFullySupported: Boolean,
    val supportNote: String
) {
    LATIN(
        code = "latin",
        label = "Latin",
        scriptHint = "Sooninkanxanne (Ŋ, Ɲ)",
        isFullySupported = true,
        supportNote = "Full native Android keyboard, editor, font, and dictionary support."
    ),
    AJAMI(
        code = "ajami",
        label = "Ajami",
        scriptHint = "عجمي • Arabic Script (RTL)",
        isFullySupported = true,
        supportNote = "Rendered right-to-left using bundled Noto Sans Arabic and the Arabic keyboard layout. Extended Ajami diacritics can be added in Special Characters."
    ),
    NTI(
        code = "nti",
        label = "N'ti",
        scriptHint = "Unicode / Font Pending",
        isFullySupported = false,
        supportNote = "N'ti script does not yet have a standardized Android system Unicode mapping or bundled font. Use Latin or Ajami until verified N'ti font encoding is available."
    );

    companion object {
        fun fromCode(code: String?): WritingSystem {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: LATIN
        }
    }
}

data class StorageStats(
    val activeDocumentCount: Int = 0,
    val deletedDocumentCount: Int = 0,
    val folderCount: Int = 0,
    val totalWords: Int = 0,
    val totalCharacters: Int = 0,
    val estimatedBytes: Long = 0L
)

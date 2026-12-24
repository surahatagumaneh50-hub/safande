package com.example.keyboard

import com.example.models.WritingLanguage

enum class KeyboardPage {
    LETTERS,
    NUMBERS,
    SYMBOLS,
    SPECIAL_CHARS,
    EMOJI,
    CLIPBOARD
}

object KeyboardLayouts {
    fun numberRowKeys(): List<String> = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")

    fun letterRows(language: WritingLanguage): List<List<String>> {
        return when (language) {
            WritingLanguage.SONINKE -> listOf(
                listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
                listOf("a", "s", "d", "f", "g", "h", "j", "k", "l", "ŋ"),
                listOf("z", "x", "c", "v", "b", "n", "m", "ɲ")
            )
            WritingLanguage.ENGLISH -> listOf(
                listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
                listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
                listOf("z", "x", "c", "v", "b", "n", "m")
            )
            WritingLanguage.FRENCH -> listOf(
                listOf("a", "z", "e", "r", "t", "y", "u", "i", "o", "p"),
                listOf("q", "s", "d", "f", "g", "h", "j", "k", "l", "m"),
                listOf("w", "x", "c", "v", "b", "n", "é")
            )
            WritingLanguage.SPANISH -> listOf(
                listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
                listOf("a", "s", "d", "f", "g", "h", "j", "k", "l", "ñ"),
                listOf("z", "x", "c", "v", "b", "n", "m")
            )
            WritingLanguage.ARABIC -> listOf(
                listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج", "د"),
                listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك", "ط"),
                listOf("ئ", "ء", "ؤ", "ر", "لا", "ى", "ة", "و", "ز", "ظ")
            )
        }
    }

    // Superscript digit hints displayed on top-row letter keys (1..0), inserted on long-press
    fun topRowDigitHint(language: WritingLanguage, keyIndex: Int): String? {
        if (language.isRtl) return null
        val digits = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        return digits.getOrNull(keyIndex)
    }

    fun numberRows(language: WritingLanguage): List<List<String>> {
        val comma = if (language.isRtl) "،" else ","
        val question = if (language.isRtl) "؟" else "?"
        val semicolon = if (language.isRtl) "؛" else ";"
        return listOf(
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
            listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/"),
            listOf("*", "\"", "'", ":", semicolon, "!", question, comma, ".")
        )
    }

    fun symbolRows(language: WritingLanguage): List<List<String>> {
        return listOf(
            listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "Δ"),
            listOf("£", "€", "¥", "¢", "^", "°", "=", "{", "}", "\\"),
            listOf("%", "©", "®", "™", "✓", "[", "]", "<", ">", if (language == WritingLanguage.SPANISH) "¿" else "«")
        )
    }

    fun emojiRows(): List<List<String>> = listOf(
        listOf("😀", "😂", "🥰", "😍", "😊", "🙏", "👍", "👏"),
        listOf("🔥", "❤️", "💖", "✨", "🎉", "💯", "🙌", "🤝"),
        listOf("😎", "🤔", "😢", "😭", "😮", "🥳", "💪", "🌟"),
        listOf("🌍", "✍️", "📱", "💬", "🎵", "📚", "☀️", "🌙")
    )

    fun specialCharsPanel(
        language: WritingLanguage,
        customSoninkeChars: List<String>
    ): List<String> {
        return when (language) {
            WritingLanguage.SONINKE -> customSoninkeChars
            WritingLanguage.ENGLISH -> listOf("é", "è", "ê", "ñ", "ç", "ü", "—", "–", "…", "“", "”", "•", "§", "°")
            WritingLanguage.FRENCH -> listOf("é", "è", "ê", "ë", "à", "â", "ç", "ù", "û", "ü", "î", "ï", "ô", "œ", "Œ", "«", "»")
            WritingLanguage.SPANISH -> listOf("á", "é", "í", "ó", "ú", "ü", "ñ", "Ñ", "¿", "¡", "«", "»", "°", "€")
            WritingLanguage.ARABIC -> listOf("أ", "إ", "آ", "ء", "ؤ", "ئ", "ة", "ى", "َ", "ُ", "ِ", "ْ", "ّ", "ً", "ٌ", "ٍ", "،", "؛", "؟", "«", "»")
        }
    }

    fun longPressAlternatives(
        key: String,
        language: WritingLanguage,
        digitHint: String? = null
    ): List<String> {
        val base = when (key.lowercase()) {
            "a" -> listOf("à", "á", "â", "ä", "ã", "å", "æ", "ā")
            "e" -> listOf("è", "é", "ê", "ë", "ē", "€")
            "i" -> listOf("ì", "í", "î", "ï", "ī")
            "o" -> listOf("ò", "ó", "ô", "ö", "õ", "œ", "ø", "ō")
            "u" -> listOf("ù", "ú", "û", "ü", "ū")
            "n" -> if (language == WritingLanguage.SONINKE) {
                listOf("ŋ", "Ŋ", "ɲ", "Ɲ", "ñ", "Ñ", "ń")
            } else {
                listOf("ñ", "ń", "ŋ", "ɲ")
            }
            "c" -> listOf("ç", "ć", "č", "©")
            "s" -> listOf("ß", "ś", "š", "$")
            "y" -> listOf("ÿ", "ý", "¥")
            "z" -> listOf("ž", "ź", "ż")
            "ŋ" -> listOf("Ŋ", "ɲ", "Ɲ", "ñ", "n")
            "ɲ" -> listOf("Ɲ", "ŋ", "Ŋ", "ñ", "n")
            "ñ" -> listOf("Ñ", "n", "ŋ", "ɲ")
            "." -> listOf(",", "?", "!", "…", ":", ";", "-", "'", "\"")
            "," -> listOf(".", ";", ":", "،", "«", "»")
            "?" -> listOf("¿", "؟", "!")
            "!" -> listOf("¡", "?")
            "ا" -> listOf("أ", "إ", "آ", "ٱ", "ى")
            "و" -> listOf("ؤ", "ُ")
            "ي" -> listOf("ى", "ئ", "ِ")
            "ه" -> listOf("ة", "ھ")
            "ء" -> listOf("ئ", "ؤ", "أ", "إ")
            "ت" -> listOf("ة", "ث")
            "0" -> listOf("°", "٠")
            "1" -> listOf("¹", "½", "١")
            "2" -> listOf("²", "٢")
            "3" -> listOf("³", "٣")
            "4" -> listOf("٤")
            "5" -> listOf("٥")
            "6" -> listOf("٦")
            "7" -> listOf("٧")
            "8" -> listOf("٨")
            "9" -> listOf("٩")
            else -> emptyList()
        }.let { alts ->
            if (key.length == 1 && key[0].isUpperCase()) {
                alts.map { it.uppercase() }.distinct()
            } else {
                alts
            }
        }
        return if (digitHint != null) {
            (listOf(digitHint) + base).distinct()
        } else {
            base
        }
    }
}

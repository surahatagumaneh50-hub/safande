package com.example.keyboard

import android.text.InputType
import com.example.models.WritingLanguage

data class WordSuggestion(
    val text: String,
    val isSaveAction: Boolean = false,
    val isShortcut: Boolean = false,
    val replacePrefix: String? = null
)

object SuggestionEngine {
    // Strictly detects Android password & sensitive fields so suggestions/learning never run there.
    fun isPasswordField(inputType: Int): Boolean {
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return when (inputClass) {
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
    }

    fun shouldDisableSuggestions(inputType: Int): Boolean {
        if (isPasswordField(inputType)) return true
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        if (inputClass == InputType.TYPE_CLASS_NUMBER || inputClass == InputType.TYPE_CLASS_PHONE) {
            return true
        }
        return inputClass == InputType.TYPE_CLASS_TEXT && (
            variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_URI
            )
    }

    fun extractCurrentWord(textBeforeCursor: String): String {
        if (textBeforeCursor.isEmpty()) return ""
        val sb = StringBuilder()
        var i = textBeforeCursor.length - 1
        while (i >= 0) {
            val ch = textBeforeCursor[i]
            if (ch.isLetterOrDigit() || ch == '\'' || ch == '-' || ch == 'ŋ' || ch == 'Ŋ' || ch == 'ɲ' || ch == 'Ɲ') {
                sb.append(ch)
                i--
            } else {
                break
            }
        }
        return sb.reverse().toString()
    }

    fun extractPreviousWord(textBeforeCursor: String): String {
        val trimmed = textBeforeCursor.trimEnd()
        if (trimmed.isEmpty()) return ""
        return extractCurrentWord(trimmed)
    }

    fun autoCorrectCandidate(
        language: WritingLanguage,
        currentWord: String,
        soninkeLocalDictionary: List<String>,
        customShortcuts: Map<String, String>,
        inputType: Int
    ): String? {
        if (shouldDisableSuggestions(inputType) || currentWord.length < 2) return null
        // Exact custom shortcut expansion takes priority
        customShortcuts.entries.firstOrNull { it.key.equals(currentWord, ignoreCase = true) }?.let {
            return it.value
        }
        // Only apply conservative casing/typo correction for non-Soninke built-in lists or exact user dictionary matches
        val pool = if (language == WritingLanguage.SONINKE) soninkeLocalDictionary else vocabularyFor(language)
        if (pool.isEmpty()) return null
        if (pool.any { it.equals(currentWord, ignoreCase = true) }) return null
        val lower = currentWord.lowercase()
        val match = pool.firstOrNull { candidate ->
            candidate.length == lower.length && editDistanceAtMostOne(lower, candidate.lowercase())
        } ?: return null
        return if (currentWord[0].isUpperCase()) match.replaceFirstChar { it.uppercase() } else match
    }

    private fun editDistanceAtMostOne(a: String, b: String): Boolean {
        if (kotlin.math.abs(a.length - b.length) > 1) return false
        var diffs = 0
        var i = 0
        var j = 0
        while (i < a.length && j < b.length) {
            if (a[i] != b[j]) {
                diffs++
                if (diffs > 1) return false
                if (a.length > b.length) i++ else if (b.length > a.length) j++ else { i++; j++ }
            } else {
                i++; j++
            }
        }
        return diffs + (a.length - i) + (b.length - j) == 1
    }

    fun suggest(
        language: WritingLanguage,
        textBeforeCursor: String,
        soninkeLocalDictionary: List<String>,
        inputType: Int,
        customShortcuts: Map<String, String> = emptyMap(),
        maxCount: Int = 3
    ): List<WordSuggestion> {
        if (shouldDisableSuggestions(inputType)) return emptyList()

        val endsWithSpace = textBeforeCursor.isNotEmpty() && textBeforeCursor.last().isWhitespace()
        val currentPrefix = if (endsWithSpace) "" else extractCurrentWord(textBeforeCursor)
        val previousWord = if (endsWithSpace) extractPreviousWord(textBeforeCursor) else ""

        // Check custom shortcuts matching current prefix first
        val shortcutMatches = if (currentPrefix.isNotEmpty() && customShortcuts.isNotEmpty()) {
            customShortcuts.entries
                .filter { it.key.equals(currentPrefix, ignoreCase = true) || it.key.startsWith(currentPrefix, ignoreCase = true) }
                .take(1)
                .map { WordSuggestion(text = it.value, isShortcut = true, replacePrefix = currentPrefix) }
        } else {
            emptyList()
        }

        // For Soninke: NEVER invent or hardcode fake vocabulary.
        // Only suggest from the user's own customizable local dictionary.
        if (language == WritingLanguage.SONINKE) {
            if (currentPrefix.isEmpty()) {
                return soninkeLocalDictionary.take(maxCount).map { WordSuggestion(it) }
            }
            val matches = soninkeLocalDictionary
                .filter { it.startsWith(currentPrefix, ignoreCase = true) && !it.equals(currentPrefix, ignoreCase = true) }
                .take(maxCount)
                .map { WordSuggestion(it) }
            val exactExists = soninkeLocalDictionary.any { it.equals(currentPrefix, ignoreCase = true) }
            val base = if (!exactExists && currentPrefix.length >= 2) {
                (listOf(WordSuggestion(currentPrefix, isSaveAction = true)) + matches)
            } else {
                matches
            }
            return (shortcutMatches + base).take(maxCount)
        }

        // Next-word predictions when user just pressed space
        if (endsWithSpace && previousWord.isNotEmpty()) {
            val next = nextWordMap(language)[previousWord.lowercase()].orEmpty()
            if (next.isNotEmpty()) {
                return next.take(maxCount).map { WordSuggestion(it) }
            }
        }

        val vocabulary = vocabularyFor(language)
        if (currentPrefix.isEmpty()) {
            return vocabulary.take(maxCount).map { WordSuggestion(it) }
        }
        val matches = vocabulary
            .filter { it.startsWith(currentPrefix, ignoreCase = true) && !it.equals(currentPrefix, ignoreCase = true) }
            .take(maxCount)
            .map { WordSuggestion(it) }
        return (shortcutMatches + matches).take(maxCount)
    }

    private fun vocabularyFor(language: WritingLanguage): List<String> = when (language) {
        WritingLanguage.SONINKE -> emptyList()
        WritingLanguage.ENGLISH -> listOf(
            "the", "hello", "thanks", "please", "you", "have", "that", "with", "this", "from",
            "good", "morning", "evening", "today", "tomorrow", "message", "send", "work", "family",
            "friend", "home", "time", "great", "welcome", "about", "would", "could", "should", "need"
        )
        WritingLanguage.FRENCH -> listOf(
            "bonjour", "merci", "salut", "vous", "nous", "avec", "pour", "dans", "bien", "très",
            "bonsoir", "comment", "aller", "demain", "aujourd'hui", "message", "famille", "travail",
            "maison", "temps", "oui", "non", "encore", "toujours", "beaucoup", "s'il", "plait"
        )
        WritingLanguage.SPANISH -> listOf(
            "hola", "gracias", "buenos", "días", "buenas", "tardes", "noches", "como", "estás",
            "para", "con", "por", "favor", "todo", "bien", "hoy", "mañana", "familia", "amigo",
            "trabajo", "casa", "tiempo", "mensaje", "muchas", "claro", "ahora", "donde"
        )
        WritingLanguage.ARABIC -> listOf(
            "السلام", "عليكم", "مرحبا", "شكرا", "جزيلا", "صباح", "الخير", "مساء", "كيف", "حالك",
            "إن", "شاء", "الله", "اليوم", "غدا", "العمل", "البيت", "العائلة", "صديق", "رسالة",
            "ممتاز", "نعم", "لا", "من", "فضلك", "أهلا", "وسهلا"
        )
    }

    private fun nextWordMap(language: WritingLanguage): Map<String, List<String>> = when (language) {
        WritingLanguage.SONINKE -> emptyMap()
        WritingLanguage.ENGLISH -> mapOf(
            "good" to listOf("morning", "evening", "afternoon"),
            "thank" to listOf("you", "god"),
            "how" to listOf("are", "about", "is"),
            "i" to listOf("am", "will", "have"),
            "see" to listOf("you", "soon", "later"),
            "on" to listOf("my", "the", "time")
        )
        WritingLanguage.FRENCH -> mapOf(
            "bonjour" to listOf("comment", "à", "mon"),
            "merci" to listOf("beaucoup", "pour", "bien"),
            "très" to listOf("bien", "bon", "belle"),
            "s'il" to listOf("vous", "te"),
            "à" to listOf("bientôt", "demain", "plus")
        )
        WritingLanguage.SPANISH -> mapOf(
            "buenos" to listOf("días", "amigos"),
            "buenas" to listOf("tardes", "noches"),
            "muchas" to listOf("gracias", "veces"),
            "por" to listOf("favor", "eso", "la"),
            "cómo" to listOf("estás", "está", "va")
        )
        WritingLanguage.ARABIC -> mapOf(
            "السلام" to listOf("عليكم", "عليكم"),
            "صباح" to listOf("الخير", "النور"),
            "مساء" to listOf("الخير", "النور"),
            "شكرا" to listOf("جزيلا", "لك"),
            "كيف" to listOf("حالك", "الأمور"),
            "إن" to listOf("شاء"),
            "شاء" to listOf("الله")
        )
    }
}

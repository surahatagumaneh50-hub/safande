package com.example

import com.example.data.RichTextCodec
import com.example.keyboard.KeyboardLayouts
import com.example.models.WritingLanguage
import com.example.utilities.TextUtilities
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoninkeTextUnitTest {

    @Test
    fun wordAndCharacterCountsSupportMultilingualText() {
        assertEquals(0, TextUtilities.countWords("   "))
        assertEquals(3, TextUtilities.countWords("Sooninke ŋa ɲama"))
        assertEquals(4, TextUtilities.countWords("مرحبا بكم في سونينكي"))
        assertEquals("Sooninke ŋa".length, TextUtilities.countCharacters("Sooninke ŋa"))
    }

    @Test
    fun arabicDetectionWorksForMixedScripts() {
        assertTrue(TextUtilities.containsArabic("Hello مرحبا"))
        assertFalse(TextUtilities.containsArabic("Sooninkanxanne Ŋ Ɲ Français Español"))
    }

    @Test
    fun richTextSpanToggleAndAdjustmentPreserveFormatting() {
        val text = "Hello Ŋa World"
        val bolded = RichTextCodec.toggleStyleOnRange(
            spans = emptyList(),
            rangeStart = 6,
            rangeEnd = 8,
            toggleBold = true,
            textLength = text.length
        )
        assertEquals(1, bolded.size)
        assertTrue(bolded[0].bold)
        assertEquals(6, bolded[0].start)
        assertEquals(8, bolded[0].end)

        // Inserting text before span shifts it forward accurately
        val updatedText = "Say Hello Ŋa World"
        val shifted = RichTextCodec.adjustSpansForTextChange(bolded, text, updatedText)
        assertEquals(1, shifted.size)
        assertEquals(10, shifted[0].start)
        assertEquals(12, shifted[0].end)
    }

    @Test
    fun keyboardLayoutsExposeAllFiveLanguagesAndSoninkeAlternatives() {
        WritingLanguage.entries.forEach { lang ->
            val rows = KeyboardLayouts.letterRows(lang)
            assertTrue("Expected non-empty layout for ${lang.code}", rows.isNotEmpty())
        }
        val nAlts = KeyboardLayouts.longPressAlternatives("n", WritingLanguage.SONINKE)
        assertTrue(nAlts.contains("ŋ"))
        assertTrue(nAlts.contains("Ŋ"))
        assertTrue(nAlts.contains("ɲ"))
        assertTrue(nAlts.contains("Ɲ"))

        val arAlts = KeyboardLayouts.longPressAlternatives("ا", WritingLanguage.ARABIC)
        assertTrue(arAlts.contains("أ"))
        assertTrue(arAlts.contains("إ"))
    }

    @Test
    fun sanitizeFileNameStripsUnsafeCharacters() {
        val safe = TextUtilities.sanitizeFileName("My/Report:2026*Draft?")
        assertFalse(safe.contains("/"))
        assertFalse(safe.contains(":"))
        assertFalse(safe.contains("*"))
        assertFalse(safe.contains("?"))
    }

    @Test
    fun topRowDigitsAndEmojiPanelAreAvailable() {
        assertEquals("1", KeyboardLayouts.topRowDigitHint(WritingLanguage.SONINKE, 0))
        assertEquals("0", KeyboardLayouts.topRowDigitHint(WritingLanguage.SONINKE, 9))
        assertEquals(null, KeyboardLayouts.topRowDigitHint(WritingLanguage.ARABIC, 0))
        val qAlts = KeyboardLayouts.longPressAlternatives("q", WritingLanguage.SONINKE, "1")
        assertEquals("1", qAlts.first())
        assertTrue(KeyboardLayouts.emojiRows().flatten().size >= 24)
        assertEquals(com.example.models.KeyboardThemeMode.VIOLET_PINK, com.example.models.KeyboardThemeMode.fromCode(null))
    }

    @Test
    fun suggestionEngineProtectsPasswordsAndRespectsCustomSoninkeDictionary() {
        val textType = android.text.InputType.TYPE_CLASS_TEXT
        val passwordType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        val webPassType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
        val numPassType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD

        assertTrue(com.example.keyboard.SuggestionEngine.isPasswordField(passwordType))
        assertTrue(com.example.keyboard.SuggestionEngine.isPasswordField(webPassType))
        assertTrue(com.example.keyboard.SuggestionEngine.isPasswordField(numPassType))
        assertTrue(
            com.example.keyboard.SuggestionEngine.suggest(
                language = WritingLanguage.ENGLISH,
                textBeforeCursor = "hel",
                soninkeLocalDictionary = emptyList(),
                inputType = passwordType
            ).isEmpty()
        )

        // Soninke never invents vocabulary when dictionary is empty
        val emptyDictSuggestions = com.example.keyboard.SuggestionEngine.suggest(
            language = WritingLanguage.SONINKE,
            textBeforeCursor = "",
            soninkeLocalDictionary = emptyList(),
            inputType = textType
        )
        assertTrue(emptyDictSuggestions.isEmpty())

        // Typing a new Soninke word offers save-to-dictionary action
        val saveAction = com.example.keyboard.SuggestionEngine.suggest(
            language = WritingLanguage.SONINKE,
            textBeforeCursor = "ŋa",
            soninkeLocalDictionary = emptyList(),
            inputType = textType
        )
        assertTrue(saveAction.any { it.isSaveAction && it.text == "ŋa" })

        // Typing prefix matches user's own saved local dictionary
        val customMatches = com.example.keyboard.SuggestionEngine.suggest(
            language = WritingLanguage.SONINKE,
            textBeforeCursor = "Soo",
            soninkeLocalDictionary = listOf("Sooninke", "Sooninkanxanne"),
            inputType = textType
        )
        assertTrue(customMatches.any { it.text == "Sooninke" })

        // English next-word prediction after space
        val enNext = com.example.keyboard.SuggestionEngine.suggest(
            language = WritingLanguage.ENGLISH,
            textBeforeCursor = "good ",
            soninkeLocalDictionary = emptyList(),
            inputType = textType
        )
        assertTrue(enNext.any { it.text == "morning" })
    }

    @Test
    fun strikethroughColorsAndHighlightsToggleCorrectly() {
        val text = "Soninke Text Studio"
        val styled = RichTextCodec.toggleStyleOnRange(
            spans = emptyList(),
            rangeStart = 0,
            rangeEnd = 7,
            toggleStrikethrough = true,
            setTextColorHex = "#FF1493",
            setHighlightColorHex = "#FEF08A",
            textLength = text.length
        )
        assertEquals(1, styled.size)
        assertTrue(styled[0].strikethrough)
        assertEquals("#FF1493", styled[0].textColorHex)
        assertEquals("#FEF08A", styled[0].highlightColorHex)

        val cleared = RichTextCodec.toggleStyleOnRange(
            spans = styled,
            rangeStart = 0,
            rangeEnd = 7,
            clearTextColor = true,
            clearHighlightColor = true,
            textLength = text.length
        )
        assertEquals(null, cleared[0].textColorHex)
        assertEquals(null, cleared[0].highlightColorHex)
    }

    @Test
    fun keyboardShortcutsAndAutoCorrectRespectPasswords() {
        val textType = android.text.InputType.TYPE_CLASS_TEXT
        val passwordType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        val shortcuts = mapOf("sg" to "SG Group")

        val matches = com.example.keyboard.SuggestionEngine.suggest(
            language = WritingLanguage.SONINKE,
            textBeforeCursor = "sg",
            soninkeLocalDictionary = emptyList(),
            inputType = textType,
            customShortcuts = shortcuts
        )
        assertTrue(matches.any { it.isShortcut && it.text == "SG Group" })

        val autoShortcut = com.example.keyboard.SuggestionEngine.autoCorrectCandidate(
            language = WritingLanguage.ENGLISH,
            currentWord = "sg",
            soninkeLocalDictionary = emptyList(),
            customShortcuts = shortcuts,
            inputType = textType
        )
        assertEquals("SG Group", autoShortcut)

        val blockedOnPassword = com.example.keyboard.SuggestionEngine.autoCorrectCandidate(
            language = WritingLanguage.ENGLISH,
            currentWord = "sg",
            soninkeLocalDictionary = emptyList(),
            customShortcuts = shortcuts,
            inputType = passwordType
        )
        assertEquals(null, blockedOnPassword)

        // Conservative English typo fix
        val fixedTypo = com.example.keyboard.SuggestionEngine.autoCorrectCandidate(
            language = WritingLanguage.ENGLISH,
            currentWord = "helo",
            soninkeLocalDictionary = emptyList(),
            customShortcuts = emptyMap(),
            inputType = textType
        )
        assertEquals(null, fixedTypo) // edit distance 1 requires equal length
        val equalLenFix = com.example.keyboard.SuggestionEngine.autoCorrectCandidate(
            language = WritingLanguage.ENGLISH,
            currentWord = "morninx",
            soninkeLocalDictionary = emptyList(),
            customShortcuts = emptyMap(),
            inputType = textType
        )
        assertEquals("morning", equalLenFix)
    }

    @Test
    fun numberRowAndKeyboardHeightModesAreValid() {
        assertEquals(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"), KeyboardLayouts.numberRowKeys())
        assertTrue(com.example.models.KeyboardHeightMode.COMPACT.keyHeightDp < com.example.models.KeyboardHeightMode.NORMAL.keyHeightDp)
        assertTrue(com.example.models.KeyboardHeightMode.NORMAL.keyHeightDp < com.example.models.KeyboardHeightMode.TALL.keyHeightDp)
    }

    @Test
    fun unconfiguredAiProviderReturnsHonestPlaceholder() = kotlinx.coroutines.test.runTest {
        val provider = com.example.ai.UnconfiguredAiWritingProvider()
        assertFalse(provider.isLiveConfigured)
        val result = provider.execute(
            com.example.ai.AiRequest(
                task = com.example.ai.AiTask.TRANSLATE,
                sourceText = "Sooninke ŋa",
                sourceLanguage = WritingLanguage.SONINKE,
                targetLanguage = WritingLanguage.ENGLISH
            )
        ).getOrThrow()
        assertTrue(result.isPlaceholder)
        assertTrue(result.proposedText.contains("Placeholder Preview"))
        assertTrue(result.explanation.contains("Firebase AI Logic"))
    }

    @Test
    fun writingSystemsAndAdminPinHashBehaveCorrectly() {
        assertEquals(com.example.models.WritingSystem.LATIN, com.example.models.WritingSystem.fromCode(null))
        assertEquals(com.example.models.WritingSystem.AJAMI, com.example.models.WritingSystem.fromCode("ajami"))
        assertEquals(com.example.models.WritingSystem.NTI, com.example.models.WritingSystem.fromCode("nti"))
        assertTrue(com.example.models.WritingSystem.LATIN.isFullySupported)
        assertTrue(com.example.models.WritingSystem.AJAMI.isFullySupported)
        assertFalse(com.example.models.WritingSystem.NTI.isFullySupported)

        val h1 = com.example.settings.SettingsRepository.hashPin("1234")
        val h2 = com.example.settings.SettingsRepository.hashPin("1234")
        val h3 = com.example.settings.SettingsRepository.hashPin("4321")
        assertEquals(h1, h2)
        assertFalse(h1 == h3)
        assertEquals(64, h1.length)
    }
}

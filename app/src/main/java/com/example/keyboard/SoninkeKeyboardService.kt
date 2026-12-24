package com.example.keyboard

import android.content.ClipboardManager
import android.content.Context
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.InputMethodSubtype
import android.widget.FrameLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.SoninkeTextApp
import com.example.models.KeyboardHeightMode
import com.example.models.KeyboardThemeMode
import com.example.models.WritingLanguage
import com.example.settings.AppSettings
import com.example.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class SoninkeKeyboardService : InputMethodService(), KeyboardActionListener {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var viewBuilder: KeyboardViewBuilder
    private lateinit var settingsRepository: SettingsRepository

    private var container: FrameLayout? = null
    private var currentLanguage: WritingLanguage = WritingLanguage.SONINKE
    private var currentPage: KeyboardPage = KeyboardPage.LETTERS
    private var currentTheme: KeyboardThemeMode = KeyboardThemeMode.VIOLET_PINK
    private var heightMode: KeyboardHeightMode = KeyboardHeightMode.NORMAL
    private var showNumberRow: Boolean = false
    private var autoCorrectEnabled: Boolean = false
    private var customShortcuts: Map<String, String> = emptyMap()
    private var hapticEnabled: Boolean = true
    private var customSoninkeChars: List<String> = AppSettings.DEFAULT_SONINKE_SPECIAL_CHARS
    private var dataStoreDictionaryWords: List<String> = emptyList()
    private var roomDictionaryWords: List<String> = emptyList()

    private var isShifted: Boolean = false
    private var isCapsLocked: Boolean = false
    private var lastShiftTapMs: Long = 0L
    private var bottomInsetPx: Int = 0
    private var enterActionLabel: String = "↵"
    private var currentImeAction: Int = EditorInfo.IME_ACTION_NONE
    private var currentInputType: Int = InputType.TYPE_CLASS_TEXT
    private var isPasswordField: Boolean = false
    private var isVoiceAvailable: Boolean = false
    private var hasInitializedLanguageFromSettings: Boolean = false

    private val mergedSoninkeDictionary: List<String>
        get() = (roomDictionaryWords + dataStoreDictionaryWords).distinctBy { it.lowercase() }

    override fun onCreate() {
        super.onCreate()
        viewBuilder = KeyboardViewBuilder(this, this)
        isVoiceAvailable = VoiceInputBridge.isVoiceInputAvailable(this)
        val appContainer = (application as? SoninkeTextApp)?.container
        settingsRepository = appContainer?.settingsRepository ?: SettingsRepository(applicationContext)

        serviceScope.launch {
            settingsRepository.settingsFlow.collectLatest { settings ->
                currentTheme = settings.keyboardThemeMode
                heightMode = settings.keyboardHeightMode
                showNumberRow = settings.showNumberRow
                autoCorrectEnabled = settings.autoCorrectEnabled
                customShortcuts = settings.customShortcuts
                hapticEnabled = settings.hapticFeedbackEnabled
                customSoninkeChars = settings.customSoninkeCharacters
                dataStoreDictionaryWords = settings.soninkeDictionaryWords
                if (!hasInitializedLanguageFromSettings) {
                    currentLanguage = settings.keyboardLanguage
                    hasInitializedLanguageFromSettings = true
                }
                if (container != null) {
                    renderKeyboard()
                }
            }
        }

        // Keep Room Soninke Dictionary entries synced locally for IME suggestions
        appContainer?.dictionaryRepository?.soninkeWords?.let { wordsFlow ->
            serviceScope.launch {
                wordsFlow.collectLatest { words ->
                    roomDictionaryWords = words
                    if (container != null) {
                        refreshSuggestionsOnly()
                    }
                }
            }
        }
    }

    override fun onCreateInputView(): View {
        val frame = FrameLayout(this)
        ViewCompat.setOnApplyWindowInsetsListener(frame) { _, insets ->
            val navBar = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            if (navBar.bottom != bottomInsetPx) {
                bottomInsetPx = navBar.bottom
                renderKeyboard()
            }
            insets
        }
        container = frame
        renderKeyboard()
        return frame
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        isVoiceAvailable = VoiceInputBridge.isVoiceInputAvailable(this)
        applyEditorInfo(info)
        renderKeyboard()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(
            oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd
        )
        refreshSuggestionsOnly()
    }

    override fun onCurrentInputMethodSubtypeChanged(newSubtype: InputMethodSubtype?) {
        super.onCurrentInputMethodSubtypeChanged(newSubtype)
        val locale = newSubtype?.locale ?: return
        currentLanguage = when {
            locale.startsWith("snk", ignoreCase = true) -> WritingLanguage.SONINKE
            locale.startsWith("fr", ignoreCase = true) -> WritingLanguage.FRENCH
            locale.startsWith("es", ignoreCase = true) -> WritingLanguage.SPANISH
            locale.startsWith("ar", ignoreCase = true) -> WritingLanguage.ARABIC
            else -> WritingLanguage.ENGLISH
        }
        renderKeyboard()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        viewBuilder.dismissPopup()
        renderKeyboard()
    }

    override fun onDestroy() {
        viewBuilder.dismissPopup()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun applyEditorInfo(info: EditorInfo?) {
        if (info == null) return
        currentInputType = info.inputType
        isPasswordField = SuggestionEngine.isPasswordField(currentInputType)

        val inputClass = info.inputType and InputType.TYPE_MASK_CLASS
        currentPage = when (inputClass) {
            InputType.TYPE_CLASS_NUMBER,
            InputType.TYPE_CLASS_PHONE,
            InputType.TYPE_CLASS_DATETIME -> KeyboardPage.NUMBERS
            else -> KeyboardPage.LETTERS
        }

        val action = info.imeOptions and EditorInfo.IME_MASK_ACTION
        val noEnterAction = (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        currentImeAction = if (noEnterAction) EditorInfo.IME_ACTION_NONE else action

        enterActionLabel = when (currentImeAction) {
            EditorInfo.IME_ACTION_SEARCH -> "Search"
            EditorInfo.IME_ACTION_SEND -> "Send"
            EditorInfo.IME_ACTION_GO -> "Go"
            EditorInfo.IME_ACTION_NEXT -> "Next"
            EditorInfo.IME_ACTION_DONE -> "Done"
            else -> "↵"
        }

        // Disable auto-capitalization on password fields and RTL layouts
        if (!currentLanguage.isRtl && currentPage == KeyboardPage.LETTERS && !isPasswordField) {
            val capsMode = currentInputConnection?.getCursorCapsMode(info.inputType) ?: 0
            isShifted = capsMode != 0
            isCapsLocked = false
        } else {
            isShifted = false
            isCapsLocked = false
        }
    }

    private fun computeCurrentSuggestions(): List<WordSuggestion> {
        if (isPasswordField) return emptyList()
        val before = currentInputConnection?.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        return SuggestionEngine.suggest(
            language = currentLanguage,
            textBeforeCursor = before,
            soninkeLocalDictionary = mergedSoninkeDictionary,
            inputType = currentInputType,
            customShortcuts = customShortcuts
        )
    }

    private fun refreshSuggestionsOnly() {
        val suggestions = computeCurrentSuggestions()
        viewBuilder.updateSuggestions(
            suggestions = suggestions,
            isPasswordField = isPasswordField,
            language = currentLanguage,
            themeMode = currentTheme
        )
    }

    private fun renderKeyboard() {
        val frame = container ?: return
        val keyboardView = viewBuilder.buildRootView(
            language = currentLanguage,
            page = currentPage,
            isShifted = isShifted,
            isCapsLocked = isCapsLocked,
            themeMode = currentTheme,
            heightMode = heightMode,
            showNumberRow = showNumberRow,
            customSoninkeChars = customSoninkeChars,
            suggestions = computeCurrentSuggestions(),
            isPasswordField = isPasswordField,
            isVoiceAvailable = isVoiceAvailable,
            enterLabel = enterActionLabel,
            bottomInsetPx = bottomInsetPx
        )
        frame.removeAllViews()
        frame.addView(keyboardView)
    }

    override fun onCommitText(text: String) {
        val ic = currentInputConnection ?: return
        // Safe optional autocorrection / shortcut expansion on space (never on password fields)
        if (text == " " && autoCorrectEnabled && !isPasswordField) {
            val before = ic.getTextBeforeCursor(48, 0)?.toString().orEmpty()
            val word = SuggestionEngine.extractCurrentWord(before)
            val replacement = SuggestionEngine.autoCorrectCandidate(
                language = currentLanguage,
                currentWord = word,
                soninkeLocalDictionary = mergedSoninkeDictionary,
                customShortcuts = customShortcuts,
                inputType = currentInputType
            )
            if (replacement != null && word.isNotEmpty()) {
                ic.beginBatchEdit()
                try {
                    val codePoints = word.codePointCount(0, word.length)
                    ic.deleteSurroundingTextInCodePoints(codePoints, 0)
                    ic.commitText("$replacement ", 1)
                } finally {
                    ic.endBatchEdit()
                }
                refreshSuggestionsOnly()
                return
            }
        }

        ic.commitText(text, 1)
        if (isShifted && !isCapsLocked && text.any { it.isLetter() }) {
            isShifted = false
            renderKeyboard()
        } else {
            refreshSuggestionsOnly()
        }
    }

    override fun onSuggestionTapped(suggestion: WordSuggestion) {
        if (isPasswordField) return
        if (suggestion.isSaveAction) {
            serviceScope.launch {
                settingsRepository.addSoninkeDictionaryWord(suggestion.text)
            }
            return
        }
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        val prefix = suggestion.replacePrefix ?: if (before.isNotEmpty() && !before.last().isWhitespace()) {
            SuggestionEngine.extractCurrentWord(before)
        } else {
            ""
        }
        ic.beginBatchEdit()
        try {
            if (prefix.isNotEmpty()) {
                val codePoints = prefix.codePointCount(0, prefix.length)
                ic.deleteSurroundingTextInCodePoints(codePoints, 0)
            }
            ic.commitText("${suggestion.text} ", 1)
        } finally {
            ic.endBatchEdit()
        }
        refreshSuggestionsOnly()
    }

    override fun onReadClipboardPreview(): String? {
        if (isPasswordField) return null
        return try {
            val manager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            manager?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()
        } catch (_: Exception) {
            null
        }
    }

    override fun onVoiceInputPressed() {
        if (isPasswordField) return
        VoiceInputBridge.launch(this, currentLanguage) { recognized ->
            val ic = currentInputConnection ?: return@launch
            val before = ic.getTextBeforeCursor(1, 0)?.toString().orEmpty()
            val prefixSpace = if (before.isNotEmpty() && !before.last().isWhitespace()) " " else ""
            ic.commitText("$prefixSpace$recognized", 1)
            refreshSuggestionsOnly()
        }
    }

    override fun onDeleteBackward() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            val deleted = ic.deleteSurroundingTextInCodePoints(1, 0)
            if (!deleted) {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
            }
        }
        refreshSuggestionsOnly()
    }

    override fun onEnterPressed() {
        val ic = currentInputConnection ?: return
        if (currentImeAction != EditorInfo.IME_ACTION_NONE &&
            currentImeAction != EditorInfo.IME_ACTION_UNSPECIFIED
        ) {
            ic.performEditorAction(currentImeAction)
        } else {
            ic.commitText("\n", 1)
        }
        refreshSuggestionsOnly()
    }

    override fun onShiftToggle() {
        val now = System.currentTimeMillis()
        if (now - lastShiftTapMs < 320L && isShifted) {
            isCapsLocked = !isCapsLocked
            isShifted = isCapsLocked
        } else if (isCapsLocked) {
            isCapsLocked = false
            isShifted = false
        } else {
            isShifted = !isShifted
        }
        lastShiftTapMs = now
        renderKeyboard()
    }

    override fun onSwitchPage(page: KeyboardPage) {
        currentPage = page
        renderKeyboard()
    }

    override fun onCycleLanguage() {
        val all = WritingLanguage.entries
        val nextIndex = (all.indexOf(currentLanguage) + 1) % all.size
        currentLanguage = all[nextIndex]
        currentPage = KeyboardPage.LETTERS
        isShifted = false
        isCapsLocked = false
        serviceScope.launch {
            settingsRepository.setKeyboardLanguage(currentLanguage)
        }
        renderKeyboard()
    }

    override fun onSelectLanguage(language: WritingLanguage) {
        currentLanguage = language
        currentPage = KeyboardPage.LETTERS
        serviceScope.launch {
            settingsRepository.setKeyboardLanguage(language)
        }
        renderKeyboard()
    }

    override fun onOpenSystemPicker() {
        try {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showInputMethodPicker()
        } catch (_: Exception) {
            // Ignored on restricted contexts
        }
    }

    override fun onHapticTick() {
        if (!hapticEnabled) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(12L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(12L)
            }
        } catch (_: Exception) {
            // Safe fallback if device has no vibrator
        }
    }
}

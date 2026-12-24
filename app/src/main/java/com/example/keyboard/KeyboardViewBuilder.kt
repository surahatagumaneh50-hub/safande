package com.example.keyboard

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.models.KeyboardHeightMode
import com.example.models.KeyboardThemeMode
import com.example.models.WritingLanguage

data class KeyboardPalette(
    val bgStart: Int,
    val bgMid: Int,
    val bgEnd: Int,
    val toolbarBackground: Int,
    val keyBackground: Int,
    val keyPressed: Int,
    val specialKeyBackground: Int,
    val accentKeyBackground: Int,
    val keyText: Int,
    val hintText: Int,
    val mutedText: Int,
    val accentText: Int,
    val keyBorder: Int
)

object KeyboardPalettes {
    fun forTheme(mode: KeyboardThemeMode): KeyboardPalette {
        return when (mode) {
            KeyboardThemeMode.VIOLET_PINK -> KeyboardPalette(
                bgStart = Color.parseColor("#3B0764"),   // Deep Purple
                bgMid = Color.parseColor("#6D28D9"),     // Rich Violet
                bgEnd = Color.parseColor("#DB2777"),     // Vibrant Pink
                toolbarBackground = Color.parseColor("#4D1E0A3C"),
                keyBackground = Color.parseColor("#38FFFFFF"),
                keyPressed = Color.parseColor("#CCFF1493"),
                specialKeyBackground = Color.parseColor("#521F103F"),
                accentKeyBackground = Color.parseColor("#FF1493"),
                keyText = Color.WHITE,
                hintText = Color.parseColor("#CCFFFFFF"),
                mutedText = Color.parseColor("#E9D5FF"),
                accentText = Color.WHITE,
                keyBorder = Color.parseColor("#59FFFFFF")
            )
            KeyboardThemeMode.DARK_NAVY -> KeyboardPalette(
                bgStart = Color.parseColor("#0A101B"),
                bgMid = Color.parseColor("#101827"),
                bgEnd = Color.parseColor("#1E1432"),
                toolbarBackground = Color.parseColor("#0E1525"),
                keyBackground = Color.parseColor("#1B273D"),
                keyPressed = Color.parseColor("#FF1493"),
                specialKeyBackground = Color.parseColor("#141E30"),
                accentKeyBackground = Color.parseColor("#38BDF8"),
                keyText = Color.WHITE,
                hintText = Color.parseColor("#7DD3FC"),
                mutedText = Color.parseColor("#94A3B8"),
                accentText = Color.parseColor("#101827"),
                keyBorder = Color.parseColor("#3338BDF8")
            )
            KeyboardThemeMode.SKY_LIGHT -> KeyboardPalette(
                bgStart = Color.parseColor("#E0F2FE"),
                bgMid = Color.parseColor("#EBF5FF"),
                bgEnd = Color.parseColor("#FCE7F3"),
                toolbarBackground = Color.parseColor("#D5E9F8"),
                keyBackground = Color.WHITE,
                keyPressed = Color.parseColor("#38BDF8"),
                specialKeyBackground = Color.parseColor("#C7DEF0"),
                accentKeyBackground = Color.parseColor("#0284C7"),
                keyText = Color.parseColor("#101827"),
                hintText = Color.parseColor("#64748B"),
                mutedText = Color.parseColor("#475569"),
                accentText = Color.WHITE,
                keyBorder = Color.parseColor("#CBD5E1")
            )
            KeyboardThemeMode.PINK_ACCENT -> KeyboardPalette(
                bgStart = Color.parseColor("#101827"),
                bgMid = Color.parseColor("#2E1042"),
                bgEnd = Color.parseColor("#6B1043"),
                toolbarBackground = Color.parseColor("#801A0F28"),
                keyBackground = Color.parseColor("#36FFFFFF"),
                keyPressed = Color.parseColor("#FF1493"),
                specialKeyBackground = Color.parseColor("#551A0F28"),
                accentKeyBackground = Color.parseColor("#FF1493"),
                keyText = Color.WHITE,
                hintText = Color.parseColor("#E9D5FF"),
                mutedText = Color.parseColor("#CBD5E1"),
                accentText = Color.WHITE,
                keyBorder = Color.parseColor("#4DFFFFFF")
            )
        }
    }
}

interface KeyboardActionListener {
    fun onCommitText(text: String)
    fun onDeleteBackward()
    fun onEnterPressed()
    fun onShiftToggle()
    fun onSwitchPage(page: KeyboardPage)
    fun onCycleLanguage()
    fun onSelectLanguage(language: WritingLanguage)
    fun onSuggestionTapped(suggestion: WordSuggestion)
    fun onVoiceInputPressed()
    fun onOpenSystemPicker()
    fun onHapticTick()
    fun onReadClipboardPreview(): String?
}

class KeyboardViewBuilder(
    private val context: Context,
    private val listener: KeyboardActionListener
) {
    private val handler = Handler(Looper.getMainLooper())
    private var activePopup: PopupWindow? = null
    private var suggestionContainer: LinearLayout? = null

    private val latinTypeface: Typeface by lazy {
        try {
            ResourcesCompat.getFont(context, R.font.noto_sans) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }
    }

    private val arabicTypeface: Typeface by lazy {
        try {
            ResourcesCompat.getFont(context, R.font.noto_sans_arabic) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }
    }

    fun dismissPopup() {
        activePopup?.dismiss()
        activePopup = null
    }

    fun updateSuggestions(
        suggestions: List<WordSuggestion>,
        isPasswordField: Boolean,
        language: WritingLanguage,
        themeMode: KeyboardThemeMode
    ) {
        val bar = suggestionContainer ?: return
        val palette = KeyboardPalettes.forTheme(themeMode)
        populateSuggestionRow(bar, suggestions, isPasswordField, language, palette)
    }

    fun buildRootView(
        language: WritingLanguage,
        page: KeyboardPage,
        isShifted: Boolean,
        isCapsLocked: Boolean,
        themeMode: KeyboardThemeMode,
        heightMode: KeyboardHeightMode,
        showNumberRow: Boolean,
        customSoninkeChars: List<String>,
        suggestions: List<WordSuggestion>,
        isPasswordField: Boolean,
        isVoiceAvailable: Boolean,
        enterLabel: String,
        bottomInsetPx: Int
    ): View {
        dismissPopup()
        val palette = KeyboardPalettes.forTheme(themeMode)
        val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val keyHeightDp = if (isLandscape) (heightMode.keyHeightDp * 0.76f) else heightMode.keyHeightDp
        val rowMarginDp = if (isLandscape) 3f else 5f
        val keyFontSp = if (isLandscape) 15f else 19f

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(palette.bgStart, palette.bgMid, palette.bgEnd)
            )
            setPadding(dp(4f), dp(5f), dp(4f), dp(8f) + bottomInsetPx)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        // 1. Suggestion Bar above the keyboard (with privacy state on password fields)
        root.addView(
            buildSuggestionBar(
                suggestions = suggestions,
                isPasswordField = isPasswordField,
                language = language,
                page = page,
                isVoiceAvailable = isVoiceAvailable,
                palette = palette
            )
        )

        // 2. Quick Soninke / diacritics strip on letter page (hidden on passwords & emoji)
        if (page == KeyboardPage.LETTERS && !isPasswordField && language == WritingLanguage.SONINKE) {
            root.addView(buildQuickCharsStrip(language, customSoninkeChars, palette))
        }

        // 2b. Optional dedicated number row on letter page
        if (page == KeyboardPage.LETTERS && showNumberRow) {
            root.addView(buildNumberRow(language, palette, (keyHeightDp * 0.78f).coerceAtLeast(32f), rowMarginDp))
        }

        // 3. Main key rows
        when (page) {
            KeyboardPage.CLIPBOARD -> {
                root.addView(buildClipboardPanel(isPasswordField, palette, keyHeightDp))
            }
            KeyboardPage.EMOJI -> {
                root.addView(buildEmojiGrid(palette, keyHeightDp, rowMarginDp))
            }
            KeyboardPage.SPECIAL_CHARS -> {
                val chars = KeyboardLayouts.specialCharsPanel(language, customSoninkeChars)
                root.addView(
                    buildSpecialCharsGrid(
                        chars = chars,
                        language = language,
                        palette = palette,
                        keyHeightDp = keyHeightDp,
                        rowMarginDp = rowMarginDp
                    )
                )
            }
            KeyboardPage.LETTERS -> {
                val rows = KeyboardLayouts.letterRows(language)
                rows.forEachIndexed { rowIndex, keys ->
                    val row = createRow(rowMarginDp)
                    if (rowIndex == 1 && keys.size == 9) {
                        row.addView(spacer(0.4f))
                    }
                    if (rowIndex == 2 && !language.isRtl) {
                        val shiftLabel = when {
                            isCapsLocked -> "⇪"
                            else -> "⇧"
                        }
                        row.addView(
                            createSpecialKey(
                                label = shiftLabel,
                                palette = palette,
                                weight = 1.45f,
                                heightDp = keyHeightDp,
                                isActive = isShifted || isCapsLocked,
                                onClick = { listener.onShiftToggle() }
                            )
                        )
                    }

                    keys.forEachIndexed { keyIndex, raw ->
                        val display = if (!language.isRtl && (isShifted || isCapsLocked)) raw.uppercase() else raw
                        val digitHint = if (rowIndex == 0) KeyboardLayouts.topRowDigitHint(language, keyIndex) else null
                        row.addView(
                            createLetterKey(
                                label = display,
                                digitHint = digitHint,
                                language = language,
                                palette = palette,
                                weight = 1f,
                                heightDp = keyHeightDp,
                                fontSp = keyFontSp
                            )
                        )
                    }

                    if (rowIndex == 1 && keys.size == 9) {
                        row.addView(spacer(0.4f))
                    }
                    if (rowIndex == 2) {
                        row.addView(
                            createBackspaceKey(
                                palette = palette,
                                weight = if (language.isRtl) 1.5f else 1.45f,
                                heightDp = keyHeightDp
                            )
                        )
                    }
                    root.addView(row)
                }
            }
            KeyboardPage.NUMBERS, KeyboardPage.SYMBOLS -> {
                val rows = if (page == KeyboardPage.NUMBERS) {
                    KeyboardLayouts.numberRows(language)
                } else {
                    KeyboardLayouts.symbolRows(language)
                }
                rows.forEachIndexed { rowIndex, keys ->
                    val row = createRow(rowMarginDp)
                    if (rowIndex == 2) {
                        row.addView(
                            createSpecialKey(
                                label = if (page == KeyboardPage.NUMBERS) "#+=" else "123",
                                palette = palette,
                                weight = 1.45f,
                                heightDp = keyHeightDp,
                                onClick = {
                                    listener.onSwitchPage(
                                        if (page == KeyboardPage.NUMBERS) KeyboardPage.SYMBOLS else KeyboardPage.NUMBERS
                                    )
                                }
                            )
                        )
                    }
                    keys.forEach { sym ->
                        row.addView(
                            createLetterKey(
                                label = sym,
                                digitHint = null,
                                language = language,
                                palette = palette,
                                weight = 1f,
                                heightDp = keyHeightDp,
                                fontSp = keyFontSp - 1f
                            )
                        )
                    }
                    if (rowIndex == 2) {
                        row.addView(
                            createBackspaceKey(
                                palette = palette,
                                weight = 1.45f,
                                heightDp = keyHeightDp
                            )
                        )
                    }
                    root.addView(row)
                }
            }
        }

        // 4. Bottom action row: ?123/ABC, Emoji, Language Globe, Spacebar (language), Period, Enter
        root.addView(
            buildBottomRow(
                language = language,
                page = page,
                palette = palette,
                heightDp = keyHeightDp,
                enterLabel = enterLabel
            )
        )

        return root
    }

    private fun buildSuggestionBar(
        suggestions: List<WordSuggestion>,
        isPasswordField: Boolean,
        language: WritingLanguage,
        page: KeyboardPage,
        isVoiceAvailable: Boolean,
        palette: KeyboardPalette
    ): View {
        val bar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = roundedRect(palette.toolbarBackground, 12f, palette.keyBorder, 0.7f)
            setPadding(dp(4f), dp(3f), dp(4f), dp(3f))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(40f)
            ).apply {
                bottomMargin = dp(5f)
            }
        }

        // Language cycle chip
        val langChip = TextView(context).apply {
            text = "${language.shortBadge} ▾"
            setTextColor(palette.accentText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.create(latinTypeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            background = roundedRect(palette.accentKeyBackground, 9f)
            setPadding(dp(9f), dp(6f), dp(9f), dp(6f))
            setOnClickListener {
                listener.onHapticTick()
                listener.onCycleLanguage()
            }
            setOnLongClickListener {
                listener.onHapticTick()
                listener.onOpenSystemPicker()
                true
            }
        }
        bar.addView(
            langChip,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { rightMargin = dp(4f) }
        )

        // Word suggestions strip
        val suggestionsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
        }
        suggestionContainer = suggestionsRow
        populateSuggestionRow(suggestionsRow, suggestions, isPasswordField, language, palette)
        bar.addView(suggestionsRow)

        // Special characters toggle button
        val specialToggle = TextView(context).apply {
            text = if (page == KeyboardPage.SPECIAL_CHARS) "ABC" else "ŊƝ"
            setTextColor(if (page == KeyboardPage.SPECIAL_CHARS) palette.accentText else palette.keyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.create(latinTypeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            background = roundedRect(
                if (page == KeyboardPage.SPECIAL_CHARS) palette.accentKeyBackground else palette.specialKeyBackground,
                8f,
                palette.keyBorder,
                0.5f
            )
            setPadding(dp(8f), dp(6f), dp(8f), dp(6f))
            setOnClickListener {
                listener.onHapticTick()
                listener.onSwitchPage(
                    if (page == KeyboardPage.SPECIAL_CHARS) KeyboardPage.LETTERS else KeyboardPage.SPECIAL_CHARS
                )
            }
        }
        bar.addView(
            specialToggle,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { leftMargin = dp(4f) }
        )

        // Clipboard toggle button (hidden on password fields for privacy)
        if (!isPasswordField) {
            val clipBtn = TextView(context).apply {
                text = "📋"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                gravity = Gravity.CENTER
                background = roundedRect(
                    if (page == KeyboardPage.CLIPBOARD) palette.accentKeyBackground else palette.specialKeyBackground,
                    8f,
                    palette.keyBorder,
                    0.5f
                )
                setPadding(dp(7f), dp(4f), dp(7f), dp(4f))
                setOnClickListener {
                    listener.onHapticTick()
                    listener.onSwitchPage(
                        if (page == KeyboardPage.CLIPBOARD) KeyboardPage.LETTERS else KeyboardPage.CLIPBOARD
                    )
                }
            }
            bar.addView(
                clipBtn,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { leftMargin = dp(4f) }
            )
        }

        // Microphone button (where supported)
        if (isVoiceAvailable && !isPasswordField) {
            val micBtn = TextView(context).apply {
                text = "🎤"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                gravity = Gravity.CENTER
                background = keyDrawable(palette.specialKeyBackground, palette.keyPressed, palette.keyBorder, 8f)
                setPadding(dp(7f), dp(4f), dp(7f), dp(4f))
                setOnClickListener {
                    listener.onHapticTick()
                    listener.onVoiceInputPressed()
                }
            }
            bar.addView(
                micBtn,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { leftMargin = dp(4f) }
            )
        }

        return bar
    }

    private fun populateSuggestionRow(
        container: LinearLayout,
        suggestions: List<WordSuggestion>,
        isPasswordField: Boolean,
        language: WritingLanguage,
        palette: KeyboardPalette
    ) {
        container.removeAllViews()
        if (isPasswordField) {
            val lockLabel = TextView(context).apply {
                text = "🔒 Private input • suggestions off"
                setTextColor(palette.mutedText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
            }
            container.addView(lockLabel)
            return
        }

        if (suggestions.isEmpty()) {
            val hint = TextView(context).apply {
                text = if (language == WritingLanguage.SONINKE) {
                    "Add Soninke words in app"
                } else {
                    language.nativeName
                }
                setTextColor(palette.mutedText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
            }
            container.addView(hint)
            return
        }

        suggestions.forEachIndexed { index, suggestion ->
            if (index > 0) {
                val divider = View(context).apply {
                    setBackgroundColor(palette.keyBorder)
                    layoutParams = LinearLayout.LayoutParams(dp(0.8f), dp(18f))
                }
                container.addView(divider)
            }
            val item = TextView(context).apply {
                text = when {
                    suggestion.isSaveAction -> "+ ${suggestion.text}"
                    suggestion.isShortcut -> "⚡ ${suggestion.text}"
                    else -> suggestion.text
                }
                setTextColor(
                    when {
                        suggestion.isSaveAction -> palette.mutedText
                        suggestion.isShortcut -> palette.accentText
                        else -> palette.keyText
                    }
                )
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.create(
                    if (language.isRtl) arabicTypeface else latinTypeface,
                    if ((index == 0 && !suggestion.isSaveAction) || suggestion.isShortcut) Typeface.BOLD else Typeface.NORMAL
                )
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(dp(6f), dp(2f), dp(6f), dp(2f))
                background = if (suggestion.isShortcut) {
                    roundedRect(palette.accentKeyBackground, 8f)
                } else {
                    keyDrawable(Color.TRANSPARENT, palette.keyPressed, Color.TRANSPARENT, 8f)
                }
                setOnClickListener {
                    listener.onHapticTick()
                    listener.onSuggestionTapped(suggestion)
                }
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
            }
            container.addView(item)
        }
    }

    private fun buildQuickCharsStrip(
        language: WritingLanguage,
        customSoninkeChars: List<String>,
        palette: KeyboardPalette
    ): View {
        val scroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(5f)
            }
        }
        val strip = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        customSoninkeChars.forEach { ch ->
            val chip = TextView(context).apply {
                text = ch
                setTextColor(palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                typeface = if (language.isRtl) arabicTypeface else latinTypeface
                gravity = Gravity.CENTER
                minWidth = dp(34f)
                setPadding(dp(8f), dp(4f), dp(8f), dp(4f))
                background = keyDrawable(palette.keyBackground, palette.keyPressed, palette.keyBorder, 9f)
                setOnClickListener {
                    listener.onHapticTick()
                    listener.onCommitText(ch)
                }
            }
            strip.addView(
                chip,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { rightMargin = dp(4f) }
            )
        }
        scroll.addView(strip)
        return scroll
    }

    private fun buildEmojiGrid(
        palette: KeyboardPalette,
        keyHeightDp: Float,
        rowMarginDp: Float
    ): View {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        KeyboardLayouts.emojiRows().forEachIndexed { idx, rowEmojis ->
            val row = createRow(rowMarginDp)
            rowEmojis.forEach { emoji ->
                val btn = TextView(context).apply {
                    text = emoji
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
                    gravity = Gravity.CENTER
                    background = keyDrawable(palette.keyBackground, palette.keyPressed, palette.keyBorder, 10f)
                    setOnClickListener {
                        listener.onHapticTick()
                        listener.onCommitText(emoji)
                    }
                    layoutParams = LinearLayout.LayoutParams(0, dp(keyHeightDp), 1f).apply {
                        leftMargin = dp(2f)
                        rightMargin = dp(2f)
                    }
                }
                row.addView(btn)
            }
            if (idx == 3) {
                row.addView(createBackspaceKey(palette, 1.3f, keyHeightDp))
            }
            container.addView(row)
        }
        return container
    }

    private fun buildNumberRow(
        language: WritingLanguage,
        palette: KeyboardPalette,
        keyHeightDp: Float,
        rowMarginDp: Float
    ): View {
        val row = createRow(rowMarginDp)
        KeyboardLayouts.numberRowKeys().forEach { digit ->
            row.addView(
                createLetterKey(
                    label = digit,
                    digitHint = null,
                    language = language,
                    palette = palette,
                    weight = 1f,
                    heightDp = keyHeightDp,
                    fontSp = 16f
                )
            )
        }
        return row
    }

    private fun buildClipboardPanel(
        isPasswordField: Boolean,
        palette: KeyboardPalette,
        keyHeightDp: Float
    ): View {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8f), dp(12f), dp(8f), dp(12f))
            minimumHeight = dp(keyHeightDp * 3f)
            gravity = Gravity.CENTER
        }
        val title = TextView(context).apply {
            text = "Clipboard (Read-Only • Never Uploaded)"
            setTextColor(palette.mutedText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(8f))
        }
        container.addView(title)

        val clipText = if (isPasswordField) null else listener.onReadClipboardPreview()
        if (clipText.isNullOrBlank()) {
            val empty = TextView(context).apply {
                text = if (isPasswordField) "Clipboard disabled on private password fields." else "Clipboard is empty. Copy text anywhere to paste it here."
                setTextColor(palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                gravity = Gravity.CENTER
                setPadding(dp(12f), dp(12f), dp(12f), dp(12f))
            }
            container.addView(empty)
        } else {
            val chip = TextView(context).apply {
                text = clipText.take(180)
                setTextColor(palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                maxLines = 3
                ellipsize = android.text.TextUtils.TruncateAt.END
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                background = keyDrawable(palette.keyBackground, palette.keyPressed, palette.keyBorder, 12f)
                setPadding(dp(14f), dp(12f), dp(14f), dp(12f))
                setOnClickListener {
                    listener.onHapticTick()
                    listener.onCommitText(clipText)
                    listener.onSwitchPage(KeyboardPage.LETTERS)
                }
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            container.addView(chip)
        }
        return container
    }

    private fun buildSpecialCharsGrid(
        chars: List<String>,
        language: WritingLanguage,
        palette: KeyboardPalette,
        keyHeightDp: Float,
        rowMarginDp: Float
    ): View {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        val columns = 6
        chars.chunked(columns).forEach { chunk ->
            val row = createRow(rowMarginDp)
            chunk.forEach { ch ->
                row.addView(
                    createLetterKey(
                        label = ch,
                        digitHint = null,
                        language = language,
                        palette = palette,
                        weight = 1f,
                        heightDp = keyHeightDp,
                        fontSp = 19f
                    )
                )
            }
            repeat(columns - chunk.size) {
                row.addView(spacer(1f))
            }
            container.addView(row)
        }
        return container
    }

    private fun buildBottomRow(
        language: WritingLanguage,
        page: KeyboardPage,
        palette: KeyboardPalette,
        heightDp: Float,
        enterLabel: String
    ): View {
        val row = createRow(2f)
        val isLetters = page == KeyboardPage.LETTERS
        row.addView(
            createSpecialKey(
                label = if (isLetters) "?123" else "ABC",
                palette = palette,
                weight = 1.4f,
                heightDp = heightDp,
                onClick = {
                    listener.onSwitchPage(if (isLetters) KeyboardPage.NUMBERS else KeyboardPage.LETTERS)
                }
            )
        )
        // Emoji picker toggle button
        row.addView(
            createSpecialKey(
                label = if (page == KeyboardPage.EMOJI) "ABC" else "😊",
                palette = palette,
                weight = 1.05f,
                heightDp = heightDp,
                isActive = page == KeyboardPage.EMOJI,
                onClick = {
                    listener.onSwitchPage(if (page == KeyboardPage.EMOJI) KeyboardPage.LETTERS else KeyboardPage.EMOJI)
                }
            )
        )
        // Language switch globe key
        row.addView(
            createSpecialKey(
                label = "🌐",
                palette = palette,
                weight = 0.95f,
                heightDp = heightDp,
                onClick = { listener.onCycleLanguage() },
                onLongClick = { listener.onOpenSystemPicker() }
            )
        )
        // Spacebar showing active language name
        val space = TextView(context).apply {
            text = language.nativeName
            setTextColor(palette.keyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = if (language.isRtl) arabicTypeface else latinTypeface
            gravity = Gravity.CENTER
            background = keyDrawable(palette.keyBackground, palette.keyPressed, palette.keyBorder, 10f)
            setOnClickListener {
                listener.onHapticTick()
                listener.onCommitText(" ")
            }
            setOnLongClickListener {
                listener.onHapticTick()
                listener.onOpenSystemPicker()
                true
            }
        }
        row.addView(
            space,
            LinearLayout.LayoutParams(0, dp(heightDp), 3.3f).apply {
                leftMargin = dp(2f)
                rightMargin = dp(2f)
            }
        )
        row.addView(
            createLetterKey(
                label = if (language.isRtl) "،" else ".",
                digitHint = null,
                language = language,
                palette = palette,
                weight = 0.85f,
                heightDp = heightDp,
                fontSp = 19f
            )
        )
        row.addView(
            createAccentKey(
                label = enterLabel,
                palette = palette,
                weight = 1.55f,
                heightDp = heightDp,
                onClick = { listener.onEnterPressed() }
            )
        )
        return row
    }

    private fun createRow(bottomMarginDp: Float): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(bottomMarginDp)
            }
        }
    }

    private fun createLetterKey(
        label: String,
        digitHint: String?,
        language: WritingLanguage,
        palette: KeyboardPalette,
        weight: Float,
        heightDp: Float,
        fontSp: Float
    ): View {
        val alternates = KeyboardLayouts.longPressAlternatives(label, language, digitHint)
        val container = FrameLayout(context).apply {
            background = keyDrawable(palette.keyBackground, palette.keyPressed, palette.keyBorder, 10f)
            isClickable = true
            isFocusable = true
            setOnClickListener {
                listener.onHapticTick()
                listener.onCommitText(label)
            }
            if (alternates.isNotEmpty()) {
                setOnLongClickListener { anchor ->
                    listener.onHapticTick()
                    showAlternativesPopup(anchor, alternates, language, palette)
                    true
                }
            }
            layoutParams = LinearLayout.LayoutParams(0, dp(heightDp), weight).apply {
                leftMargin = dp(2f)
                rightMargin = dp(2f)
            }
        }

        val mainText = TextView(context).apply {
            text = label
            setTextColor(palette.keyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSp)
            typeface = if (language.isRtl) arabicTypeface else latinTypeface
            gravity = Gravity.CENTER
            includeFontPadding = false
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        container.addView(mainText)

        // Small superscript number displayed on top-row letter keys (1..0)
        if (digitHint != null) {
            val hintView = TextView(context).apply {
                text = digitHint
                setTextColor(palette.hintText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
                typeface = Typeface.create(latinTypeface, Typeface.BOLD)
                includeFontPadding = false
                setPadding(0, dp(2.5f), dp(4.5f), 0)
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP or Gravity.END
                )
            }
            container.addView(hintView)
        }

        return container
    }

    private fun createSpecialKey(
        label: String,
        palette: KeyboardPalette,
        weight: Float,
        heightDp: Float,
        isActive: Boolean = false,
        onClick: () -> Unit,
        onLongClick: (() -> Unit)? = null
    ): View {
        val view = TextView(context).apply {
            text = label
            setTextColor(if (isActive) palette.accentText else palette.keyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            typeface = Typeface.create(latinTypeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            background = keyDrawable(
                if (isActive) palette.accentKeyBackground else palette.specialKeyBackground,
                palette.keyPressed,
                palette.keyBorder,
                10f
            )
            setOnClickListener {
                listener.onHapticTick()
                onClick()
            }
            if (onLongClick != null) {
                setOnLongClickListener {
                    listener.onHapticTick()
                    onLongClick()
                    true
                }
            }
        }
        view.layoutParams = LinearLayout.LayoutParams(0, dp(heightDp), weight).apply {
            leftMargin = dp(2f)
            rightMargin = dp(2f)
        }
        return view
    }

    private fun createAccentKey(
        label: String,
        palette: KeyboardPalette,
        weight: Float,
        heightDp: Float,
        onClick: () -> Unit
    ): View {
        val view = TextView(context).apply {
            text = label
            setTextColor(palette.accentText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.create(latinTypeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            background = keyDrawable(palette.accentKeyBackground, palette.keyPressed, palette.keyBorder, 11f)
            setOnClickListener {
                listener.onHapticTick()
                onClick()
            }
        }
        view.layoutParams = LinearLayout.LayoutParams(0, dp(heightDp), weight).apply {
            leftMargin = dp(2f)
            rightMargin = dp(2f)
        }
        return view
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createBackspaceKey(
        palette: KeyboardPalette,
        weight: Float,
        heightDp: Float
    ): View {
        val repeatRunnable = object : Runnable {
            override fun run() {
                listener.onDeleteBackward()
                handler.postDelayed(this, 65L)
            }
        }

        val view = TextView(context).apply {
            text = "⌫"
            setTextColor(palette.keyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            gravity = Gravity.CENTER
            background = keyDrawable(palette.specialKeyBackground, palette.keyPressed, palette.keyBorder, 10f)
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        v.isPressed = true
                        listener.onHapticTick()
                        listener.onDeleteBackward()
                        handler.postDelayed(repeatRunnable, 420L)
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.isPressed = false
                        handler.removeCallbacks(repeatRunnable)
                        true
                    }
                    else -> false
                }
            }
        }
        view.layoutParams = LinearLayout.LayoutParams(0, dp(heightDp), weight).apply {
            leftMargin = dp(2f)
            rightMargin = dp(2f)
        }
        return view
    }

    private fun showAlternativesPopup(
        anchor: View,
        alternatives: List<String>,
        language: WritingLanguage,
        palette: KeyboardPalette
    ) {
        dismissPopup()
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            background = roundedRect(palette.bgStart, 12f, palette.accentKeyBackground, 1.5f)
            setPadding(dp(6f), dp(6f), dp(6f), dp(6f))
            elevation = dp(8f).toFloat()
        }
        val popup = PopupWindow(
            container,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true
        ).apply {
            isOutsideTouchable = true
            elevation = dp(8f).toFloat()
        }
        alternatives.forEach { alt ->
            val key = TextView(context).apply {
                text = alt
                setTextColor(palette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                typeface = if (language.isRtl) arabicTypeface else latinTypeface
                gravity = Gravity.CENTER
                minWidth = dp(40f)
                minHeight = dp(44f)
                setPadding(dp(10f), dp(6f), dp(10f), dp(6f))
                background = keyDrawable(palette.keyBackground, palette.keyPressed, palette.keyBorder, 8f)
                setOnClickListener {
                    listener.onHapticTick()
                    listener.onCommitText(alt)
                    popup.dismiss()
                }
            }
            container.addView(
                key,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { rightMargin = dp(4f) }
            )
        }
        activePopup = popup
        popup.setOnDismissListener { activePopup = null }
        container.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val xOffset = -((container.measuredWidth - anchor.width) / 2)
        val yOffset = -(anchor.height + container.measuredHeight + dp(6f))
        popup.showAsDropDown(anchor, xOffset, yOffset)
    }

    private fun spacer(weight: Float): View {
        return View(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, weight)
        }
    }

    private fun keyDrawable(
        normalColor: Int,
        pressedColor: Int,
        borderColor: Int,
        radiusDp: Float
    ): StateListDrawable {
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), roundedRect(pressedColor, radiusDp))
            addState(intArrayOf(), roundedRect(normalColor, radiusDp, borderColor, 0.8f))
        }
    }

    private fun roundedRect(
        fillColor: Int,
        radiusDp: Float,
        strokeColor: Int? = null,
        strokeWidthDp: Float = 0f
    ): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(fillColor)
            if (strokeColor != null && strokeWidthDp > 0f) {
                setStroke(dp(strokeWidthDp).coerceAtLeast(1), strokeColor)
            }
        }
    }

    private fun dp(value: Float): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            context.resources.displayMetrics
        ).toInt()
    }
}

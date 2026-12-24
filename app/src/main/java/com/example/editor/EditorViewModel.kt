package com.example.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AttachmentCodec
import com.example.data.AttachmentType
import com.example.data.DocumentAttachment
import com.example.data.FormatSpan
import com.example.data.RichTextCodec
import com.example.database.DocumentEntity
import com.example.database.DocumentVersionEntity
import com.example.models.DocumentFormat
import com.example.models.TextAlignMode
import com.example.models.WritingLanguage
import com.example.repository.DocumentRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class SaveStatus {
    SAVED,
    SAVING,
    UNSAVED,
    ERROR
}

enum class EditorFontFamilyChoice(val code: String, val label: String) {
    SANS("sans", "Noto Sans"),
    SERIF("serif", "Serif"),
    MONO("mono", "Monospace"),
    ARABIC("arabic", "Noto Arabic");

    companion object {
        fun fromCode(code: String?): EditorFontFamilyChoice =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SANS
    }
}

data class EditorSnapshot(
    val title: String,
    val content: TextFieldValue,
    val spans: List<FormatSpan>
)

data class EditorUiState(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val documentId: String = "",
    val title: String = "",
    val textValue: TextFieldValue = TextFieldValue(""),
    val spans: List<FormatSpan> = emptyList(),
    val language: WritingLanguage = WritingLanguage.SONINKE,
    val alignment: TextAlignMode = TextAlignMode.START,
    val fontSizeSp: Float = 17f,
    val fontFamily: EditorFontFamilyChoice = EditorFontFamilyChoice.SANS,
    val headerText: String = "",
    val footerText: String = "",
    val showPageNumbers: Boolean = true,
    val attachments: List<DocumentAttachment> = emptyList(),
    val format: DocumentFormat = DocumentFormat.RICH_TEXT,
    val folderId: String? = null,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val modifiedAt: Long = System.currentTimeMillis(),
    val saveStatus: SaveStatus = SaveStatus.SAVED,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val lastError: String? = null
)

class EditorViewModel(
    private val documentId: String,
    private val repository: DocumentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState(documentId = documentId))
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    val versions: StateFlow<List<DocumentVersionEntity>> = repository.observeVersions(documentId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()
    private var autoSaveJob: Job? = null
    private var lastLoaded = false
    private var autoSaveEnabled: Boolean = true
    private var autoSaveDelayMs: Long = 2000L

    init {
        loadDocument()
    }

    fun configureAutoSave(enabled: Boolean, delaySeconds: Int) {
        autoSaveEnabled = enabled
        autoSaveDelayMs = (delaySeconds.coerceIn(1, 10) * 1000L)
    }

    private fun loadDocument() {
        viewModelScope.launch {
            val doc = repository.getDocumentById(documentId)
            if (doc == null) {
                _uiState.update { it.copy(isLoading = false, notFound = true) }
                return@launch
            }
            val decodedSpans = RichTextCodec.decodeSpans(doc.richSpansJson, doc.content.length)
            val decodedAttachments = AttachmentCodec.decode(doc.attachmentsJson)
            lastLoaded = true
            _uiState.value = EditorUiState(
                isLoading = false,
                notFound = false,
                documentId = doc.id,
                title = doc.title,
                textValue = TextFieldValue(doc.content, TextRange(doc.content.length)),
                spans = decodedSpans,
                language = WritingLanguage.fromCode(doc.languageCode),
                alignment = TextAlignMode.fromCode(doc.textAlignment),
                fontSizeSp = doc.fontSizeSp.coerceIn(12f, 32f),
                fontFamily = EditorFontFamilyChoice.fromCode(doc.fontFamily),
                headerText = doc.headerText,
                footerText = doc.footerText,
                showPageNumbers = doc.showPageNumbers,
                attachments = decodedAttachments,
                format = DocumentFormat.fromCode(doc.formatCode),
                folderId = doc.folderId,
                isFavorite = doc.isFavorite,
                createdAt = doc.createdAt,
                modifiedAt = doc.modifiedAt,
                saveStatus = SaveStatus.SAVED,
                canUndo = false,
                canRedo = false
            )
        }
    }

    private fun pushUndoSnapshot(state: EditorUiState) {
        val snap = EditorSnapshot(state.title, state.textValue, state.spans)
        val top = undoStack.lastOrNull()
        if (top != null && top.content.text == snap.content.text && top.title == snap.title && top.spans == snap.spans) {
            return
        }
        undoStack.addLast(snap)
        while (undoStack.size > 60) undoStack.removeFirst()
        redoStack.clear()
    }

    fun onTitleChanged(newTitle: String) {
        val current = _uiState.value
        if (newTitle == current.title) return
        pushUndoSnapshot(current)
        _uiState.update {
            it.copy(
                title = newTitle,
                saveStatus = SaveStatus.UNSAVED,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        scheduleAutoSave()
    }

    fun onTextValueChanged(newValue: TextFieldValue) {
        val current = _uiState.value
        val textChanged = newValue.text != current.textValue.text
        if (textChanged) {
            pushUndoSnapshot(current)
            val adjustedSpans = RichTextCodec.adjustSpansForTextChange(
                spans = current.spans,
                oldText = current.textValue.text,
                newText = newValue.text
            )
            _uiState.update {
                it.copy(
                    textValue = newValue,
                    spans = adjustedSpans,
                    saveStatus = SaveStatus.UNSAVED,
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty()
                )
            }
            scheduleAutoSave()
        } else {
            _uiState.update { it.copy(textValue = newValue) }
        }
    }

    fun insertAtCursor(insertText: String) {
        val current = _uiState.value
        val text = current.textValue.text
        val start = current.textValue.selection.min.coerceIn(0, text.length)
        val end = current.textValue.selection.max.coerceIn(0, text.length)
        val updated = text.substring(0, start) + insertText + text.substring(end)
        val newCursor = start + insertText.length
        onTextValueChanged(TextFieldValue(updated, TextRange(newCursor)))
    }

    fun insertTable(rows: Int, cols: Int) {
        val safeRows = rows.coerceIn(1, 10)
        val safeCols = cols.coerceIn(1, 6)
        val sb = StringBuilder("\n")
        val header = (1..safeCols).joinToString(" | ") { "Col $it" }
        val sep = (1..safeCols).joinToString(" | ") { "---" }
        sb.append("| ").append(header).append(" |\n")
        sb.append("| ").append(sep).append(" |\n")
        repeat(safeRows) { r ->
            val cells = (1..safeCols).joinToString(" | ") { "R${r + 1}C$it" }
            sb.append("| ").append(cells).append(" |\n")
        }
        insertAtCursor(sb.toString())
    }

    fun replaceCurrentMatch(start: Int, end: Int, replacement: String) {
        val current = _uiState.value
        val text = current.textValue.text
        if (start < 0 || end > text.length || start >= end) return
        val updated = text.substring(0, start) + replacement + text.substring(end)
        onTextValueChanged(TextFieldValue(updated, TextRange(start + replacement.length)))
    }

    fun replaceAll(query: String, replacement: String): Int {
        if (query.isEmpty()) return 0
        val current = _uiState.value
        val text = current.textValue.text
        var count = 0
        val regex = Regex(Regex.escape(query), RegexOption.IGNORE_CASE)
        val updated = regex.replace(text) {
            count++
            replacement
        }
        if (count > 0) {
            onTextValueChanged(TextFieldValue(updated, TextRange(updated.length)))
        }
        return count
    }

    fun toggleFormatting(
        bold: Boolean = false,
        italic: Boolean = false,
        underline: Boolean = false,
        strikethrough: Boolean = false,
        textColorHex: String? = null,
        clearTextColor: Boolean = false,
        highlightColorHex: String? = null,
        clearHighlightColor: Boolean = false
    ) {
        val current = _uiState.value
        val sel = current.textValue.selection
        if (sel.collapsed) return
        pushUndoSnapshot(current)
        val nextSpans = RichTextCodec.toggleStyleOnRange(
            spans = current.spans,
            rangeStart = sel.start,
            rangeEnd = sel.end,
            toggleBold = bold,
            toggleItalic = italic,
            toggleUnderline = underline,
            toggleStrikethrough = strikethrough,
            setTextColorHex = textColorHex,
            clearTextColor = clearTextColor,
            setHighlightColorHex = highlightColorHex,
            clearHighlightColor = clearHighlightColor,
            textLength = current.textValue.text.length
        )
        _uiState.update {
            it.copy(
                spans = nextSpans,
                format = DocumentFormat.RICH_TEXT,
                saveStatus = SaveStatus.UNSAVED,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        scheduleAutoSave()
    }

    fun toggleBulletList() = applyListPrefix(numbered = false)
    fun toggleNumberedList() = applyListPrefix(numbered = true)

    private fun applyListPrefix(numbered: Boolean) {
        val current = _uiState.value
        val text = current.textValue.text
        val cursor = current.textValue.selection.start.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let {
            if (it == -1 || cursor == 0) 0 else it + 1
        }
        val prefix = if (numbered) {
            val prevText = text.substring(0, lineStart).trimEnd('\n')
            val lastLine = prevText.substringAfterLast('\n')
            val prevNum = Regex("^(\\d+)\\.\\s").find(lastLine)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            "${prevNum + 1}. "
        } else {
            "• "
        }
        val needsNewline = cursor > lineStart && text.substring(lineStart, cursor).isNotBlank()
        insertAtCursor(if (needsNewline) "\n$prefix" else prefix)
    }

    fun selectAll() {
        val text = _uiState.value.textValue.text
        _uiState.update { it.copy(textValue = it.textValue.copy(selection = TextRange(0, text.length))) }
    }

    fun selectRange(start: Int, end: Int) {
        val len = _uiState.value.textValue.text.length
        _uiState.update {
            it.copy(textValue = it.textValue.copy(selection = TextRange(start.coerceIn(0, len), end.coerceIn(0, len))))
        }
    }

    fun selectedOrFullText(): String {
        val tv = _uiState.value.textValue
        return if (!tv.selection.collapsed) {
            tv.text.substring(tv.selection.min, tv.selection.max)
        } else {
            tv.text
        }
    }

    fun applyAiText(newText: String, replaceTitleOnly: Boolean = false) {
        if (replaceTitleOnly) {
            onTitleChanged(newText)
            return
        }
        val tv = _uiState.value.textValue
        if (!tv.selection.collapsed) {
            insertAtCursor(newText)
        } else {
            onTextValueChanged(TextFieldValue(newText, TextRange(newText.length)))
        }
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        val current = _uiState.value
        redoStack.addLast(EditorSnapshot(current.title, current.textValue, current.spans))
        _uiState.update {
            it.copy(
                title = prev.title,
                textValue = prev.content,
                spans = prev.spans,
                saveStatus = SaveStatus.UNSAVED,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        scheduleAutoSave()
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        val current = _uiState.value
        undoStack.addLast(EditorSnapshot(current.title, current.textValue, current.spans))
        _uiState.update {
            it.copy(
                title = next.title,
                textValue = next.content,
                spans = next.spans,
                saveStatus = SaveStatus.UNSAVED,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        scheduleAutoSave()
    }

    fun setLanguage(language: WritingLanguage) {
        _uiState.update {
            it.copy(
                language = language,
                fontFamily = if (language.isRtl) EditorFontFamilyChoice.ARABIC else it.fontFamily,
                alignment = if (language.isRtl) TextAlignMode.START else it.alignment,
                saveStatus = SaveStatus.UNSAVED
            )
        }
        scheduleAutoSave()
    }

    fun setAlignment(alignment: TextAlignMode) {
        _uiState.update { it.copy(alignment = alignment, saveStatus = SaveStatus.UNSAVED) }
        scheduleAutoSave()
    }

    fun setFontSize(sizeSp: Float) {
        _uiState.update { it.copy(fontSizeSp = sizeSp.coerceIn(12f, 32f), saveStatus = SaveStatus.UNSAVED) }
        scheduleAutoSave()
    }

    fun setFontFamily(family: EditorFontFamilyChoice) {
        _uiState.update { it.copy(fontFamily = family, saveStatus = SaveStatus.UNSAVED) }
        scheduleAutoSave()
    }

    fun setPageChrome(header: String, footer: String, showPageNumbers: Boolean) {
        _uiState.update {
            it.copy(
                headerText = header,
                footerText = footer,
                showPageNumbers = showPageNumbers,
                saveStatus = SaveStatus.UNSAVED
            )
        }
        saveNow()
    }

    fun addAttachment(type: AttachmentType, path: String, label: String) {
        val attachment = DocumentAttachment(
            id = UUID.randomUUID().toString(),
            type = type,
            path = path,
            label = label
        )
        _uiState.update {
            it.copy(attachments = it.attachments + attachment, saveStatus = SaveStatus.UNSAVED)
        }
        saveNow()
    }

    fun removeAttachment(id: String) {
        _uiState.update {
            it.copy(attachments = it.attachments.filterNot { a -> a.id == id }, saveStatus = SaveStatus.UNSAVED)
        }
        saveNow()
    }

    fun toggleFavorite() {
        _uiState.update { it.copy(isFavorite = !it.isFavorite, saveStatus = SaveStatus.UNSAVED) }
        saveNow()
    }

    fun saveVersionSnapshot(label: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val res = repository.saveVersionSnapshot(toDocumentEntity(), label)
            onDone(res.isSuccess)
        }
    }

    fun restoreVersion(version: DocumentVersionEntity) {
        // Save current state as a safety snapshot before restoring
        val currentEntity = toDocumentEntity()
        viewModelScope.launch {
            repository.saveVersionSnapshot(currentEntity, "Before restore")
            val decodedSpans = RichTextCodec.decodeSpans(version.richSpansJson, version.content.length)
            _uiState.update {
                it.copy(
                    title = version.title,
                    textValue = TextFieldValue(version.content, TextRange(version.content.length)),
                    spans = decodedSpans,
                    saveStatus = SaveStatus.UNSAVED
                )
            }
            persistState()
        }
    }

    fun deleteVersion(versionId: String) {
        viewModelScope.launch {
            repository.deleteVersionSnapshot(versionId)
        }
    }

    fun toDocumentEntity(): DocumentEntity {
        val s = _uiState.value
        return DocumentEntity(
            id = s.documentId,
            title = s.title,
            content = s.textValue.text,
            richSpansJson = RichTextCodec.encodeSpans(s.spans),
            languageCode = s.language.code,
            createdAt = s.createdAt,
            modifiedAt = System.currentTimeMillis(),
            folderId = s.folderId,
            formatCode = s.format.code,
            textAlignment = s.alignment.code,
            fontSizeSp = s.fontSizeSp,
            isFavorite = s.isFavorite,
            isDeleted = false,
            deletedAt = null,
            fontFamily = s.fontFamily.code,
            headerText = s.headerText,
            footerText = s.footerText,
            showPageNumbers = s.showPageNumbers,
            attachmentsJson = AttachmentCodec.encode(s.attachments)
        )
    }

    private fun scheduleAutoSave() {
        if (!autoSaveEnabled || !lastLoaded) return
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(autoSaveDelayMs)
            persistState()
        }
    }

    fun saveNow() {
        if (!lastLoaded) return
        autoSaveJob?.cancel()
        viewModelScope.launch { persistState() }
    }

    private suspend fun persistState() {
        _uiState.update { it.copy(saveStatus = SaveStatus.SAVING) }
        val entity = toDocumentEntity()
        repository.saveDocument(entity)
            .onSuccess {
                _uiState.update {
                    it.copy(
                        saveStatus = SaveStatus.SAVED,
                        modifiedAt = entity.modifiedAt,
                        lastError = null
                    )
                }
            }
            .onFailure { err ->
                _uiState.update {
                    it.copy(
                        saveStatus = SaveStatus.ERROR,
                        lastError = err.message ?: "Failed to save"
                    )
                }
            }
    }

    override fun onCleared() {
        autoSaveJob?.cancel()
        super.onCleared()
    }

    class Factory(
        private val documentId: String,
        private val repository: DocumentRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EditorViewModel(documentId, repository) as T
        }
    }
}

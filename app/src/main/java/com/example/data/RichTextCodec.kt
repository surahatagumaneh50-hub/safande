package com.example.data

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.example.database.DocumentEntity
import com.example.database.FolderEntity
import org.json.JSONArray
import org.json.JSONObject

data class FormatSpan(
    val start: Int,
    val end: Int,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val textColorHex: String? = null,
    val highlightColorHex: String? = null
) {
    val isEmpty: Boolean
        get() = (!bold && !italic && !underline && !strikethrough &&
            textColorHex.isNullOrBlank() && highlightColorHex.isNullOrBlank()) || end <= start
}

object RichTextCodec {
    fun encodeSpans(spans: List<FormatSpan>): String {
        val array = JSONArray()
        spans.filter { !it.isEmpty }.forEach { span ->
            val obj = JSONObject()
            obj.put("s", span.start)
            obj.put("e", span.end)
            if (span.bold) obj.put("b", true)
            if (span.italic) obj.put("i", true)
            if (span.underline) obj.put("u", true)
            if (span.strikethrough) obj.put("x", true)
            if (!span.textColorHex.isNullOrBlank()) obj.put("c", span.textColorHex)
            if (!span.highlightColorHex.isNullOrBlank()) obj.put("h", span.highlightColorHex)
            array.put(obj)
        }
        return array.toString()
    }

    fun decodeSpans(json: String?, maxLength: Int = Int.MAX_VALUE): List<FormatSpan> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            buildList {
                for (index in 0 until array.length()) {
                    val obj = array.optJSONObject(index) ?: continue
                    val start = obj.optInt("s", 0).coerceIn(0, maxLength)
                    val end = obj.optInt("e", 0).coerceIn(0, maxLength)
                    val span = FormatSpan(
                        start = start,
                        end = end,
                        bold = obj.optBoolean("b", false),
                        italic = obj.optBoolean("i", false),
                        underline = obj.optBoolean("u", false),
                        strikethrough = obj.optBoolean("x", false),
                        textColorHex = obj.optString("c").takeIf { it.isNotBlank() },
                        highlightColorHex = obj.optString("h").takeIf { it.isNotBlank() }
                    )
                    if (!span.isEmpty) add(span)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun parseColorOrNull(hex: String?): Color? {
        if (hex.isNullOrBlank()) return null
        return try {
            Color(android.graphics.Color.parseColor(hex))
        } catch (_: Exception) {
            null
        }
    }

    fun toAnnotatedString(text: String, spans: List<FormatSpan>): AnnotatedString {
        val builder = AnnotatedString.Builder(text)
        val length = text.length
        spans.forEach { span ->
            val start = span.start.coerceIn(0, length)
            val end = span.end.coerceIn(0, length)
            if (end > start) {
                val decoration = when {
                    span.underline && span.strikethrough -> TextDecoration.combine(
                        listOf(TextDecoration.Underline, TextDecoration.LineThrough)
                    )
                    span.underline -> TextDecoration.Underline
                    span.strikethrough -> TextDecoration.LineThrough
                    else -> null
                }
                val style = SpanStyle(
                    fontWeight = if (span.bold) FontWeight.Bold else null,
                    fontStyle = if (span.italic) FontStyle.Italic else null,
                    textDecoration = decoration,
                    color = parseColorOrNull(span.textColorHex) ?: Color.Unspecified,
                    background = parseColorOrNull(span.highlightColorHex) ?: Color.Unspecified
                )
                builder.addStyle(style, start, end)
            }
        }
        return builder.toAnnotatedString()
    }

    fun adjustSpansForTextChange(
        spans: List<FormatSpan>,
        oldText: String,
        newText: String
    ): List<FormatSpan> {
        if (oldText == newText || spans.isEmpty()) return spans
        var prefix = 0
        val minLen = minOf(oldText.length, newText.length)
        while (prefix < minLen && oldText[prefix] == newText[prefix]) {
            prefix++
        }
        var oldSuffix = oldText.length
        var newSuffix = newText.length
        while (oldSuffix > prefix && newSuffix > prefix &&
            oldText[oldSuffix - 1] == newText[newSuffix - 1]
        ) {
            oldSuffix--
            newSuffix--
        }
        val delta = newSuffix - oldSuffix
        val newLength = newText.length

        return spans.mapNotNull { span ->
            val newStart = when {
                span.start <= prefix -> span.start
                span.start >= oldSuffix -> span.start + delta
                else -> prefix
            }.coerceIn(0, newLength)

            val newEnd = when {
                span.end <= prefix -> span.end
                span.end >= oldSuffix -> span.end + delta
                else -> newSuffix
            }.coerceIn(0, newLength)

            if (newEnd > newStart) span.copy(start = newStart, end = newEnd) else null
        }
    }

    fun toggleStyleOnRange(
        spans: List<FormatSpan>,
        rangeStart: Int,
        rangeEnd: Int,
        toggleBold: Boolean = false,
        toggleItalic: Boolean = false,
        toggleUnderline: Boolean = false,
        toggleStrikethrough: Boolean = false,
        setTextColorHex: String? = null,
        clearTextColor: Boolean = false,
        setHighlightColorHex: String? = null,
        clearHighlightColor: Boolean = false,
        textLength: Int
    ): List<FormatSpan> {
        val start = minOf(rangeStart, rangeEnd).coerceIn(0, textLength)
        val end = maxOf(rangeStart, rangeEnd).coerceIn(0, textLength)
        if (end <= start) return spans

        val boundaries = sortedSetOf(start, end)
        spans.forEach {
            if (it.start in 0..textLength) boundaries.add(it.start)
            if (it.end in 0..textLength) boundaries.add(it.end)
        }
        val points = boundaries.toList()
        val selectedSegments = points.zipWithNext().filter { (a, b) -> a >= start && b <= end }

        fun isFullyActive(predicate: (FormatSpan) -> Boolean): Boolean {
            if (selectedSegments.isEmpty()) return false
            return selectedSegments.all { (a, b) ->
                spans.any { predicate(it) && it.start <= a && it.end >= b }
            }
        }

        val setBold = if (toggleBold) !isFullyActive { it.bold } else null
        val setItalic = if (toggleItalic) !isFullyActive { it.italic } else null
        val setUnderline = if (toggleUnderline) !isFullyActive { it.underline } else null
        val setStrike = if (toggleStrikethrough) !isFullyActive { it.strikethrough } else null

        val result = mutableListOf<FormatSpan>()
        for ((a, b) in points.zipWithNext()) {
            if (b <= a) continue
            val covering = spans.filter { it.start <= a && it.end >= b }
            var bold = covering.any { it.bold }
            var italic = covering.any { it.italic }
            var underline = covering.any { it.underline }
            var strike = covering.any { it.strikethrough }
            var textColor = covering.lastOrNull { !it.textColorHex.isNullOrBlank() }?.textColorHex
            var highlight = covering.lastOrNull { !it.highlightColorHex.isNullOrBlank() }?.highlightColorHex

            if (a >= start && b <= end) {
                if (setBold != null) bold = setBold
                if (setItalic != null) italic = setItalic
                if (setUnderline != null) underline = setUnderline
                if (setStrike != null) strike = setStrike
                if (clearTextColor) textColor = null else if (setTextColorHex != null) textColor = setTextColorHex
                if (clearHighlightColor) highlight = null else if (setHighlightColorHex != null) highlight = setHighlightColorHex
            }

            val candidate = FormatSpan(a, b, bold, italic, underline, strike, textColor, highlight)
            if (!candidate.isEmpty) {
                val prev = result.lastOrNull()
                if (prev != null &&
                    prev.end == candidate.start &&
                    prev.bold == candidate.bold &&
                    prev.italic == candidate.italic &&
                    prev.underline == candidate.underline &&
                    prev.strikethrough == candidate.strikethrough &&
                    prev.textColorHex == candidate.textColorHex &&
                    prev.highlightColorHex == candidate.highlightColorHex
                ) {
                    result[result.lastIndex] = prev.copy(end = candidate.end)
                } else {
                    result.add(candidate)
                }
            }
        }
        return result
    }
}

enum class AttachmentType(val code: String) {
    IMAGE("image"),
    AUDIO("audio");

    companion object {
        fun fromCode(code: String): AttachmentType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: IMAGE
    }
}

data class DocumentAttachment(
    val id: String,
    val type: AttachmentType,
    val path: String,
    val label: String,
    val createdAt: Long = System.currentTimeMillis()
)

object AttachmentCodec {
    fun encode(items: List<DocumentAttachment>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("t", item.type.code)
                    .put("p", item.path)
                    .put("l", item.label)
                    .put("ts", item.createdAt)
            )
        }
        return arr.toString()
    }

    fun decode(json: String?): List<DocumentAttachment> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val path = obj.optString("p").takeIf { it.isNotBlank() } ?: continue
                    add(
                        DocumentAttachment(
                            id = id,
                            type = AttachmentType.fromCode(obj.optString("t", "image")),
                            path = path,
                            label = obj.optString("l", "Attachment"),
                            createdAt = obj.optLong("ts", System.currentTimeMillis())
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

data class BackupBundle(
    val folders: List<FolderEntity>,
    val documents: List<DocumentEntity>
)

object DocumentBackupSerializer {
    private const val BACKUP_VERSION = 2

    fun serialize(folders: List<FolderEntity>, documents: List<DocumentEntity>): String {
        val root = JSONObject()
        root.put("app", "SONINKE TEXT")
        root.put("developer", "SG Group")
        root.put("version", BACKUP_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        val foldersArray = JSONArray()
        folders.forEach { folder ->
            foldersArray.put(
                JSONObject()
                    .put("id", folder.id)
                    .put("name", folder.name)
                    .put("createdAt", folder.createdAt)
                    .put("colorIndex", folder.colorIndex)
            )
        }
        root.put("folders", foldersArray)

        val docsArray = JSONArray()
        documents.forEach { doc ->
            docsArray.put(
                JSONObject()
                    .put("id", doc.id)
                    .put("title", doc.title)
                    .put("content", doc.content)
                    .put("richSpansJson", doc.richSpansJson)
                    .put("languageCode", doc.languageCode)
                    .put("createdAt", doc.createdAt)
                    .put("modifiedAt", doc.modifiedAt)
                    .put("folderId", doc.folderId ?: JSONObject.NULL)
                    .put("formatCode", doc.formatCode)
                    .put("textAlignment", doc.textAlignment)
                    .put("fontSizeSp", doc.fontSizeSp.toDouble())
                    .put("isFavorite", doc.isFavorite)
                    .put("isDeleted", doc.isDeleted)
                    .put("deletedAt", doc.deletedAt ?: JSONObject.NULL)
                    .put("fontFamily", doc.fontFamily)
                    .put("headerText", doc.headerText)
                    .put("footerText", doc.footerText)
                    .put("showPageNumbers", doc.showPageNumbers)
                    .put("attachmentsJson", doc.attachmentsJson)
            )
        }
        root.put("documents", docsArray)
        return root.toString(2)
    }

    fun deserialize(jsonString: String): Result<BackupBundle> = runCatching {
        val root = JSONObject(jsonString)
        val folders = mutableListOf<FolderEntity>()
        val foldersArray = root.optJSONArray("folders") ?: JSONArray()
        for (i in 0 until foldersArray.length()) {
            val obj = foldersArray.getJSONObject(i)
            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
            val name = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
            folders.add(
                FolderEntity(
                    id = id,
                    name = name,
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    colorIndex = obj.optInt("colorIndex", 0)
                )
            )
        }

        val documents = mutableListOf<DocumentEntity>()
        val docsArray = root.optJSONArray("documents") ?: JSONArray()
        for (i in 0 until docsArray.length()) {
            val obj = docsArray.getJSONObject(i)
            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
            val now = System.currentTimeMillis()
            documents.add(
                DocumentEntity(
                    id = id,
                    title = obj.optString("title", ""),
                    content = obj.optString("content", ""),
                    richSpansJson = obj.optString("richSpansJson", "[]"),
                    languageCode = obj.optString("languageCode", "snk"),
                    createdAt = obj.optLong("createdAt", now),
                    modifiedAt = obj.optLong("modifiedAt", now),
                    folderId = if (obj.isNull("folderId")) null else obj.optString("folderId").takeIf { it.isNotBlank() },
                    formatCode = obj.optString("formatCode", "rich"),
                    textAlignment = obj.optString("textAlignment", "start"),
                    fontSizeSp = obj.optDouble("fontSizeSp", 17.0).toFloat().coerceIn(12f, 32f),
                    isFavorite = obj.optBoolean("isFavorite", false),
                    isDeleted = obj.optBoolean("isDeleted", false),
                    deletedAt = if (obj.isNull("deletedAt")) null else obj.optLong("deletedAt"),
                    fontFamily = obj.optString("fontFamily", "sans"),
                    headerText = obj.optString("headerText", ""),
                    footerText = obj.optString("footerText", ""),
                    showPageNumbers = obj.optBoolean("showPageNumbers", true),
                    attachmentsJson = obj.optString("attachmentsJson", "[]")
                )
            )
        }
        BackupBundle(folders = folders, documents = documents)
    }
}

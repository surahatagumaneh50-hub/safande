package com.example.utilities

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TextUtilities {
    private val whitespaceRegex = Regex("\\s+")

    fun countWords(text: String): Int {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return 0
        return trimmed.split(whitespaceRegex).count { it.isNotEmpty() }
    }

    fun countCharacters(text: String): Int = text.length

    fun formatTimestamp(timestampMs: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - timestampMs
        return when {
            diff < 60_000L -> "Just now"
            diff < 3_600_000L -> "${diff / 60_000L}m ago"
            diff < 86_400_000L -> "${diff / 3_600_000L}h ago"
            diff < 604_800_000L -> "${diff / 86_400_000L}d ago"
            else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestampMs))
        }
    }

    fun formatFullDate(timestampMs: Long): String {
        return SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault()).format(Date(timestampMs))
    }

    fun formatByteSize(bytes: Long): String {
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
        }
    }

    fun containsArabic(text: String): Boolean {
        return text.any { ch ->
            ch in '\u0600'..'\u06FF' || ch in '\u0750'..'\u077F' || ch in '\u08A0'..'\u08FF'
        }
    }

    fun sanitizeFileName(rawTitle: String, fallback: String = "soninke_document"): String {
        val base = rawTitle.trim().ifEmpty { fallback }
        val cleaned = base.replace(Regex("[\\\\/:*?\"<>|]+"), "_")
            .replace(Regex("\\s+"), "_")
            .take(48)
            .trim('_')
        return cleaned.ifEmpty { fallback }
    }
}

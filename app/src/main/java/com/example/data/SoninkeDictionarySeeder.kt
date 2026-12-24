package com.example.data

import android.content.Context
import androidx.room.withTransaction
import com.example.database.DictionaryDao
import com.example.database.DictionaryEntryEntity
import com.example.database.SoninkeDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.text.NumberFormat
import java.util.Locale

object SoninkeDictionarySeeder {
    const val ASSET_FILE_NAME = "soninke_dictionary.csv"
    private const val CHUNK_SIZE = 500
    private const val BUNDLED_TIMESTAMP = 1700000000000L

    /**
     * Seeds the Room database from the bundled ODA Soninke Lexicon CSV once.
     * Uses deterministic IDs (`snk_<entry_id>`) and IGNORE conflict strategy so
     * user-edited entries, favorites, and custom words are never overwritten.
     */
    suspend fun ensureSeeded(
        context: Context,
        database: SoninkeDatabase,
        dictionaryDao: DictionaryDao
    ): Int = withContext(Dispatchers.IO) {
        if (dictionaryDao.countBundledEntries() > 0) {
            return@withContext 0
        }
        val entries = context.assets.open(ASSET_FILE_NAME).use { input ->
            parseCsvStream(input, BUNDLED_TIMESTAMP)
        }
        if (entries.isEmpty()) return@withContext 0

        database.withTransaction {
            entries.chunked(CHUNK_SIZE).forEach { chunk ->
                dictionaryDao.insertEntriesIgnoreConflict(chunk)
            }
        }
        entries.size
    }

    /**
     * Parses the bundled CSV stream using RFC-4180 quote handling.
     */
    fun parseCsvStream(
        inputStream: InputStream,
        timestampMs: Long = BUNDLED_TIMESTAMP
    ): List<DictionaryEntryEntity> {
        val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))
        val headerLine = reader.readLine()?.removePrefix("\uFEFF") ?: return emptyList()
        val headers = parseCsvLine(headerLine).mapIndexed { index, name -> name.trim() to index }.toMap()

        val idxEntryId = headers["entry_id"] ?: return emptyList()
        val idxLetter = headers["letter"] ?: -1
        val idxHeadword = headers["headword"] ?: return emptyList()
        val idxHomonym = headers["homonym"] ?: -1
        val idxPos = headers["part_of_speech"] ?: -1
        val idxEn = headers["english"] ?: -1
        val idxFr = headers["french"] ?: -1
        val idxEx = headers["examples_soninke"] ?: -1
        val idxCat = headers["category"] ?: -1
        val idxCrossRef = headers["cross_ref"] ?: -1
        val idxSourceUrl = headers["source_url"] ?: -1

        val results = ArrayList<DictionaryEntryEntity>(6400)
        var line: String?
        while (reader.readLine().also { line = it } != null) {
            val raw = line ?: continue
            if (raw.isBlank()) continue
            val cols = parseCsvLine(raw)
            val entryId = cols.getOrNull(idxEntryId)?.trim().orEmpty()
            val headword = cols.getOrNull(idxHeadword)?.trim().orEmpty()
            if (entryId.isEmpty() || headword.isEmpty()) continue

            val rawCategory = cols.getOrNull(idxCat)?.trim().orEmpty()
            val rawLetter = cols.getOrNull(idxLetter)?.trim().orEmpty()
                .ifEmpty { headword.firstOrNull { it.isLetter() }?.lowercase() ?: "" }

            results.add(
                DictionaryEntryEntity(
                    id = "snk_$entryId",
                    soninkeWord = headword,
                    enTranslation = cols.getOrNull(idxEn)?.trim().orEmpty(),
                    frTranslation = cols.getOrNull(idxFr)?.trim().orEmpty(),
                    esTranslation = "",
                    arTranslation = "",
                    exampleSentence = cols.getOrNull(idxEx)?.trim().orEmpty(),
                    category = rawCategory.ifEmpty { "General" },
                    pronunciationUri = null,
                    verificationStatus = "VERIFIED",
                    isFavorite = false,
                    lastViewedAt = null,
                    createdAt = timestampMs,
                    updatedAt = timestampMs,
                    letter = rawLetter.lowercase(Locale.ROOT),
                    partOfSpeech = cols.getOrNull(idxPos)?.trim().orEmpty(),
                    homonym = cols.getOrNull(idxHomonym)?.trim().orEmpty(),
                    crossRef = cols.getOrNull(idxCrossRef)?.trim().orEmpty(),
                    sourceUrl = cols.getOrNull(idxSourceUrl)?.trim().orEmpty(),
                    isBundled = true
                )
            )
        }
        return results
    }

    /**
     * Parses a single RFC-4180 CSV line supporting quoted fields and escaped quotes ("").
     */
    fun parseCsvLine(line: String): List<String> {
        val fields = ArrayList<String>(12)
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    fields.add(current.toString())
                    current.setLength(0)
                }
                else -> current.append(ch)
            }
            i++
        }
        fields.add(current.toString())
        return fields
    }
}

object DictionaryTextFormatter {
    private val trailingPunctuation = charArrayOf(';', '.', ',', ' ')

    /**
     * Extracts the concise primary gloss (first segment before `|`), cleaned of trailing `;`/`.`.
     */
    fun primaryDefinition(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val first = trimmed.substringBefore('|').trim()
        return first.trimEnd(*trailingPunctuation)
    }

    /**
     * Splits a `|`-separated definition/example field into clean, non-empty lines.
     */
    fun splitSegments(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return raw.split('|')
            .map { it.trim().trimEnd(';') }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    /**
     * Extracts searchable individual senses from the primary gloss (comma/semicolon-separated).
     */
    fun searchableSenses(raw: String): List<String> {
        val primary = primaryDefinition(raw)
        if (primary.isEmpty()) return emptyList()
        return primary.split(';', ',')
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
    }

    /**
     * Returns a clean primary category label (first semicolon-separated tag).
     */
    fun primaryCategory(raw: String): String {
        val first = raw.substringBefore(';').trim()
        return first.ifEmpty { "General" }
    }

    /**
     * Matches an A–Z / Ŋ / Ɲ letter chip against an entry's canonical lexicon letter
     * (with headword fallback for user-added entries).
     */
    fun matchesLetter(entry: DictionaryEntryEntity, letterChip: String): Boolean {
        val target = letterChip.lowercase(Locale.ROOT)
        if (entry.letter.isNotBlank()) {
            return entry.letter.lowercase(Locale.ROOT) == target
        }
        val firstLetter = entry.soninkeWord.firstOrNull { it.isLetter() }?.lowercase() ?: return false
        return firstLetter == target
    }

    /**
     * Formats integer counts with locale grouping separators (e.g., 6377 -> "6,377").
     */
    fun formatCount(count: Int): String = NumberFormat.getIntegerInstance(Locale.getDefault()).format(count)

    /**
     * Formats a compact part-of-speech label for badges.
     */
    fun shortPos(rawPos: String): String {
        val clean = rawPos.trim().substringBefore(';').trimEnd('.')
        return when {
            clean.equals("Verbe transitif", ignoreCase = true) -> "Verb (tr.)"
            clean.equals("Verbe intransitif", ignoreCase = true) -> "Verb (intr.)"
            clean.equals("verbe causitif", ignoreCase = true) -> "Verb (caus.)"
            clean.equals("verbe passif (intransitif)", ignoreCase = true) -> "Verb (pass.)"
            clean.equals("verbe d'état", ignoreCase = true) -> "Stative verb"
            clean.equals("Verbe", ignoreCase = true) -> "Verb"
            clean.equals("Nom", ignoreCase = true) -> "Noun"
            clean.equals("Nom Propre", ignoreCase = true) -> "Proper noun"
            clean.equals("Adjectif", ignoreCase = true) -> "Adjective"
            clean.equals("Adverbe", ignoreCase = true) -> "Adverb"
            clean.equals("Pronom", ignoreCase = true) -> "Pronoun"
            clean.equals("Interjection", ignoreCase = true) -> "Interjection"
            else -> clean
        }
    }
}

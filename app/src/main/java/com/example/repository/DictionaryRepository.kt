package com.example.repository

import android.content.Context
import com.example.data.SoninkeDictionarySeeder
import com.example.database.DictionaryDao
import com.example.database.DictionaryEntryEntity
import com.example.database.SoninkeDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

class DictionaryRepository(
    private val dictionaryDao: DictionaryDao,
    private val database: SoninkeDatabase? = null
) {
    val allEntries: Flow<List<DictionaryEntryEntity>> = dictionaryDao.observeAllEntries()
    val favorites: Flow<List<DictionaryEntryEntity>> = dictionaryDao.observeFavorites()
    val recentlyViewed: Flow<List<DictionaryEntryEntity>> = dictionaryDao.observeRecentlyViewed()
    val moderationQueue: Flow<List<DictionaryEntryEntity>> = dictionaryDao.observeUnverifiedQueue()
    val soninkeWords: Flow<List<String>> = dictionaryDao.observeSoninkeWords()

    private val _isSeeding = MutableStateFlow(false)
    val isSeeding: StateFlow<Boolean> = _isSeeding.asStateFlow()

    suspend fun ensureBundledDictionarySeeded(context: Context): Int {
        val db = database ?: return 0
        if (_isSeeding.value) return 0
        _isSeeding.value = true
        return try {
            SoninkeDictionarySeeder.ensureSeeded(context.applicationContext, db, dictionaryDao)
        } finally {
            _isSeeding.value = false
        }
    }

    suspend fun addEntry(
        soninkeWord: String,
        enTranslation: String = "",
        frTranslation: String = "",
        esTranslation: String = "",
        arTranslation: String = "",
        exampleSentence: String = "",
        category: String = "General",
        pronunciationUri: String? = null,
        verificationStatus: String = "USER",
        partOfSpeech: String = ""
    ): Result<DictionaryEntryEntity> = runCatching {
        val word = soninkeWord.trim()
        require(word.isNotEmpty()) { "Soninke word cannot be empty" }
        val now = System.currentTimeMillis()
        val canonicalLetter = word.firstOrNull { it.isLetter() }?.lowercase(Locale.ROOT) ?: ""
        val entry = DictionaryEntryEntity(
            id = UUID.randomUUID().toString(),
            soninkeWord = word,
            enTranslation = enTranslation.trim(),
            frTranslation = frTranslation.trim(),
            esTranslation = esTranslation.trim(),
            arTranslation = arTranslation.trim(),
            exampleSentence = exampleSentence.trim(),
            category = category.trim().ifEmpty { "General" },
            pronunciationUri = pronunciationUri,
            verificationStatus = verificationStatus,
            isFavorite = false,
            lastViewedAt = null,
            createdAt = now,
            updatedAt = now,
            letter = canonicalLetter,
            partOfSpeech = partOfSpeech.trim(),
            isBundled = false
        )
        dictionaryDao.insertEntry(entry)
        entry
    }

    suspend fun updateEntry(entry: DictionaryEntryEntity): Result<Unit> = runCatching {
        val canonicalLetter = entry.letter.ifBlank {
            entry.soninkeWord.firstOrNull { it.isLetter() }?.lowercase(Locale.ROOT) ?: ""
        }
        dictionaryDao.updateEntry(
            entry.copy(
                letter = canonicalLetter,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleFavorite(entry: DictionaryEntryEntity): Result<Unit> = runCatching {
        dictionaryDao.setFavorite(entry.id, !entry.isFavorite, System.currentTimeMillis())
    }

    suspend fun markViewed(id: String) {
        dictionaryDao.markViewed(id, System.currentTimeMillis())
    }

    suspend fun setVerificationStatus(id: String, status: String): Result<Unit> = runCatching {
        dictionaryDao.setVerificationStatus(id, status, System.currentTimeMillis())
    }

    suspend fun deleteEntry(id: String): Result<Unit> = runCatching {
        dictionaryDao.deleteEntry(id)
    }
}

package com.example.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY name COLLATE NOCASE ASC")
    fun observeAllFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllFoldersOnce(): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE id = :id LIMIT 1")
    suspend fun getFolderById(id: String): FolderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolders(folders: List<FolderEntity>)

    @Update
    suspend fun updateFolder(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteFolderById(id: String)
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents WHERE isDeleted = 0 ORDER BY modifiedAt DESC")
    fun observeActiveDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    fun observeDeletedDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    fun observeDocumentById(id: String): Flow<DocumentEntity?>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    suspend fun getDocumentById(id: String): DocumentEntity?

    @Query("SELECT * FROM documents")
    suspend fun getAllDocumentsOnce(): List<DocumentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(document: DocumentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocuments(documents: List<DocumentEntity>)

    @Update
    suspend fun updateDocument(document: DocumentEntity)

    @Query("UPDATE documents SET title = :title, modifiedAt = :modifiedAt WHERE id = :id")
    suspend fun renameDocument(id: String, title: String, modifiedAt: Long)

    @Query("UPDATE documents SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: String, isFavorite: Boolean)

    @Query("UPDATE documents SET folderId = :folderId, modifiedAt = :modifiedAt WHERE id = :id")
    suspend fun moveDocumentToFolder(id: String, folderId: String?, modifiedAt: Long)

    @Query("UPDATE documents SET isDeleted = 1, deletedAt = :deletedAt WHERE id = :id")
    suspend fun moveToTrash(id: String, deletedAt: Long)

    @Query("UPDATE documents SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restoreFromTrash(id: String)

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deletePermanently(id: String)

    @Query("DELETE FROM documents WHERE isDeleted = 1")
    suspend fun emptyTrash()
}

@Dao
interface DocumentVersionDao {
    @Query("SELECT * FROM document_versions WHERE documentId = :documentId ORDER BY createdAt DESC")
    fun observeVersionsForDocument(documentId: String): Flow<List<DocumentVersionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVersion(version: DocumentVersionEntity)

    @Query("DELETE FROM document_versions WHERE id = :versionId")
    suspend fun deleteVersion(versionId: String)

    @Query("DELETE FROM document_versions WHERE documentId = :documentId")
    suspend fun deleteAllForDocument(documentId: String)
}

@Dao
interface DictionaryDao {
    @Query("SELECT * FROM dictionary_entries ORDER BY soninkeWord COLLATE NOCASE ASC")
    fun observeAllEntries(): Flow<List<DictionaryEntryEntity>>

    @Query("SELECT * FROM dictionary_entries WHERE isFavorite = 1 ORDER BY soninkeWord COLLATE NOCASE ASC")
    fun observeFavorites(): Flow<List<DictionaryEntryEntity>>

    @Query("SELECT * FROM dictionary_entries WHERE lastViewedAt IS NOT NULL ORDER BY lastViewedAt DESC LIMIT 30")
    fun observeRecentlyViewed(): Flow<List<DictionaryEntryEntity>>

    @Query("SELECT * FROM dictionary_entries WHERE verificationStatus != 'VERIFIED' ORDER BY updatedAt DESC")
    fun observeUnverifiedQueue(): Flow<List<DictionaryEntryEntity>>

    @Query("SELECT DISTINCT soninkeWord FROM dictionary_entries WHERE soninkeWord NOT LIKE '-%' ORDER BY soninkeWord COLLATE NOCASE ASC")
    fun observeSoninkeWords(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM dictionary_entries WHERE isBundled = 1")
    suspend fun countBundledEntries(): Int

    @Query("SELECT COUNT(*) FROM dictionary_entries")
    suspend fun countAllEntries(): Int

    @Query("SELECT * FROM dictionary_entries WHERE id = :id LIMIT 1")
    suspend fun getEntryById(id: String): DictionaryEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: DictionaryEntryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEntriesIgnoreConflict(entries: List<DictionaryEntryEntity>)

    @Update
    suspend fun updateEntry(entry: DictionaryEntryEntity)

    @Query("UPDATE dictionary_entries SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: String, isFavorite: Boolean, updatedAt: Long)

    @Query("UPDATE dictionary_entries SET lastViewedAt = :viewedAt WHERE id = :id")
    suspend fun markViewed(id: String, viewedAt: Long)

    @Query("UPDATE dictionary_entries SET verificationStatus = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setVerificationStatus(id: String, status: String, updatedAt: Long)

    @Query("DELETE FROM dictionary_entries WHERE id = :id")
    suspend fun deleteEntry(id: String)
}

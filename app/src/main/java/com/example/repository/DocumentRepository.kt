package com.example.repository

import androidx.room.withTransaction
import com.example.data.BackupBundle
import com.example.database.DocumentDao
import com.example.database.DocumentEntity
import com.example.database.DocumentVersionDao
import com.example.database.DocumentVersionEntity
import com.example.database.FolderDao
import com.example.database.FolderEntity
import com.example.database.SoninkeDatabase
import com.example.models.DocumentFormat
import com.example.models.StorageStats
import com.example.models.TextAlignMode
import com.example.models.WritingLanguage
import com.example.utilities.TextUtilities
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import java.util.UUID

class DocumentRepository(
    private val database: SoninkeDatabase? = null,
    private val documentDao: DocumentDao,
    private val folderDao: FolderDao,
    private val versionDao: DocumentVersionDao? = null
) {
    val activeDocuments: Flow<List<DocumentEntity>> = documentDao.observeActiveDocuments()
    val deletedDocuments: Flow<List<DocumentEntity>> = documentDao.observeDeletedDocuments()
    val folders: Flow<List<FolderEntity>> = folderDao.observeAllFolders()

    fun observeVersions(documentId: String): Flow<List<DocumentVersionEntity>> =
        versionDao?.observeVersionsForDocument(documentId) ?: flowOf(emptyList())

    suspend fun saveVersionSnapshot(
        document: DocumentEntity,
        label: String = "Manual Snapshot"
    ): Result<DocumentVersionEntity> = runCatching {
        val dao = requireNotNull(versionDao) { "Version history unavailable" }
        val snapshot = DocumentVersionEntity(
            documentId = document.id,
            title = document.title,
            content = document.content,
            richSpansJson = document.richSpansJson,
            label = label.trim().ifEmpty { "Snapshot" }
        )
        dao.insertVersion(snapshot)
        snapshot
    }

    suspend fun deleteVersionSnapshot(versionId: String): Result<Unit> = runCatching {
        versionDao?.deleteVersion(versionId)
    }

    val storageStats: Flow<StorageStats> = combine(
        activeDocuments,
        deletedDocuments,
        folders
    ) { active, deleted, folderList ->
        val all = active + deleted
        val words = active.sumOf { TextUtilities.countWords(it.content) }
        val chars = active.sumOf { it.content.length }
        val bytes = all.sumOf {
            (it.title.toByteArray(Charsets.UTF_8).size +
                it.content.toByteArray(Charsets.UTF_8).size +
                it.richSpansJson.toByteArray(Charsets.UTF_8).size + 128).toLong()
        } + folderList.sumOf { (it.name.toByteArray(Charsets.UTF_8).size + 64).toLong() }

        StorageStats(
            activeDocumentCount = active.size,
            deletedDocumentCount = deleted.size,
            folderCount = folderList.size,
            totalWords = words,
            totalCharacters = chars,
            estimatedBytes = bytes
        )
    }

    fun observeDocument(id: String): Flow<DocumentEntity?> = documentDao.observeDocumentById(id)

    suspend fun getDocumentById(id: String): DocumentEntity? = documentDao.getDocumentById(id)

    suspend fun createDocument(
        title: String = "",
        content: String = "",
        language: WritingLanguage = WritingLanguage.SONINKE,
        folderId: String? = null,
        format: DocumentFormat = DocumentFormat.RICH_TEXT,
        fontSizeSp: Float = 17f
    ): Result<DocumentEntity> = runCatching {
        val now = System.currentTimeMillis()
        val doc = DocumentEntity(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            content = content,
            richSpansJson = "[]",
            languageCode = language.code,
            createdAt = now,
            modifiedAt = now,
            folderId = folderId,
            formatCode = format.code,
            textAlignment = TextAlignMode.START.code,
            fontSizeSp = fontSizeSp,
            isFavorite = false,
            isDeleted = false,
            deletedAt = null
        )
        documentDao.insertDocument(doc)
        doc
    }

    suspend fun saveDocument(document: DocumentEntity): Result<Unit> = runCatching {
        documentDao.insertDocument(document.copy(modifiedAt = System.currentTimeMillis()))
    }

    suspend fun renameDocument(id: String, newTitle: String): Result<Unit> = runCatching {
        documentDao.renameDocument(id, newTitle.trim(), System.currentTimeMillis())
    }

    suspend fun toggleFavorite(document: DocumentEntity): Result<Unit> = runCatching {
        documentDao.setFavorite(document.id, !document.isFavorite)
    }

    suspend fun moveToFolder(documentId: String, folderId: String?): Result<Unit> = runCatching {
        documentDao.moveDocumentToFolder(documentId, folderId, System.currentTimeMillis())
    }

    suspend fun duplicateDocument(document: DocumentEntity): Result<DocumentEntity> = runCatching {
        val now = System.currentTimeMillis()
        val copyTitle = if (document.title.isBlank()) "Copy of Untitled" else "${document.title} (Copy)"
        val duplicate = document.copy(
            id = UUID.randomUUID().toString(),
            title = copyTitle,
            createdAt = now,
            modifiedAt = now,
            isDeleted = false,
            deletedAt = null
        )
        documentDao.insertDocument(duplicate)
        duplicate
    }

    suspend fun moveToTrash(id: String): Result<Unit> = runCatching {
        documentDao.moveToTrash(id, System.currentTimeMillis())
    }

    suspend fun restoreFromTrash(id: String): Result<Unit> = runCatching {
        documentDao.restoreFromTrash(id)
    }

    suspend fun deletePermanently(id: String): Result<Unit> = runCatching {
        documentDao.deletePermanently(id)
    }

    suspend fun emptyTrash(): Result<Unit> = runCatching {
        documentDao.emptyTrash()
    }

    suspend fun createFolder(name: String, colorIndex: Int = 0): Result<FolderEntity> = runCatching {
        val clean = name.trim()
        require(clean.isNotEmpty()) { "Folder name cannot be empty" }
        val folder = FolderEntity(name = clean, colorIndex = colorIndex)
        folderDao.insertFolder(folder)
        folder
    }

    suspend fun renameFolder(folder: FolderEntity, newName: String): Result<Unit> = runCatching {
        val clean = newName.trim()
        require(clean.isNotEmpty()) { "Folder name cannot be empty" }
        folderDao.updateFolder(folder.copy(name = clean))
    }

    suspend fun deleteFolder(folderId: String): Result<Unit> = runCatching {
        folderDao.deleteFolderById(folderId)
    }

    suspend fun getAllForBackup(): BackupBundle {
        return BackupBundle(
            folders = folderDao.getAllFoldersOnce(),
            documents = documentDao.getAllDocumentsOnce()
        )
    }

    suspend fun restoreBackup(bundle: BackupBundle): Result<Int> = runCatching {
        val validFolderIds = bundle.folders.map { it.id }.toSet()
        val sanitizedDocs = bundle.documents.map { doc ->
            if (doc.folderId != null && doc.folderId !in validFolderIds) {
                doc.copy(folderId = null)
            } else {
                doc
            }
        }
        if (database != null) {
            database.withTransaction {
                folderDao.insertFolders(bundle.folders)
                documentDao.insertDocuments(sanitizedDocs)
            }
        } else {
            folderDao.insertFolders(bundle.folders)
            documentDao.insertDocuments(sanitizedDocs)
        }
        sanitizedDocs.size
    }
}

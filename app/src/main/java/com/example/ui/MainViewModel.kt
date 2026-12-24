package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BackupBundle
import com.example.data.DocumentBackupSerializer
import com.example.database.AdminRoleEntity
import com.example.database.AppNotificationEntity
import com.example.database.CommunityCommentEntity
import com.example.database.CommunityPostEntity
import com.example.database.ContentReportEntity
import com.example.database.DictionaryEntryEntity
import com.example.database.DocumentEntity
import com.example.database.FolderEntity
import com.example.database.LearningProgressEntity
import com.example.database.TranslationHistoryEntity
import com.example.models.AppThemeMode
import com.example.models.DocumentFormat
import com.example.models.KeyboardHeightMode
import com.example.models.KeyboardThemeMode
import com.example.models.SortOption
import com.example.models.StorageStats
import com.example.models.WritingLanguage
import com.example.models.WritingSystem
import com.example.repository.DictionaryRepository
import com.example.repository.DocumentRepository
import com.example.repository.EcosystemRepository
import com.example.settings.AppSettings
import com.example.settings.SettingsRepository
import com.example.sync.CloudSyncProvider
import com.example.sync.LocalOnlyCloudSyncProvider
import com.example.sync.SyncConflictResolution
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    val documentRepository: DocumentRepository,
    val settingsRepository: SettingsRepository,
    val dictionaryRepository: DictionaryRepository,
    val ecosystemRepository: EcosystemRepository,
    val cloudSyncProvider: CloudSyncProvider = LocalOnlyCloudSyncProvider()
) : ViewModel() {

    val activeDocuments: StateFlow<List<DocumentEntity>> = documentRepository.activeDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val deletedDocuments: StateFlow<List<DocumentEntity>> = documentRepository.deletedDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<FolderEntity>> = documentRepository.folders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val storageStats: StateFlow<StorageStats> = documentRepository.storageStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StorageStats())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    // Dictionary flows
    val dictionaryEntries: StateFlow<List<DictionaryEntryEntity>> = dictionaryRepository.allEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dictionaryFavorites: StateFlow<List<DictionaryEntryEntity>> = dictionaryRepository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dictionaryRecent: StateFlow<List<DictionaryEntryEntity>> = dictionaryRepository.recentlyViewed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dictionaryQueue: StateFlow<List<DictionaryEntryEntity>> = dictionaryRepository.moderationQueue
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isDictionarySeeding: StateFlow<Boolean> = dictionaryRepository.isSeeding

    // Ecosystem flows
    val translationHistory: StateFlow<List<TranslationHistoryEntity>> = ecosystemRepository.translationHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteTranslations: StateFlow<List<TranslationHistoryEntity>> = ecosystemRepository.favoriteTranslations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val learningProgress: StateFlow<List<LearningProgressEntity>> = ecosystemRepository.learningProgress
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val communityPosts: StateFlow<List<CommunityPostEntity>> = ecosystemRepository.allCommunityPosts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val moderationPosts: StateFlow<List<CommunityPostEntity>> = ecosystemRepository.moderationPosts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contentReports: StateFlow<List<ContentReportEntity>> = ecosystemRepository.contentReports
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<AppNotificationEntity>> = ecosystemRepository.notifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminRoles: StateFlow<List<AdminRoleEntity>> = ecosystemRepository.adminRoles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.MODIFIED_DESC)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showMessage(message: String) {
        _statusMessage.value = message
    }

    fun createDocument(
        folderId: String? = null,
        language: WritingLanguage? = null,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val s = settings.value
            documentRepository.createDocument(
                title = "",
                content = "",
                language = language ?: s.defaultWritingLanguage,
                folderId = folderId,
                format = s.defaultDocumentFormat,
                fontSizeSp = s.defaultFontSizeSp
            ).onSuccess { doc ->
                onCreated(doc.id)
            }.onFailure { err ->
                _statusMessage.value = "Could not create document: ${err.message}"
            }
        }
    }

    fun importTextDocument(title: String, content: String, language: WritingLanguage, onImported: (String) -> Unit = {}) {
        viewModelScope.launch {
            val s = settings.value
            documentRepository.createDocument(
                title = title.trim().ifEmpty { "Imported Document" },
                content = content,
                language = language,
                folderId = null,
                format = DocumentFormat.PLAIN_TEXT,
                fontSizeSp = s.defaultFontSizeSp
            ).onSuccess { doc ->
                _statusMessage.value = "Imported \"${doc.title}\""
                onImported(doc.id)
            }.onFailure { err ->
                _statusMessage.value = "Import failed: ${err.message}"
            }
        }
    }

    fun renameDocument(id: String, newTitle: String) {
        viewModelScope.launch {
            documentRepository.renameDocument(id, newTitle)
                .onSuccess { _statusMessage.value = "Document renamed" }
                .onFailure { _statusMessage.value = "Rename failed: ${it.message}" }
        }
    }

    fun toggleFavorite(document: DocumentEntity) {
        viewModelScope.launch { documentRepository.toggleFavorite(document) }
    }

    fun duplicateDocument(document: DocumentEntity) {
        viewModelScope.launch {
            documentRepository.duplicateDocument(document)
                .onSuccess { _statusMessage.value = "Document duplicated" }
                .onFailure { _statusMessage.value = "Duplicate failed: ${it.message}" }
        }
    }

    fun moveDocumentToFolder(documentId: String, folderId: String?) {
        viewModelScope.launch {
            documentRepository.moveToFolder(documentId, folderId)
                .onSuccess { _statusMessage.value = if (folderId == null) "Removed from folder" else "Moved to folder" }
                .onFailure { _statusMessage.value = "Move failed: ${it.message}" }
        }
    }

    fun moveToTrash(documentId: String) {
        viewModelScope.launch {
            documentRepository.moveToTrash(documentId)
                .onSuccess { _statusMessage.value = "Moved to Recycle Bin" }
                .onFailure { _statusMessage.value = "Delete failed: ${it.message}" }
        }
    }

    fun restoreFromTrash(documentId: String) {
        viewModelScope.launch {
            documentRepository.restoreFromTrash(documentId)
                .onSuccess { _statusMessage.value = "Document restored" }
                .onFailure { _statusMessage.value = "Restore failed: ${it.message}" }
        }
    }

    fun deletePermanently(documentId: String) {
        viewModelScope.launch {
            documentRepository.deletePermanently(documentId)
                .onSuccess { _statusMessage.value = "Permanently deleted" }
                .onFailure { _statusMessage.value = "Delete failed: ${it.message}" }
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            documentRepository.emptyTrash()
                .onSuccess { _statusMessage.value = "Recycle Bin emptied" }
                .onFailure { _statusMessage.value = "Failed to empty Recycle Bin: ${it.message}" }
        }
    }

    fun createFolder(name: String, colorIndex: Int = 0) {
        viewModelScope.launch {
            documentRepository.createFolder(name, colorIndex)
                .onSuccess { _statusMessage.value = "Folder created" }
                .onFailure { _statusMessage.value = "Could not create folder: ${it.message}" }
        }
    }

    fun renameFolder(folder: FolderEntity, newName: String) {
        viewModelScope.launch {
            documentRepository.renameFolder(folder, newName)
                .onSuccess { _statusMessage.value = "Folder renamed" }
                .onFailure { _statusMessage.value = "Could not rename folder: ${it.message}" }
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            documentRepository.deleteFolder(folderId)
                .onSuccess { _statusMessage.value = "Folder deleted (documents kept)" }
                .onFailure { _statusMessage.value = "Could not delete folder: ${it.message}" }
        }
    }

    suspend fun exportBackupJson(): String {
        val bundle = documentRepository.getAllForBackup()
        return DocumentBackupSerializer.serialize(bundle.folders, bundle.documents)
    }

    fun restoreBackupJson(json: String) {
        viewModelScope.launch {
            DocumentBackupSerializer.deserialize(json)
                .onSuccess { bundle: BackupBundle ->
                    documentRepository.restoreBackup(bundle)
                        .onSuccess { count ->
                            _statusMessage.value = "Restored $count document(s) and ${bundle.folders.size} folder(s)"
                        }
                        .onFailure { _statusMessage.value = "Restore failed: ${it.message}" }
                }
                .onFailure { _statusMessage.value = "Invalid backup file format" }
        }
    }

    // Dictionary CRUD
    fun addDictionaryEntry(
        word: String, en: String, fr: String, es: String, ar: String,
        example: String, category: String, audioPath: String?, status: String
    ) {
        viewModelScope.launch {
            dictionaryRepository.addEntry(word, en, fr, es, ar, example, category, audioPath, status)
                .onSuccess { _statusMessage.value = "Saved \"${it.soninkeWord}\" to dictionary" }
                .onFailure { _statusMessage.value = it.message ?: "Could not save entry" }
        }
    }

    fun updateDictionaryEntry(entry: DictionaryEntryEntity) {
        viewModelScope.launch {
            dictionaryRepository.updateEntry(entry)
                .onSuccess { _statusMessage.value = "Entry updated" }
                .onFailure { _statusMessage.value = it.message ?: "Update failed" }
        }
    }

    fun toggleDictionaryFavorite(entry: DictionaryEntryEntity) {
        viewModelScope.launch { dictionaryRepository.toggleFavorite(entry) }
    }

    fun markDictionaryEntryViewed(id: String) {
        viewModelScope.launch { dictionaryRepository.markViewed(id) }
    }

    fun setDictionaryEntryStatus(id: String, status: String) {
        viewModelScope.launch {
            dictionaryRepository.setVerificationStatus(id, status)
                .onSuccess { _statusMessage.value = "Status updated to $status" }
        }
    }

    fun deleteDictionaryEntry(id: String) {
        viewModelScope.launch {
            dictionaryRepository.deleteEntry(id)
                .onSuccess { _statusMessage.value = "Dictionary entry deleted" }
        }
    }

    // Settings updates
    fun setAppLanguage(language: WritingLanguage) = viewModelScope.launch { settingsRepository.setAppLanguage(language) }
    fun setDefaultWritingLanguage(language: WritingLanguage) = viewModelScope.launch { settingsRepository.setDefaultWritingLanguage(language) }
    fun setKeyboardLanguage(language: WritingLanguage) = viewModelScope.launch { settingsRepository.setKeyboardLanguage(language) }
    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    fun setKeyboardThemeMode(mode: KeyboardThemeMode) = viewModelScope.launch { settingsRepository.setKeyboardThemeMode(mode) }
    fun setDefaultFontSizeSp(sizeSp: Float) = viewModelScope.launch { settingsRepository.setDefaultFontSizeSp(sizeSp) }
    fun setDefaultDocumentFormat(format: DocumentFormat) = viewModelScope.launch { settingsRepository.setDefaultDocumentFormat(format) }
    fun setAutoSaveEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setAutoSaveEnabled(enabled) }
    fun setAutoSaveDelaySeconds(seconds: Int) = viewModelScope.launch { settingsRepository.setAutoSaveDelaySeconds(seconds) }
    fun setHapticFeedbackEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setHapticFeedbackEnabled(enabled) }
    fun setShowNumberRow(enabled: Boolean) = viewModelScope.launch { settingsRepository.setShowNumberRow(enabled) }
    fun setKeyboardHeightMode(mode: KeyboardHeightMode) = viewModelScope.launch { settingsRepository.setKeyboardHeightMode(mode) }
    fun setAutoCorrectEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setAutoCorrectEnabled(enabled) }
    fun setSyncConflictResolution(resolution: SyncConflictResolution) = viewModelScope.launch { settingsRepository.setSyncConflictResolution(resolution) }
    fun addCustomShortcut(trigger: String, expansion: String) = viewModelScope.launch {
        settingsRepository.addCustomShortcut(trigger, expansion)
        _statusMessage.value = "Saved shortcut \"$trigger\""
    }
    fun removeCustomShortcut(trigger: String) = viewModelScope.launch { settingsRepository.removeCustomShortcut(trigger) }
    fun setCustomSoninkeCharacters(chars: List<String>) = viewModelScope.launch { settingsRepository.setCustomSoninkeCharacters(chars) }
    fun resetCustomSoninkeCharacters() = viewModelScope.launch { settingsRepository.resetCustomSoninkeCharacters() }
    fun addSoninkeDictionaryWord(word: String) = viewModelScope.launch {
        settingsRepository.addSoninkeDictionaryWord(word)
        _statusMessage.value = "Added \"${word.trim()}\" to Soninke dictionary"
    }
    fun removeSoninkeDictionaryWord(word: String) = viewModelScope.launch {
        settingsRepository.removeSoninkeDictionaryWord(word)
    }
    fun clearSoninkeDictionary() = viewModelScope.launch {
        settingsRepository.clearSoninkeDictionary()
        _statusMessage.value = "Soninke dictionary cleared"
    }
    fun importSoninkeDictionaryWords(words: List<String>) = viewModelScope.launch {
        settingsRepository.importSoninkeDictionaryWords(words)
        _statusMessage.value = "Imported ${words.size} word(s) into local dictionary"
    }

    // Profile, Writing System, Tools & Admin PIN
    fun setProfile(displayName: String, bio: String) = viewModelScope.launch {
        settingsRepository.setProfile(displayName, bio)
        _statusMessage.value = "Profile updated"
    }
    fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setNotificationsEnabled(enabled) }
    fun setPreferredWritingSystem(system: WritingSystem) = viewModelScope.launch { settingsRepository.setPreferredWritingSystem(system) }
    fun recordToolUsed(toolId: String) = viewModelScope.launch { settingsRepository.recordToolUsed(toolId) }
    fun setAdminPin(pin: String) = viewModelScope.launch {
        settingsRepository.setAdminPin(pin)
        _statusMessage.value = if (pin.isBlank()) "Admin PIN removed" else "Admin PIN saved"
    }

    // Ecosystem CRUD
    fun saveTranslation(item: TranslationHistoryEntity) = viewModelScope.launch {
        ecosystemRepository.saveTranslation(item)
    }
    fun setTranslationFavorite(id: String, favorite: Boolean) = viewModelScope.launch {
        ecosystemRepository.setTranslationFavorite(id, favorite)
        _statusMessage.value = if (favorite) "Saved to favorites" else "Removed from favorites"
    }
    fun deleteTranslation(id: String) = viewModelScope.launch {
        ecosystemRepository.deleteTranslation(id)
    }
    fun clearNonFavoriteTranslations() = viewModelScope.launch {
        ecosystemRepository.clearNonFavoriteTranslations()
        _statusMessage.value = "Translation history cleared"
    }

    fun markLessonCompleted(lessonId: String, score: Int = 100) = viewModelScope.launch {
        ecosystemRepository.markLessonCompleted(lessonId, score)
        _statusMessage.value = "Progress saved"
    }

    fun publishCommunityPost(
        category: String,
        soninkeText: String,
        translationNote: String,
        languageCode: String = "snk",
        approvalStatus: String = "APPROVED"
    ) = viewModelScope.launch {
        ecosystemRepository.publishCommunityPost(
            authorName = settings.value.profileDisplayName,
            category = category,
            soninkeText = soninkeText,
            translationNote = translationNote,
            languageCode = languageCode,
            approvalStatus = approvalStatus
        ).onSuccess {
            _statusMessage.value = "Published to Community"
        }.onFailure {
            _statusMessage.value = it.message ?: "Could not publish post"
        }
    }

    fun togglePostLike(post: CommunityPostEntity) = viewModelScope.launch {
        ecosystemRepository.togglePostLike(post)
    }

    fun observeComments(postId: String): Flow<List<CommunityCommentEntity>> =
        ecosystemRepository.observeComments(postId)

    fun addComment(postId: String, body: String) = viewModelScope.launch {
        ecosystemRepository.addComment(postId, settings.value.profileDisplayName, body)
        _statusMessage.value = "Comment added"
    }

    fun reportPost(postId: String, reason: String) = viewModelScope.launch {
        ecosystemRepository.reportPost(postId, reason)
        _statusMessage.value = "Post flagged for review"
    }

    fun setPostApproval(postId: String, status: String) = viewModelScope.launch {
        ecosystemRepository.setPostApproval(postId, status)
        _statusMessage.value = "Post status set to $status"
    }

    fun deletePost(postId: String) = viewModelScope.launch {
        ecosystemRepository.deletePost(postId)
        _statusMessage.value = "Post deleted"
    }

    fun resolveReport(reportId: String) = viewModelScope.launch {
        ecosystemRepository.resolveReport(reportId)
        _statusMessage.value = "Report resolved"
    }

    fun markAllNotificationsRead() = viewModelScope.launch {
        ecosystemRepository.markAllNotificationsRead()
    }

    fun clearNotifications() = viewModelScope.launch {
        ecosystemRepository.clearNotifications()
    }

    fun upsertAdminRole(email: String, role: String) = viewModelScope.launch {
        ecosystemRepository.upsertAdminRole(email, role)
        _statusMessage.value = "Role updated"
    }

    fun removeAdminRole(email: String) = viewModelScope.launch {
        ecosystemRepository.removeAdminRole(email)
        _statusMessage.value = "Role removed"
    }

    class Factory(
        private val documentRepository: DocumentRepository,
        private val settingsRepository: SettingsRepository,
        private val dictionaryRepository: DictionaryRepository,
        private val ecosystemRepository: EcosystemRepository,
        private val cloudSyncProvider: CloudSyncProvider = LocalOnlyCloudSyncProvider()
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(
                documentRepository,
                settingsRepository,
                dictionaryRepository,
                ecosystemRepository,
                cloudSyncProvider
            ) as T
        }
    }
}

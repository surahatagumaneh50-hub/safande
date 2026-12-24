package com.example.repository

import com.example.database.AdminRoleDao
import com.example.database.AdminRoleEntity
import com.example.database.AppNotificationEntity
import com.example.database.CommunityCommentEntity
import com.example.database.CommunityDao
import com.example.database.CommunityPostEntity
import com.example.database.ContentReportEntity
import com.example.database.LearningProgressDao
import com.example.database.LearningProgressEntity
import com.example.database.NotificationDao
import com.example.database.TranslationHistoryDao
import com.example.database.TranslationHistoryEntity
import kotlinx.coroutines.flow.Flow

class EcosystemRepository(
    private val translationDao: TranslationHistoryDao,
    private val learningDao: LearningProgressDao,
    private val communityDao: CommunityDao,
    private val notificationDao: NotificationDao,
    private val adminRoleDao: AdminRoleDao
) {
    val translationHistory: Flow<List<TranslationHistoryEntity>> = translationDao.observeAll()
    val favoriteTranslations: Flow<List<TranslationHistoryEntity>> = translationDao.observeFavorites()
    val learningProgress: Flow<List<LearningProgressEntity>> = learningDao.observeAll()
    val allCommunityPosts: Flow<List<CommunityPostEntity>> = communityDao.observeAllPosts()
    val moderationPosts: Flow<List<CommunityPostEntity>> = communityDao.observeModerationPosts()
    val contentReports: Flow<List<ContentReportEntity>> = communityDao.observeReports()
    val notifications: Flow<List<AppNotificationEntity>> = notificationDao.observeAll()
    val adminRoles: Flow<List<AdminRoleEntity>> = adminRoleDao.observeAll()

    suspend fun saveTranslation(item: TranslationHistoryEntity) {
        translationDao.insert(item)
    }

    suspend fun setTranslationFavorite(id: String, favorite: Boolean) {
        translationDao.setFavorite(id, favorite)
    }

    suspend fun deleteTranslation(id: String) {
        translationDao.deleteById(id)
    }

    suspend fun clearNonFavoriteTranslations() {
        translationDao.clearNonFavorites()
    }

    suspend fun markLessonCompleted(lessonId: String, score: Int = 100) {
        learningDao.upsert(
            LearningProgressEntity(
                lessonId = lessonId,
                completed = true,
                bestQuizScore = score.coerceIn(0, 100),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun publishCommunityPost(
        authorName: String,
        category: String,
        soninkeText: String,
        translationNote: String,
        languageCode: String = "snk",
        approvalStatus: String = "APPROVED"
    ): Result<CommunityPostEntity> = runCatching {
        val text = soninkeText.trim()
        require(text.isNotEmpty()) { "Post content cannot be empty" }
        val post = CommunityPostEntity(
            authorName = authorName.trim().ifEmpty { "Community Member" },
            category = category,
            soninkeText = text,
            translationNote = translationNote.trim(),
            languageCode = languageCode,
            approvalStatus = approvalStatus
        )
        communityDao.insertPost(post)
        notificationDao.insert(
            AppNotificationEntity(
                title = "New community contribution",
                body = "${post.authorName} shared a ${post.category.lowercase()}."
            )
        )
        post
    }

    suspend fun togglePostLike(post: CommunityPostEntity) {
        communityDao.toggleLike(post.id, !post.isLikedByMe)
    }

    suspend fun setPostApproval(postId: String, status: String) {
        communityDao.setApprovalStatus(postId, status)
    }

    suspend fun deletePost(postId: String) {
        communityDao.deletePost(postId)
    }

    fun observeComments(postId: String): Flow<List<CommunityCommentEntity>> =
        communityDao.observeComments(postId)

    suspend fun addComment(postId: String, authorName: String, body: String) {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return
        communityDao.insertComment(
            CommunityCommentEntity(
                postId = postId,
                authorName = authorName.trim().ifEmpty { "Member" },
                body = trimmed
            )
        )
    }

    suspend fun reportPost(postId: String, reason: String) {
        val trimmed = reason.trim().ifEmpty { "Needs review" }
        communityDao.insertReport(ContentReportEntity(postId = postId, reason = trimmed))
        communityDao.incrementReportCount(postId)
        communityDao.setApprovalStatus(postId, "FLAGGED")
        notificationDao.insert(
            AppNotificationEntity(
                title = "Content flagged for review",
                body = "Reason: $trimmed"
            )
        )
    }

    suspend fun resolveReport(reportId: String) {
        communityDao.setReportStatus(reportId, "RESOLVED")
    }

    suspend fun pushNotification(title: String, body: String) {
        notificationDao.insert(AppNotificationEntity(title = title, body = body))
    }

    suspend fun markAllNotificationsRead() {
        notificationDao.markAllRead()
    }

    suspend fun clearNotifications() {
        notificationDao.clearAll()
    }

    suspend fun upsertAdminRole(email: String, role: String) {
        val clean = email.trim().lowercase()
        if (clean.isEmpty()) return
        adminRoleDao.upsert(AdminRoleEntity(userEmail = clean, role = role))
    }

    suspend fun removeAdminRole(email: String) {
        adminRoleDao.delete(email)
    }
}

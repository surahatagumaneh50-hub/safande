package com.example.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TranslationHistoryDao {
    @Query("SELECT * FROM translation_history ORDER BY createdAt DESC LIMIT 100")
    fun observeAll(): Flow<List<TranslationHistoryEntity>>

    @Query("SELECT * FROM translation_history WHERE isFavorite = 1 ORDER BY createdAt DESC")
    fun observeFavorites(): Flow<List<TranslationHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TranslationHistoryEntity)

    @Query("UPDATE translation_history SET isFavorite = :fav WHERE id = :id")
    suspend fun setFavorite(id: String, fav: Boolean)

    @Query("DELETE FROM translation_history WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM translation_history WHERE isFavorite = 0")
    suspend fun clearNonFavorites()
}

@Dao
interface LearningProgressDao {
    @Query("SELECT * FROM learning_progress")
    fun observeAll(): Flow<List<LearningProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: LearningProgressEntity)
}

@Dao
interface CommunityDao {
    @Query("SELECT * FROM community_posts ORDER BY createdAt DESC")
    fun observeAllPosts(): Flow<List<CommunityPostEntity>>

    @Query("SELECT * FROM community_posts WHERE approvalStatus = 'APPROVED' ORDER BY createdAt DESC")
    fun observeApprovedPosts(): Flow<List<CommunityPostEntity>>

    @Query("SELECT * FROM community_posts WHERE approvalStatus != 'APPROVED' ORDER BY createdAt DESC")
    fun observeModerationPosts(): Flow<List<CommunityPostEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: CommunityPostEntity)

    @Query("UPDATE community_posts SET isLikedByMe = :liked, likesCount = CASE WHEN :liked = 1 THEN likesCount + 1 ELSE MAX(0, likesCount - 1) END WHERE id = :postId")
    suspend fun toggleLike(postId: String, liked: Boolean)

    @Query("UPDATE community_posts SET approvalStatus = :status WHERE id = :postId")
    suspend fun setApprovalStatus(postId: String, status: String)

    @Query("UPDATE community_posts SET reportCount = reportCount + 1 WHERE id = :postId")
    suspend fun incrementReportCount(postId: String)

    @Query("DELETE FROM community_posts WHERE id = :postId")
    suspend fun deletePost(postId: String)

    @Query("SELECT * FROM community_comments WHERE postId = :postId ORDER BY createdAt ASC")
    fun observeComments(postId: String): Flow<List<CommunityCommentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: CommunityCommentEntity)

    @Query("SELECT * FROM content_reports ORDER BY createdAt DESC")
    fun observeReports(): Flow<List<ContentReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: ContentReportEntity)

    @Query("UPDATE content_reports SET status = :status WHERE id = :reportId")
    suspend fun setReportStatus(reportId: String, status: String)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM app_notifications ORDER BY createdAt DESC LIMIT 50")
    fun observeAll(): Flow<List<AppNotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(notification: AppNotificationEntity)

    @Query("UPDATE app_notifications SET isRead = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM app_notifications")
    suspend fun clearAll()
}

@Dao
interface AdminRoleDao {
    @Query("SELECT * FROM admin_roles ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<AdminRoleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(role: AdminRoleEntity)

    @Query("DELETE FROM admin_roles WHERE userEmail = :email")
    suspend fun delete(email: String)
}

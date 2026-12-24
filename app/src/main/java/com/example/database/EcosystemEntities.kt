package com.example.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "translation_history",
    indices = [Index("createdAt"), Index("isFavorite")]
)
data class TranslationHistoryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val sourceLanguage: String,
    val targetLanguage: String,
    val sourceText: String,
    val translatedText: String,
    val isPlaceholder: Boolean = true,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "learning_progress")
data class LearningProgressEntity(
    @PrimaryKey val lessonId: String,
    val completed: Boolean = false,
    val bestQuizScore: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "community_posts",
    indices = [Index("approvalStatus"), Index("createdAt")]
)
data class CommunityPostEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val authorName: String,
    val category: String = "Expression",
    val soninkeText: String,
    val translationNote: String = "",
    val languageCode: String = "snk",
    val likesCount: Int = 0,
    val isLikedByMe: Boolean = false,
    val approvalStatus: String = "APPROVED",
    val reportCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "community_comments",
    foreignKeys = [
        ForeignKey(
            entity = CommunityPostEntity::class,
            parentColumns = ["id"],
            childColumns = ["postId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("postId"), Index("createdAt")]
)
data class CommunityCommentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val postId: String,
    val authorName: String,
    val body: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "content_reports",
    indices = [Index("postId"), Index("status")]
)
data class ContentReportEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val postId: String,
    val reason: String,
    val status: String = "OPEN",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "app_notifications",
    indices = [Index("createdAt"), Index("isRead")]
)
data class AppNotificationEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val body: String,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "admin_roles")
data class AdminRoleEntity(
    @PrimaryKey val userEmail: String,
    val role: String = "MEMBER", // OWNER | ADMIN | MODERATOR | MEMBER
    val updatedAt: Long = System.currentTimeMillis()
)

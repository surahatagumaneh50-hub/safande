package com.example.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FolderEntity::class,
        DocumentEntity::class,
        DocumentVersionEntity::class,
        DictionaryEntryEntity::class,
        TranslationHistoryEntity::class,
        LearningProgressEntity::class,
        CommunityPostEntity::class,
        CommunityCommentEntity::class,
        ContentReportEntity::class,
        AppNotificationEntity::class,
        AdminRoleEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class SoninkeDatabase : RoomDatabase() {
    abstract fun folderDao(): FolderDao
    abstract fun documentDao(): DocumentDao
    abstract fun documentVersionDao(): DocumentVersionDao
    abstract fun dictionaryDao(): DictionaryDao
    abstract fun translationHistoryDao(): TranslationHistoryDao
    abstract fun learningProgressDao(): LearningProgressDao
    abstract fun communityDao(): CommunityDao
    abstract fun notificationDao(): NotificationDao
    abstract fun adminRoleDao(): AdminRoleDao

    companion object {
        private const val DB_NAME = "soninke_text.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE documents ADD COLUMN fontFamily TEXT NOT NULL DEFAULT 'sans'")
                db.execSQL("ALTER TABLE documents ADD COLUMN headerText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE documents ADD COLUMN footerText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE documents ADD COLUMN showPageNumbers INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE documents ADD COLUMN attachmentsJson TEXT NOT NULL DEFAULT '[]'")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS document_versions (
                        id TEXT NOT NULL PRIMARY KEY,
                        documentId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        content TEXT NOT NULL,
                        richSpansJson TEXT NOT NULL,
                        label TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(documentId) REFERENCES documents(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_document_versions_documentId ON document_versions(documentId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_document_versions_createdAt ON document_versions(createdAt)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS dictionary_entries (
                        id TEXT NOT NULL PRIMARY KEY,
                        soninkeWord TEXT NOT NULL,
                        enTranslation TEXT NOT NULL,
                        frTranslation TEXT NOT NULL,
                        esTranslation TEXT NOT NULL,
                        arTranslation TEXT NOT NULL,
                        exampleSentence TEXT NOT NULL,
                        category TEXT NOT NULL,
                        pronunciationUri TEXT,
                        verificationStatus TEXT NOT NULL,
                        isFavorite INTEGER NOT NULL,
                        lastViewedAt INTEGER,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_dictionary_entries_soninkeWord ON dictionary_entries(soninkeWord)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_dictionary_entries_verificationStatus ON dictionary_entries(verificationStatus)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_dictionary_entries_isFavorite ON dictionary_entries(isFavorite)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS translation_history (
                        id TEXT NOT NULL PRIMARY KEY,
                        sourceLanguage TEXT NOT NULL,
                        targetLanguage TEXT NOT NULL,
                        sourceText TEXT NOT NULL,
                        translatedText TEXT NOT NULL,
                        isPlaceholder INTEGER NOT NULL,
                        isFavorite INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_translation_history_createdAt ON translation_history(createdAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_translation_history_isFavorite ON translation_history(isFavorite)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS learning_progress (
                        lessonId TEXT NOT NULL PRIMARY KEY,
                        completed INTEGER NOT NULL,
                        bestQuizScore INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS community_posts (
                        id TEXT NOT NULL PRIMARY KEY,
                        authorName TEXT NOT NULL,
                        category TEXT NOT NULL,
                        soninkeText TEXT NOT NULL,
                        translationNote TEXT NOT NULL,
                        languageCode TEXT NOT NULL,
                        likesCount INTEGER NOT NULL,
                        isLikedByMe INTEGER NOT NULL,
                        approvalStatus TEXT NOT NULL,
                        reportCount INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_community_posts_approvalStatus ON community_posts(approvalStatus)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_community_posts_createdAt ON community_posts(createdAt)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS community_comments (
                        id TEXT NOT NULL PRIMARY KEY,
                        postId TEXT NOT NULL,
                        authorName TEXT NOT NULL,
                        body TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(postId) REFERENCES community_posts(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_community_comments_postId ON community_comments(postId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_community_comments_createdAt ON community_comments(createdAt)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS content_reports (
                        id TEXT NOT NULL PRIMARY KEY,
                        postId TEXT NOT NULL,
                        reason TEXT NOT NULL,
                        status TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_content_reports_postId ON content_reports(postId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_content_reports_status ON content_reports(status)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS app_notifications (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        body TEXT NOT NULL,
                        isRead INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_app_notifications_createdAt ON app_notifications(createdAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_app_notifications_isRead ON app_notifications(isRead)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS admin_roles (
                        userEmail TEXT NOT NULL PRIMARY KEY,
                        role TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE dictionary_entries ADD COLUMN letter TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE dictionary_entries ADD COLUMN partOfSpeech TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE dictionary_entries ADD COLUMN homonym TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE dictionary_entries ADD COLUMN crossRef TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE dictionary_entries ADD COLUMN sourceUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE dictionary_entries ADD COLUMN isBundled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_dictionary_entries_letter ON dictionary_entries(letter)")
            }
        }

        @Volatile
        private var instance: SoninkeDatabase? = null

        fun getInstance(context: Context): SoninkeDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SoninkeDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { instance = it }
            }
        }
    }
}

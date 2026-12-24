package com.example.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val colorIndex: Int = 0
)

@Entity(
    tableName = "documents",
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("folderId"),
        Index("isDeleted"),
        Index("modifiedAt")
    ]
)
data class DocumentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val richSpansJson: String = "[]",
    val languageCode: String = "snk",
    val createdAt: Long = System.currentTimeMillis(),
    val modifiedAt: Long = System.currentTimeMillis(),
    val folderId: String? = null,
    val formatCode: String = "rich",
    val textAlignment: String = "start",
    val fontSizeSp: Float = 17f,
    val isFavorite: Boolean = false,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    // Phase 2 columns (defaulted cleanly in MIGRATION_1_2)
    @ColumnInfo(defaultValue = "sans") val fontFamily: String = "sans",
    @ColumnInfo(defaultValue = "") val headerText: String = "",
    @ColumnInfo(defaultValue = "") val footerText: String = "",
    @ColumnInfo(defaultValue = "1") val showPageNumbers: Boolean = true,
    @ColumnInfo(defaultValue = "[]") val attachmentsJson: String = "[]"
)

@Entity(
    tableName = "document_versions",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("documentId"), Index("createdAt")]
)
data class DocumentVersionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val documentId: String,
    val title: String,
    val content: String,
    val richSpansJson: String = "[]",
    val label: String = "Snapshot",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "dictionary_entries",
    indices = [
        Index("soninkeWord"),
        Index("verificationStatus"),
        Index("isFavorite"),
        Index("letter")
    ]
)
data class DictionaryEntryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val soninkeWord: String,
    val enTranslation: String = "",
    val frTranslation: String = "",
    val esTranslation: String = "",
    val arTranslation: String = "",
    val exampleSentence: String = "",
    val category: String = "General",
    val pronunciationUri: String? = null,
    // "VERIFIED" | "USER" | "UNVERIFIED"
    val verificationStatus: String = "USER",
    val isFavorite: Boolean = false,
    val lastViewedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    // Phase 4 lexicon metadata columns (defaulted cleanly in MIGRATION_3_4)
    @ColumnInfo(defaultValue = "") val letter: String = "",
    @ColumnInfo(defaultValue = "") val partOfSpeech: String = "",
    @ColumnInfo(defaultValue = "") val homonym: String = "",
    @ColumnInfo(defaultValue = "") val crossRef: String = "",
    @ColumnInfo(defaultValue = "") val sourceUrl: String = "",
    @ColumnInfo(defaultValue = "0") val isBundled: Boolean = false
)

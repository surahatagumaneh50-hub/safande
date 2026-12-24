package com.example

import android.content.Context
import android.content.Intent
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.DocumentBackupSerializer
import com.example.data.FormatSpan
import com.example.data.RichTextCodec
import com.example.database.DocumentEntity
import com.example.database.SoninkeDatabase
import com.example.export.DocumentExporter
import com.example.models.WritingLanguage
import com.example.repository.DocumentRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36]) // Pinned to 36 for Robolectric 4.16.1 compatibility
class ExampleRobolectricTest {
    private lateinit var context: Context
    private lateinit var database: SoninkeDatabase
    private lateinit var repository: DocumentRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, SoninkeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = DocumentRepository(
            database = database,
            documentDao = database.documentDao(),
            folderDao = database.folderDao(),
            versionDao = database.documentVersionDao()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun appNameMatchesSoninkeTextBrand() {
        assertEquals("Soninke Text", context.getString(R.string.app_name))
    }

    @Test
    fun imeServiceIsDeclaredInManifest() {
        val intent = Intent("android.view.InputMethod")
        intent.setPackage(context.packageName)
        val services = context.packageManager.queryIntentServices(intent, 0)
        assertTrue(
            "Expected SoninkeKeyboardService to be registered for InputMethod intent",
            services.any { it.serviceInfo.name.endsWith("SoninkeKeyboardService") }
        )
    }

    @Test
    fun richTextJsonRoundTripPreservesFlags() {
        val spans = listOf(
            FormatSpan(start = 0, end = 5, bold = true),
            FormatSpan(start = 6, end = 12, italic = true, underline = true)
        )
        val encoded = RichTextCodec.encodeSpans(spans)
        val decoded = RichTextCodec.decodeSpans(encoded, maxLength = 20)
        assertEquals(spans, decoded)
    }

    @Test
    fun phase2RichTextColorsAndAttachmentsRoundTrip() {
        val spans = listOf(
            FormatSpan(
                start = 0,
                end = 8,
                bold = true,
                strikethrough = true,
                textColorHex = "#FF1493",
                highlightColorHex = "#FEF08A"
            )
        )
        val decodedSpans = RichTextCodec.decodeSpans(RichTextCodec.encodeSpans(spans), maxLength = 20)
        assertEquals(spans, decodedSpans)

        val attachments = listOf(
            com.example.data.DocumentAttachment(
                id = "a1",
                type = com.example.data.AttachmentType.IMAGE,
                path = "/tmp/photo.jpg",
                label = "Photo 1"
            ),
            com.example.data.DocumentAttachment(
                id = "a2",
                type = com.example.data.AttachmentType.AUDIO,
                path = "/tmp/note.m4a",
                label = "Voice Note 1"
            )
        )
        val decodedAttachments = com.example.data.AttachmentCodec.decode(
            com.example.data.AttachmentCodec.encode(attachments)
        )
        assertEquals(attachments.size, decodedAttachments.size)
        assertEquals(com.example.data.AttachmentType.IMAGE, decodedAttachments[0].type)
        assertEquals(com.example.data.AttachmentType.AUDIO, decodedAttachments[1].type)
    }

    @Test
    fun roomPersistenceUnicodeAndRecycleBinWorkEndToEnd() = runTest {
        val folder = repository.createFolder("Heritage Notes").getOrThrow()
        val created = repository.createDocument(
            title = "Sooninke Ŋa Ɲama",
            content = "Test Arabic مرحبا • Français café • Español mañana",
            language = WritingLanguage.SONINKE,
            folderId = folder.id
        ).getOrThrow()

        val fetched = repository.getDocumentById(created.id)
        assertNotNull(fetched)
        assertEquals("Sooninke Ŋa Ɲama", fetched?.title)
        assertTrue(fetched?.content?.contains("مرحبا") == true)

        // Move to trash & restore
        repository.moveToTrash(created.id).getOrThrow()
        assertTrue(repository.activeDocuments.first().isEmpty())
        assertEquals(1, repository.deletedDocuments.first().size)

        repository.restoreFromTrash(created.id).getOrThrow()
        assertEquals(1, repository.activeDocuments.first().size)
    }

    @Test
    fun dictionaryRepositoryCrudFavoritesAndReviewQueueWork() = runTest {
        val dictRepo = com.example.repository.DictionaryRepository(database.dictionaryDao())
        val added = dictRepo.addEntry(
            soninkeWord = "Sooninke",
            enTranslation = "Soninke",
            frTranslation = "Soninké",
            verificationStatus = "UNVERIFIED"
        ).getOrThrow()

        assertEquals(1, dictRepo.allEntries.first().size)
        assertEquals(1, dictRepo.moderationQueue.first().size)

        dictRepo.toggleFavorite(added).getOrThrow()
        assertEquals(1, dictRepo.favorites.first().size)

        dictRepo.setVerificationStatus(added.id, "VERIFIED").getOrThrow()
        assertTrue(dictRepo.moderationQueue.first().isEmpty())

        dictRepo.deleteEntry(added.id).getOrThrow()
        assertTrue(dictRepo.allEntries.first().isEmpty())
    }

    @Test
    fun documentVersionHistorySnapshotAndDeleteWork() = runTest {
        val doc = repository.createDocument("Draft", "Initial text", WritingLanguage.SONINKE).getOrThrow()
        val snapshot = repository.saveVersionSnapshot(doc, "v1").getOrThrow()
        val versions = repository.observeVersions(doc.id).first()
        assertEquals(1, versions.size)
        assertEquals("v1", versions[0].label)

        repository.deleteVersionSnapshot(snapshot.id).getOrThrow()
        assertTrue(repository.observeVersions(doc.id).first().isEmpty())
    }

    @Test
    fun backupJsonRoundTripPreservesUnicodeFoldersAndPhase2Fields() = runTest {
        val folder = repository.createFolder("Arabic Docs").getOrThrow()
        val created = repository.createDocument(
            title = "رسالة",
            content = "السلام عليكم ŋ Ɲ",
            language = WritingLanguage.ARABIC,
            folderId = folder.id
        ).getOrThrow()
        repository.saveDocument(
            created.copy(fontFamily = "arabic", headerText = "SG Group", footerText = "Draft", showPageNumbers = false)
        ).getOrThrow()

        val original = repository.getAllForBackup()
        val json = DocumentBackupSerializer.serialize(original.folders, original.documents)
        val restored = DocumentBackupSerializer.deserialize(json).getOrThrow()

        assertEquals(1, restored.folders.size)
        assertEquals(1, restored.documents.size)
        assertEquals("رسالة", restored.documents[0].title)
        assertEquals("السلام عليكم ŋ Ɲ", restored.documents[0].content)
        assertEquals("arabic", restored.documents[0].fontFamily)
        assertEquals("SG Group", restored.documents[0].headerText)
        assertEquals("Draft", restored.documents[0].footerText)
        assertEquals(false, restored.documents[0].showPageNumbers)
    }

    @Test
    fun txtExportPreservesUnicodeSoninkeAndArabic() {
        val doc = DocumentEntity(
            id = "export-1",
            title = "Multilingual Export Ŋ",
            content = "Soninke: ŋ Ŋ ɲ Ɲ\nFrench: café résumé\nSpanish: mañana ¿cómo?\nArabic: مرحبا بالعالم",
            languageCode = "snk",
            headerText = "SG Header",
            footerText = "SG Footer"
        )

        val txtOut = ByteArrayOutputStream()
        val txtResult = DocumentExporter.writeTxt(txtOut, doc)
        assertTrue(txtResult.isSuccess)
        val txtContent = txtOut.toString(Charsets.UTF_8.name())
        assertTrue(txtContent.contains("Multilingual Export Ŋ"))
        assertTrue(txtContent.contains("ŋ Ŋ ɲ Ɲ"))
        assertTrue(txtContent.contains("مرحبا بالعالم"))
        assertTrue(txtContent.contains("SG Header"))
        assertTrue(txtContent.contains("SG Footer"))
    }

    @Test
    fun ecosystemRepositoryPersistsAllRedesignEntitiesEndToEnd() = runTest {
        val eco = com.example.repository.EcosystemRepository(
            translationDao = database.translationHistoryDao(),
            learningDao = database.learningProgressDao(),
            communityDao = database.communityDao(),
            notificationDao = database.notificationDao(),
            adminRoleDao = database.adminRoleDao()
        )

        // Translations
        val tr = com.example.database.TranslationHistoryEntity(
            sourceLanguage = "snk",
            targetLanguage = "en",
            sourceText = "Sooninke",
            translatedText = "Soninke",
            isPlaceholder = false
        )
        eco.saveTranslation(tr)
        assertEquals(1, eco.translationHistory.first().size)
        eco.setTranslationFavorite(tr.id, true)
        assertEquals(1, eco.favoriteTranslations.first().size)

        // Learning progress
        eco.markLessonCompleted("alpha_special", 90)
        val progress = eco.learningProgress.first()
        assertEquals(1, progress.size)
        assertEquals(90, progress[0].bestQuizScore)

        // Community post, like, comment, report & notification
        val post = eco.publishCommunityPost("Writer", "Expression", "Test ŋ", "Note").getOrThrow()
        assertEquals(1, eco.allCommunityPosts.first().size)
        assertEquals(1, eco.notifications.first().size)

        eco.togglePostLike(post)
        assertEquals(1, eco.allCommunityPosts.first()[0].likesCount)

        eco.addComment(post.id, "Reviewer", "Looks good")
        assertEquals(1, eco.observeComments(post.id).first().size)

        eco.reportPost(post.id, "Spelling check")
        assertEquals(1, eco.moderationPosts.first().size)
        val reports = eco.contentReports.first()
        assertEquals(1, reports.size)
        eco.resolveReport(reports[0].id)
        assertEquals("RESOLVED", eco.contentReports.first()[0].status)

        // Notifications read & clear
        eco.markAllNotificationsRead()
        assertTrue(eco.notifications.first().all { it.isRead })
        eco.clearNotifications()
        assertTrue(eco.notifications.first().isEmpty())

        // Admin roles
        eco.upsertAdminRole("mod@example.com", "MODERATOR")
        assertEquals(1, eco.adminRoles.first().size)
        eco.removeAdminRole("mod@example.com")
        assertTrue(eco.adminRoles.first().isEmpty())
    }
}

package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DictionaryTextFormatter
import com.example.database.AppNotificationEntity
import com.example.database.DictionaryEntryEntity
import com.example.database.DocumentEntity
import com.example.database.FolderEntity
import com.example.models.StorageStats
import com.example.models.WritingLanguage
import com.example.ui.components.DocumentRowCard
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.SoninkeLogoMark
import com.example.ui.theme.SgDarkNavy
import com.example.ui.theme.SgDeepPink
import com.example.ui.theme.SgSkyBlue
import com.example.voice.VoiceStudioManager
import java.util.Calendar

private data class QuickToolCard(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    displayName: String,
    appLanguage: WritingLanguage,
    recentDocuments: List<DocumentEntity>,
    folders: List<FolderEntity>,
    storageStats: StorageStats,
    dictionaryEntries: List<DictionaryEntryEntity>,
    favoriteWords: List<DictionaryEntryEntity>,
    recentlyUsedTools: List<String>,
    notifications: List<AppNotificationEntity>,
    isKeyboardEnabled: Boolean,
    onSelectAppLanguage: (WritingLanguage) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenKeyboard: () -> Unit,
    onOpenTranslate: () -> Unit,
    onOpenDictionary: () -> Unit,
    onOpenDocuments: () -> Unit,
    onOpenVoiceStudio: () -> Unit,
    onOpenLearning: () -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenSavedWords: () -> Unit,
    onCreateDocument: () -> Unit,
    onOpenDocument: (String) -> Unit,
    onToggleDocFavorite: (DocumentEntity) -> Unit,
    onToggleWordFavorite: (DictionaryEntryEntity) -> Unit,
    onMarkNotificationsRead: () -> Unit,
    onClearNotifications: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val inspection = LocalInspectionMode.current
    val voiceManager = remember { VoiceStudioManager(context) }
    DisposableEffect(Unit) {
        onDispose { voiceManager.release() }
    }

    var showLanguageMenu by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val unreadCount = remember(notifications) { notifications.count { !it.isRead } }
    val folderLookup = remember(folders) { folders.associate { it.id to it.name } }

    // Deterministic Daily Word chosen from defined Room dictionary entries, spread across the full alphabet.
    val dailyWord = remember(dictionaryEntries) {
        val defined = dictionaryEntries.filter {
            it.enTranslation.isNotBlank() || it.frTranslation.isNotBlank()
        }
        val pool = if (defined.isNotEmpty()) defined else dictionaryEntries
        if (pool.isEmpty()) null
        else {
            val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR).toLong()
            val index = ((dayOfYear * 2654435761L) and 0x7FFFFFFFL) % pool.size
            pool[index.toInt()]
        }
    }

    val dictCountLabel = remember(dictionaryEntries.size) {
        DictionaryTextFormatter.formatCount(dictionaryEntries.size)
    }

    val quickTools = remember(
        onOpenKeyboard, onOpenTranslate, onOpenDictionary, onOpenDocuments,
        onOpenVoiceStudio, onOpenLearning, onOpenCommunity, onOpenSavedWords,
        isKeyboardEnabled, dictCountLabel, storageStats.activeDocumentCount, favoriteWords.size
    ) {
        listOf(
            QuickToolCard("keyboard", "Smart Keyboard", if (isKeyboardEnabled) "Active IME ready" else "Enable system IME", Icons.Filled.Keyboard, SgSkyBlue, onOpenKeyboard),
            QuickToolCard("translate", "AI Translator", "5 languages", Icons.Filled.Translate, SgDeepPink, onOpenTranslate),
            QuickToolCard("dictionary", "Soninke Dictionary", "$dictCountLabel words", Icons.AutoMirrored.Filled.MenuBook, Color(0xFF6366F1), onOpenDictionary),
            QuickToolCard("editor", "Text Editor", "${storageStats.activeDocumentCount} documents", Icons.Filled.EditNote, Color(0xFF10B981), onOpenDocuments),
            QuickToolCard("voice", "Voice to Text", "Dictate & record", Icons.Filled.Mic, Color(0xFFF59E0B), onOpenVoiceStudio),
            QuickToolCard("learning", "Learn Soninke", "Lessons & quiz", Icons.Filled.School, Color(0xFF0EA5E9), onOpenLearning),
            QuickToolCard("community", "Community", "Share & preserve", Icons.Filled.Groups, Color(0xFFEC4899), onOpenCommunity),
            QuickToolCard("saved", "Saved Words", "${favoriteWords.size} favorites", Icons.Filled.Bookmark, Color(0xFF8B5CF6), onOpenSavedWords)
        )
    }

    val toolLabelMap = remember {
        mapOf(
            "keyboard" to ("Smart Keyboard" to Icons.Filled.Keyboard),
            "translate" to ("AI Translator" to Icons.Filled.Translate),
            "dictionary" to ("Dictionary" to Icons.AutoMirrored.Filled.MenuBook),
            "editor" to ("Text Editor" to Icons.Filled.EditNote),
            "voice" to ("Voice Studio" to Icons.Filled.Mic),
            "learning" to ("Learn Soninke" to Icons.Filled.School),
            "community" to ("Community" to Icons.Filled.Groups),
            "saved" to ("Saved Words" to Icons.Filled.Bookmark)
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header: Logo, Welcome, Language Selector, Notifications, Avatar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SoninkeLogoMark(size = 42.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "SONINKE",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "TEXT",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "Welcome, ${displayName.substringBefore(' ')}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showLanguageMenu = true }
                            .testTag("home_language_selector")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Language, contentDescription = "Language", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(appLanguage.shortBadge, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                    DropdownMenu(
                        expanded = showLanguageMenu,
                        onDismissRequest = { showLanguageMenu = false }
                    ) {
                        WritingLanguage.entries.forEach { lang ->
                            DropdownMenuItem(
                                text = { Text("${lang.displayName} (${lang.nativeName})") },
                                onClick = {
                                    onSelectAppLanguage(lang)
                                    showLanguageMenu = false
                                }
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { showNotificationsSheet = true },
                    modifier = Modifier.testTag("home_notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadCount > 0) {
                                Badge(containerColor = SgDeepPink, contentColor = Color.White) {
                                    Text(if (unreadCount > 9) "9+" else "$unreadCount")
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = "Notifications",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                ProfileAvatar(
                    size = 40.dp,
                    onClick = onOpenProfile,
                    modifier = Modifier.testTag("home_profile_avatar")
                )
            }
        }

        // Cultural Hero Banner with generated artwork
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(SgDarkNavy)
                    .testTag("home_hero_banner")
            ) {
                if (inspection) {
                    Image(
                        painter = painterResource(id = R.drawable.img_soninke_hero_1798127167723),
                        contentDescription = "Soninke cultural geometric illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AsyncImage(
                        model = R.drawable.img_soninke_hero_1798127167723,
                        contentDescription = "Soninke cultural geometric illustration",
                        placeholder = painterResource(id = R.drawable.img_soninke_hero_1798127167723),
                        error = painterResource(id = R.drawable.img_soninke_hero_1798127167723),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Readability scrim on the left
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to SgDarkNavy.copy(alpha = 0.94f),
                                0.58f to SgDarkNavy.copy(alpha = 0.72f),
                                1.0f to Color.Transparent
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = SgSkyBlue.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, SgSkyBlue.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = stringResource(R.string.brand_slogan_primary),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = SgSkyBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Column(modifier = Modifier.fillMaxWidth(0.74f)) {
                        Text(
                            text = stringResource(R.string.home_welcome_title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 2
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.home_welcome_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE0F2FE)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onCreateDocument,
                            colors = ButtonDefaults.buttonColors(containerColor = SgDeepPink, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("home_new_document_button")
                        ) {
                            Icon(Icons.Filled.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Write", fontWeight = FontWeight.Bold)
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onOpenKeyboard)
                                .testTag("home_keyboard_cta")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Keyboard, contentDescription = null, tint = SgSkyBlue, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Keyboard", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Daily Soninke Word Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_daily_word_card"),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SgSkyBlue.copy(alpha = 0.35f)),
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    SgSkyBlue.copy(alpha = 0.08f),
                                    SgDeepPink.copy(alpha = 0.05f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(SgDeepPink)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "DAILY SONINKE WORD",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (dailyWord != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val audio = dailyWord.pronunciationUri
                                        if (!audio.isNullOrBlank()) {
                                            voiceManager.playAudioFile(audio) {}.onFailure {
                                                onNotify("Recorded audio file not found")
                                            }
                                        } else {
                                            onNotify("No pronunciation audio attached yet. Record one in Dictionary or Voice Studio.")
                                        }
                                    },
                                    modifier = Modifier.testTag("daily_word_audio_button")
                                ) {
                                    Icon(
                                        Icons.Filled.VolumeUp,
                                        contentDescription = "Play pronunciation",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleWordFavorite(dailyWord) },
                                    modifier = Modifier.testTag("daily_word_favorite_button")
                                ) {
                                    Icon(
                                        imageVector = if (dailyWord.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                        contentDescription = "Favorite word",
                                        tint = if (dailyWord.isFavorite) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (dailyWord == null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Start your verified Soninke word bank",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "No unverified vocabulary is preloaded. Add your first verified word in Dictionary to feature it here every day.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        TextButton(
                            onClick = onOpenDictionary,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Add first word", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    } else {
                        Text(
                            text = dailyWord.soninkeWord,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val meta = listOfNotNull(
                            DictionaryTextFormatter.shortPos(dailyWord.partOfSpeech).takeIf { it.isNotBlank() },
                            DictionaryTextFormatter.primaryCategory(dailyWord.category).takeIf { it.isNotBlank() && it != "General" },
                            if (dailyWord.verificationStatus == "VERIFIED") "Verified" else dailyWord.verificationStatus.lowercase().replaceFirstChar { it.uppercase() }
                        ).joinToString(" • ")
                        if (meta.isNotBlank()) {
                            Text(meta, style = MaterialTheme.typography.labelSmall, color = SgDeepPink, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val meanings = listOfNotNull(
                            DictionaryTextFormatter.primaryDefinition(dailyWord.enTranslation).takeIf { it.isNotBlank() }?.let { "EN: $it" },
                            DictionaryTextFormatter.primaryDefinition(dailyWord.frTranslation).takeIf { it.isNotBlank() }?.let { "FR: $it" },
                            DictionaryTextFormatter.primaryDefinition(dailyWord.esTranslation).takeIf { it.isNotBlank() }?.let { "ES: $it" },
                            DictionaryTextFormatter.primaryDefinition(dailyWord.arTranslation).takeIf { it.isNotBlank() }?.let { "AR: $it" }
                        ).joinToString("   •   ")
                        Text(
                            text = meanings.ifBlank {
                                dailyWord.crossRef.takeIf { it.isNotBlank() }?.let { "See main entry: $it" }
                                    ?: "Open Dictionary to view full entry details."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        val firstExample = DictionaryTextFormatter.splitSegments(dailyWord.exampleSentence).firstOrNull()
                        if (!firstExample.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "“$firstExample”",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Quick Access Cards (8 Tools, 2-column grid)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Explore Platform", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = stringResource(R.string.brand_slogan_secondary),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                quickTools.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { tool ->
                            QuickAccessTile(
                                tool = tool,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Recently Used Tools
        if (recentlyUsedTools.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Recently Used Tools", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        recentlyUsedTools.forEach { toolId ->
                            val info = toolLabelMap[toolId] ?: return@forEach
                            val action = quickTools.firstOrNull { it.id == toolId }?.onClick ?: return@forEach
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(onClick = action)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(info.second, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Text(info.first, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Favorite Words strip
        if (favoriteWords.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Favorite, contentDescription = null, tint = SgDeepPink, modifier = Modifier.size(18.dp))
                            Text("Favorite Words", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = onOpenSavedWords) {
                            Text("See all")
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(favoriteWords.take(10), key = { it.id }) { word ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .width(156.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(onClick = onOpenDictionary)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        word.soninkeWord,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        word.enTranslation.ifBlank { word.frTranslation.ifBlank { word.category } },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Documents section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.section_recent_documents),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onOpenDocuments) {
                    Text("All (${storageStats.activeDocumentCount})")
                }
            }
        }

        if (recentDocuments.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.empty_recent_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Tap Write on the hero card to start a new offline document.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            items(recentDocuments.take(3), key = { it.id }) { doc ->
                DocumentRowCard(
                    document = doc,
                    folderName = doc.folderId?.let { folderLookup[it] },
                    onClick = { onOpenDocument(doc.id) },
                    onToggleFavorite = { onToggleDocFavorite(doc) }
                )
            }
        }
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(onDismissRequest = { showNotificationsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Notifications", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Row {
                        if (unreadCount > 0) {
                            IconButton(onClick = onMarkNotificationsRead) {
                                Icon(Icons.Filled.DoneAll, contentDescription = "Mark all read")
                            }
                        }
                        if (notifications.isNotEmpty()) {
                            IconButton(onClick = onClearNotifications) {
                                Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear notifications")
                            }
                        }
                    }
                }
                if (notifications.isEmpty()) {
                    Text(
                        "You're all caught up. Community contributions and moderation alerts appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    notifications.take(20).forEach { note ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = if (note.isRead) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(note.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(note.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun QuickAccessTile(
    tool: QuickToolCard,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = tool.onClick)
            .testTag("home_tool_${tool.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tool.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(tool.icon, contentDescription = null, tint = tool.accent, modifier = Modifier.size(19.dp))
            }
            Column {
                Text(
                    tool.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    tool.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

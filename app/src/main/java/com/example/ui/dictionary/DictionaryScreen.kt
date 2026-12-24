package com.example.ui.dictionary

import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material3.LinearProgressIndicator
import com.example.data.DictionaryTextFormatter
import com.example.database.DictionaryEntryEntity
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.theme.SgDeepPink
import com.example.utilities.TextUtilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@Composable
fun DictionaryScreen(
    allEntries: List<DictionaryEntryEntity>,
    favorites: List<DictionaryEntryEntity>,
    recentlyViewed: List<DictionaryEntryEntity>,
    moderationQueue: List<DictionaryEntryEntity>,
    isSeeding: Boolean = false,
    onAddEntry: (
        word: String, en: String, fr: String, es: String, ar: String,
        example: String, category: String, audioPath: String?, status: String
    ) -> Unit,
    onUpdateEntry: (DictionaryEntryEntity) -> Unit,
    onToggleFavorite: (DictionaryEntryEntity) -> Unit,
    onMarkViewed: (String) -> Unit,
    onSetStatus: (String, String) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedLetter by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<DictionaryEntryEntity?>(null) }
    var selectedEntry by remember { mutableStateOf<DictionaryEntryEntity?>(null) }
    var entryToDelete by remember { mutableStateOf<DictionaryEntryEntity?>(null) }

    var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var playingEntryId by remember { mutableStateOf<String?>(null) }

    fun stopAudio() {
        runCatching {
            activePlayer?.stop()
            activePlayer?.release()
        }
        activePlayer = null
        playingEntryId = null
    }

    fun playAudio(entry: DictionaryEntryEntity) {
        val path = entry.pronunciationUri ?: return
        stopAudio()
        runCatching {
            val mp = MediaPlayer().apply {
                if (path.startsWith("/")) {
                    setDataSource(path)
                } else {
                    setDataSource(context, Uri.parse(path))
                }
                setOnCompletionListener {
                    playingEntryId = null
                    it.release()
                    activePlayer = null
                }
                prepare()
                start()
            }
            activePlayer = mp
            playingEntryId = entry.id
        }.onFailure {
            onNotify("Could not play pronunciation audio")
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopAudio() }
    }

    val categoryChips = remember(allEntries) {
        val counts = HashMap<String, Int>()
        allEntries.forEach { entry ->
            entry.category.split(';')
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals("General", ignoreCase = true) }
                .forEach { cat -> counts[cat] = (counts[cat] ?: 0) + 1 }
        }
        val topCategories = counts.entries
            .sortedByDescending { it.value }
            .take(14)
            .map { it.key }
        listOf("All") + topCategories + listOf("General")
    }

    val filteredSource = remember(
        selectedTab, allEntries, favorites, recentlyViewed, moderationQueue,
        searchQuery, selectedCategory, selectedLetter
    ) {
        val source = when (selectedTab) {
            0 -> allEntries
            1 -> favorites
            2 -> recentlyViewed
            else -> moderationQueue
        }
        val q = searchQuery.trim().lowercase()
        source.filter { entry ->
            val matchesQuery = q.isEmpty() ||
                entry.soninkeWord.lowercase().contains(q) ||
                entry.enTranslation.lowercase().contains(q) ||
                entry.frTranslation.lowercase().contains(q) ||
                entry.esTranslation.lowercase().contains(q) ||
                entry.arTranslation.lowercase().contains(q) ||
                entry.category.lowercase().contains(q) ||
                entry.partOfSpeech.lowercase().contains(q) ||
                entry.crossRef.lowercase().contains(q)
            val matchesCategory = selectedCategory == "All" ||
                entry.category.split(';').any { it.trim().equals(selectedCategory, ignoreCase = true) }
            val matchesLetter = selectedLetter == null ||
                DictionaryTextFormatter.matchesLetter(entry, selectedLetter!!)
            matchesQuery && matchesCategory && matchesLetter
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
                Text("Soninke Dictionary", style = MaterialTheme.typography.headlineMedium)
                Text(
                    if (allEntries.isNotEmpty()) {
                        "${DictionaryTextFormatter.formatCount(allEntries.size)} offline entries • Soninke–EN–FR lexicon"
                    } else {
                        "Offline multilingual vocabulary • synced with Soninke Keyboard"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isSeeding) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search Soninke, EN, FR, ES, AR…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("dict_search_input")
            )

            SecondaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 16.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                val tabs = listOf(
                    "All (${DictionaryTextFormatter.formatCount(allEntries.size)})",
                    "Favorites (${favorites.size})",
                    "Recent (${recentlyViewed.size})",
                    "Review Queue (${moderationQueue.size})"
                )
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("dict_tab_$idx")
                    )
                }
            }

            // Category filter chips populated from the active dictionary entries
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categoryChips.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }

            // A–Z quick-jump strip
            val alphabet = remember { ('A'..'Z').map { it.toString() } + listOf("Ŋ", "Ɲ") }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = selectedLetter == null,
                    onClick = { selectedLetter = null },
                    label = { Text("A–Z") }
                )
                alphabet.forEach { letter ->
                    FilterChip(
                        selected = selectedLetter == letter,
                        onClick = { selectedLetter = if (selectedLetter == letter) null else letter },
                        label = { Text(letter) }
                    )
                }
            }

            if (filteredSource.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Filled.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        when {
                            isSeeding -> "Loading bundled Soninke dictionary…"
                            selectedTab == 1 -> "No favorite entries yet"
                            selectedTab == 2 -> "No recently viewed words"
                            selectedTab == 3 -> "Review queue is empty"
                            searchQuery.isNotBlank() || selectedCategory != "All" || selectedLetter != null -> "No matching entries found"
                            else -> "Your offline dictionary is ready"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        when {
                            isSeeding -> "Importing 6,377 offline Soninke–English–French entries for instant search and keyboard suggestions."
                            selectedTab == 3 -> "Entries marked UNVERIFIED appear here for local review before marking them VERIFIED."
                            searchQuery.isNotBlank() || selectedCategory != "All" || selectedLetter != null -> "Try clearing your search or changing the letter/category filter."
                            else -> "Tap + to add custom vocabulary with EN, FR, ES, and AR translations."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                                Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Showing ${DictionaryTextFormatter.formatCount(filteredSource.size)} offline entries. Words saved here automatically feed Soninke Keyboard suggestions.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    items(filteredSource, key = { it.id }) { entry ->
                        DictionaryEntryCard(
                            entry = entry,
                            isPlaying = playingEntryId == entry.id,
                            onClick = {
                                onMarkViewed(entry.id)
                                selectedEntry = entry
                            },
                            onToggleFavorite = { onToggleFavorite(entry) },
                            onPlayClick = {
                                if (playingEntryId == entry.id) stopAudio() else playAudio(entry)
                            }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("dict_fab_add")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Add dictionary word")
        }
    }

    if (showAddDialog) {
        DictionaryEntryEditorDialog(
            initialEntry = null,
            onSave = { word, en, fr, es, ar, ex, cat, audio, status ->
                onAddEntry(word, en, fr, es, ar, ex, cat, audio, status)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    editingEntry?.let { entry ->
        DictionaryEntryEditorDialog(
            initialEntry = entry,
            onSave = { word, en, fr, es, ar, ex, cat, audio, status ->
                onUpdateEntry(
                    entry.copy(
                        soninkeWord = word,
                        enTranslation = en,
                        frTranslation = fr,
                        esTranslation = es,
                        arTranslation = ar,
                        exampleSentence = ex,
                        category = cat,
                        pronunciationUri = audio,
                        verificationStatus = status
                    )
                )
                editingEntry = null
                selectedEntry = null
            },
            onDismiss = { editingEntry = null }
        )
    }

    selectedEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { selectedEntry = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val heading = if (entry.homonym.isNotBlank()) "${entry.soninkeWord} (${entry.homonym})" else entry.soninkeWord
                    Text(heading, modifier = Modifier.weight(1f))
                    VerificationBadge(entry.verificationStatus)
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val metaParts = listOfNotNull(
                        entry.partOfSpeech.takeIf { it.isNotBlank() },
                        entry.category.takeIf { it.isNotBlank() }?.let { "Category: $it" }
                    )
                    if (metaParts.isNotEmpty()) {
                        Text(
                            metaParts.joinToString("  •  "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (entry.crossRef.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        ) {
                            Text(
                                "See main entry: ${entry.crossRef}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    if (entry.enTranslation.isNotBlank()) TranslationBlock("EN", entry.enTranslation)
                    if (entry.frTranslation.isNotBlank()) TranslationBlock("FR", entry.frTranslation)
                    if (entry.esTranslation.isNotBlank()) TranslationBlock("ES", entry.esTranslation)
                    if (entry.arTranslation.isNotBlank()) TranslationBlock("AR", entry.arTranslation)
                    val examples = DictionaryTextFormatter.splitSegments(entry.exampleSentence)
                    if (examples.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Examples (Soninke)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        examples.forEach { ex ->
                            Text("• $ex", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (!entry.pronunciationUri.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { if (playingEntryId == entry.id) stopAudio() else playAudio(entry) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(if (playingEntryId == entry.id) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (playingEntryId == entry.id) "Stop Pronunciation" else "Play Pronunciation")
                        }
                    }
                    HorizontalDivider()
                    Text("Local Review Status", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("VERIFIED", "USER", "UNVERIFIED").forEach { status ->
                            FilterChip(
                                selected = entry.verificationStatus == status,
                                onClick = {
                                    onSetStatus(entry.id, status)
                                    selectedEntry = entry.copy(verificationStatus = status)
                                },
                                label = { Text(status) }
                            )
                        }
                    }
                    val footer = if (entry.isBundled && entry.sourceUrl.isNotBlank()) {
                        "Source: Soninke Lexicon (offline)"
                    } else {
                        "Updated ${TextUtilities.formatTimestamp(entry.updatedAt)}"
                    }
                    Text(
                        footer,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        entryToDelete = entry
                        selectedEntry = null
                    }) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = {
                        editingEntry = entry
                        selectedEntry = null
                    }) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit")
                    }
                    Button(onClick = { selectedEntry = null }) { Text("Done") }
                }
            }
        )
    }

    entryToDelete?.let { entry ->
        ConfirmActionDialog(
            title = "Delete \"${entry.soninkeWord}\"?",
            message = "This removes the entry from your offline Soninke dictionary.",
            confirmLabel = "Delete",
            isDestructive = true,
            onDismiss = { entryToDelete = null },
            onConfirm = {
                onDeleteEntry(entry.id)
                entryToDelete = null
            }
        )
    }
}

@Composable
private fun DictionaryEntryCard(
    entry: DictionaryEntryEntity,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlayClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val heading = if (entry.homonym.isNotBlank()) "${entry.soninkeWord} ${entry.homonym}" else entry.soninkeWord
                    Text(heading, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    VerificationBadge(entry.verificationStatus)
                }
                val summary = listOfNotNull(
                    DictionaryTextFormatter.primaryDefinition(entry.enTranslation).takeIf { it.isNotBlank() }?.let { "EN: $it" },
                    DictionaryTextFormatter.primaryDefinition(entry.frTranslation).takeIf { it.isNotBlank() }?.let { "FR: $it" },
                    DictionaryTextFormatter.primaryDefinition(entry.esTranslation).takeIf { it.isNotBlank() }?.let { "ES: $it" },
                    DictionaryTextFormatter.primaryDefinition(entry.arTranslation).takeIf { it.isNotBlank() }?.let { "AR: $it" }
                ).joinToString("  •  ").ifBlank {
                    entry.crossRef.takeIf { it.isNotBlank() }?.let { "→ See main entry: $it" }.orEmpty()
                }
                if (summary.isNotBlank()) {
                    Text(
                        summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val tags = listOfNotNull(
                    DictionaryTextFormatter.shortPos(entry.partOfSpeech).takeIf { it.isNotBlank() },
                    DictionaryTextFormatter.primaryCategory(entry.category).takeIf { it.isNotBlank() }
                ).distinct().joinToString("  •  ")
                Text(tags.ifBlank { "General" }, style = MaterialTheme.typography.labelSmall, color = SgDeepPink)
            }
            if (!entry.pronunciationUri.isNullOrBlank()) {
                IconButton(onClick = onPlayClick) {
                    Icon(
                        if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = "Play pronunciation",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (entry.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = "Toggle favorite",
                    tint = if (entry.isFavorite) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun VerificationBadge(status: String) {
    val (bg, fg, label) = when (status.uppercase()) {
        "VERIFIED" -> Triple(Color(0xFF10B981).copy(alpha = 0.16f), Color(0xFF047857), "Verified")
        "UNVERIFIED" -> Triple(Color(0xFFF59E0B).copy(alpha = 0.18f), Color(0xFFB45309), "Unverified")
        else -> Triple(Color(0xFF38BDF8).copy(alpha = 0.18f), Color(0xFF0369A1), "User")
    }
    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (status.equals("VERIFIED", ignoreCase = true)) {
                Icon(Icons.Filled.Verified, contentDescription = null, tint = fg, modifier = Modifier.size(11.dp))
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TranslationBlock(badge: String, value: String) {
    val lines = remember(value) { DictionaryTextFormatter.splitSegments(value) }
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primaryContainer) {
            Text(
                badge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            lines.forEachIndexed { idx, line ->
                Text(
                    text = if (idx == 0) line else "• $line",
                    style = if (idx == 0) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
                    color = if (idx == 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DictionaryEntryEditorDialog(
    initialEntry: DictionaryEntryEntity?,
    onSave: (
        word: String, en: String, fr: String, es: String, ar: String,
        example: String, category: String, audioPath: String?, status: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var word by remember { mutableStateOf(initialEntry?.soninkeWord.orEmpty()) }
    var en by remember { mutableStateOf(initialEntry?.enTranslation.orEmpty()) }
    var fr by remember { mutableStateOf(initialEntry?.frTranslation.orEmpty()) }
    var es by remember { mutableStateOf(initialEntry?.esTranslation.orEmpty()) }
    var ar by remember { mutableStateOf(initialEntry?.arTranslation.orEmpty()) }
    var example by remember { mutableStateOf(initialEntry?.exampleSentence.orEmpty()) }
    var category by remember { mutableStateOf(initialEntry?.category ?: "General") }
    var audioPath by remember { mutableStateOf(initialEntry?.pronunciationUri) }
    var status by remember { mutableStateOf(initialEntry?.verificationStatus ?: "USER") }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val copied = withContext(Dispatchers.IO) {
                    runCatching {
                        val dir = File(context.filesDir, "pronunciations").apply { mkdirs() }
                        val target = File(dir, "pron_${UUID.randomUUID()}.m4a")
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            target.outputStream().use { output -> input.copyTo(output) }
                        }
                        target.absolutePath
                    }.getOrNull()
                }
                if (copied != null) audioPath = copied
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialEntry == null) "Add Dictionary Entry" else "Edit Entry") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = word,
                    onValueChange = { word = it },
                    label = { Text("Soninke word *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dict_entry_word_input")
                )
                OutlinedTextField(value = en, onValueChange = { en = it }, label = { Text("English translation") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = fr, onValueChange = { fr = it }, label = { Text("French translation") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = es, onValueChange = { es = it }, label = { Text("Spanish translation") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ar, onValueChange = { ar = it }, label = { Text("Arabic translation") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = example, onValueChange = { example = it }, label = { Text("Example sentence") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category (e.g. Noun, Verb)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                OutlinedButton(
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (audioPath == null) "Attach pronunciation audio" else "Pronunciation audio attached ✓")
                }

                Text("Status", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("USER", "UNVERIFIED", "VERIFIED").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = word.trim().isNotEmpty(),
                onClick = {
                    onSave(word.trim(), en.trim(), fr.trim(), es.trim(), ar.trim(), example.trim(), category.trim().ifEmpty { "General" }, audioPath, status)
                },
                modifier = Modifier.testTag("dict_entry_save_button")
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

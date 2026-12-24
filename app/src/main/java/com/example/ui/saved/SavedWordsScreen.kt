package com.example.ui.saved

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DictionaryTextFormatter
import com.example.database.DictionaryEntryEntity
import com.example.database.TranslationHistoryEntity
import com.example.ui.theme.SgDeepPink
import com.example.ui.theme.SgSkyBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedWordsScreen(
    favoriteWords: List<DictionaryEntryEntity>,
    favoriteTranslations: List<TranslationHistoryEntity>,
    onUnfavoriteWord: (DictionaryEntryEntity) -> Unit,
    onUnfavoriteTranslation: (String) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Saved Words", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("saved_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Words (${favoriteWords.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Translations (${favoriteTranslations.size})") }
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedTab == 0) {
                    if (favoriteWords.isEmpty()) {
                        item {
                            Text(
                                "Star words in the Soninke Dictionary to keep them handy here offline.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(favoriteWords, key = { it.id }) { word ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(word.soninkeWord, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        val meanings = listOfNotNull(
                                            DictionaryTextFormatter.primaryDefinition(word.enTranslation).takeIf { it.isNotBlank() }?.let { "EN: $it" },
                                            DictionaryTextFormatter.primaryDefinition(word.frTranslation).takeIf { it.isNotBlank() }?.let { "FR: $it" },
                                            DictionaryTextFormatter.primaryDefinition(word.esTranslation).takeIf { it.isNotBlank() }?.let { "ES: $it" },
                                            DictionaryTextFormatter.primaryDefinition(word.arTranslation).takeIf { it.isNotBlank() }?.let { "AR: $it" }
                                        ).joinToString(" • ")
                                        if (meanings.isNotBlank()) {
                                            Text(meanings, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    IconButton(onClick = { onUnfavoriteWord(word) }) {
                                        Icon(Icons.Filled.Star, contentDescription = "Remove favorite", tint = Color(0xFFF59E0B))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (favoriteTranslations.isEmpty()) {
                        item {
                            Text(
                                "Bookmark translations in AI Translator to save them for quick offline access.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(favoriteTranslations, key = { it.id }) { item ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${item.sourceLanguage.uppercase()} → ${item.targetLanguage.uppercase()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SgSkyBlue,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(item.sourceText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(item.translatedText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onUnfavoriteTranslation(item.id) }) {
                                        Icon(Icons.Filled.BookmarkRemove, contentDescription = "Remove saved", tint = SgDeepPink)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

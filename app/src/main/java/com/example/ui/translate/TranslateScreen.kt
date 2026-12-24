package com.example.ui.translate

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiRequest
import com.example.ai.AiTask
import com.example.ai.UnconfiguredAiWritingProvider
import com.example.data.DictionaryTextFormatter
import com.example.database.DictionaryEntryEntity
import com.example.database.TranslationHistoryEntity
import com.example.export.QuoteImageExporter
import com.example.models.WritingLanguage
import com.example.ui.theme.SgDarkNavy
import com.example.ui.theme.SgDeepPink
import com.example.ui.theme.SgSkyBlue
import com.example.voice.VoiceStudioManager
import kotlinx.coroutines.launch

@Composable
fun TranslateScreen(
    dictionaryEntries: List<DictionaryEntryEntity>,
    history: List<TranslationHistoryEntity>,
    onSaveTranslation: (TranslationHistoryEntity) -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    onDeleteTranslation: (String) -> Unit,
    onClearHistory: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val aiProvider = remember { UnconfiguredAiWritingProvider() }
    val voiceManager = remember { VoiceStudioManager(context) }

    DisposableEffect(Unit) {
        voiceManager.initTts {}
        onDispose { voiceManager.release() }
    }

    var sourceLang by remember { mutableStateOf(WritingLanguage.SONINKE) }
    var targetLang by remember { mutableStateOf(WritingLanguage.ENGLISH) }
    var inputText by remember { mutableStateOf("") }
    var activeResult by remember { mutableStateOf<TranslationHistoryEntity?>(null) }
    var statusExplanation by remember { mutableStateOf<String?>(null) }
    var showSourceMenu by remember { mutableStateOf(false) }
    var showTargetMenu by remember { mutableStateOf(false) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
            }
        }
    }

    fun lookupLocalDictionary(
        query: String,
        from: WritingLanguage,
        to: WritingLanguage
    ): String? {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return null
        val match = dictionaryEntries.firstOrNull { entry ->
            when (from) {
                WritingLanguage.SONINKE -> entry.soninkeWord.trim().lowercase() == q
                WritingLanguage.ENGLISH -> DictionaryTextFormatter.searchableSenses(entry.enTranslation).any { it == q }
                WritingLanguage.FRENCH -> DictionaryTextFormatter.searchableSenses(entry.frTranslation).any { it == q }
                WritingLanguage.SPANISH -> DictionaryTextFormatter.searchableSenses(entry.esTranslation).any { it == q }
                WritingLanguage.ARABIC -> DictionaryTextFormatter.searchableSenses(entry.arTranslation).any { it == q }
            }
        } ?: return null

        val out = when (to) {
            WritingLanguage.SONINKE -> match.soninkeWord
            WritingLanguage.ENGLISH -> DictionaryTextFormatter.primaryDefinition(match.enTranslation)
            WritingLanguage.FRENCH -> DictionaryTextFormatter.primaryDefinition(match.frTranslation)
            WritingLanguage.SPANISH -> DictionaryTextFormatter.primaryDefinition(match.esTranslation)
            WritingLanguage.ARABIC -> DictionaryTextFormatter.primaryDefinition(match.arTranslation)
        }
        return out.takeIf { it.isNotBlank() }
    }

    fun runTranslate() {
        val clean = inputText.trim()
        if (clean.isEmpty()) {
            onNotify("Enter text to translate")
            return
        }
        val verifiedMatch = lookupLocalDictionary(clean, sourceLang, targetLang)
        if (verifiedMatch != null) {
            val item = TranslationHistoryEntity(
                sourceLanguage = sourceLang.code,
                targetLanguage = targetLang.code,
                sourceText = clean,
                translatedText = verifiedMatch,
                isPlaceholder = false
            )
            activeResult = item
            statusExplanation = "Matched directly from your local verified Soninke Dictionary."
            onSaveTranslation(item)
        } else {
            scope.launch {
                val res = aiProvider.execute(
                    AiRequest(
                        task = AiTask.TRANSLATE,
                        sourceText = clean,
                        sourceLanguage = sourceLang,
                        targetLanguage = targetLang
                    )
                )
                res.onSuccess { suggestion ->
                    val item = TranslationHistoryEntity(
                        sourceLanguage = sourceLang.code,
                        targetLanguage = targetLang.code,
                        sourceText = clean,
                        translatedText = suggestion.proposedText,
                        isPlaceholder = suggestion.isPlaceholder
                    )
                    activeResult = item
                    statusExplanation = suggestion.explanation
                    onSaveTranslation(item)
                }.onFailure {
                    onNotify("Translation preview failed: ${it.message}")
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("AI Translator", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Instant local dictionary lookup + AI backend preview",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Honest provider notice
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, SgSkyBlue.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Cloud AI translation is not enabled in this offline build (no API key embedded). Exact words in your local Dictionary translate offline; other phrases show a clearly labeled placeholder preview.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Language pair selector
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        FilterChip(
                            selected = true,
                            onClick = { showSourceMenu = true },
                            label = {
                                Text(
                                    "${sourceLang.shortBadge} • ${sourceLang.displayName}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("translate_source_lang")
                        )
                        DropdownMenu(expanded = showSourceMenu, onDismissRequest = { showSourceMenu = false }) {
                            WritingLanguage.entries.forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text("${lang.displayName} (${lang.nativeName})") },
                                    onClick = {
                                        sourceLang = lang
                                        showSourceMenu = false
                                    }
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            val tmp = sourceLang
                            sourceLang = targetLang
                            targetLang = tmp
                            val prev = activeResult
                            if (prev != null && !prev.isPlaceholder) {
                                inputText = prev.translatedText
                            }
                        },
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(SgSkyBlue, SgDeepPink)))
                            .testTag("translate_swap_button")
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = "Swap languages", tint = Color.White)
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        FilterChip(
                            selected = true,
                            onClick = { showTargetMenu = true },
                            label = {
                                Text(
                                    "${targetLang.shortBadge} • ${targetLang.displayName}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("translate_target_lang")
                        )
                        DropdownMenu(expanded = showTargetMenu, onDismissRequest = { showTargetMenu = false }) {
                            WritingLanguage.entries.forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text("${lang.displayName} (${lang.nativeName})") },
                                    onClick = {
                                        targetLang = lang
                                        showTargetMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Source text card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Type a ${sourceLang.displayName} word or sentence…") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth().testTag("translate_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row {
                            IconButton(
                                onClick = {
                                    val cap = voiceManager.checkSttAvailability(sourceLang)
                                    if (!cap.isAvailable) {
                                        onNotify(cap.note)
                                    } else {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, VoiceStudioManager.localeFor(sourceLang).toLanguageTag())
                                        }
                                        runCatching { speechLauncher.launch(intent) }
                                            .onFailure { onNotify("Speech service could not be launched") }
                                    }
                                },
                                modifier = Modifier.testTag("translate_mic_button")
                            ) {
                                Icon(Icons.Filled.Mic, contentDescription = "Voice input", tint = SgSkyBlue)
                            }
                            if (inputText.isNotEmpty()) {
                                IconButton(onClick = {
                                    inputText = ""
                                    activeResult = null
                                    statusExplanation = null
                                }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear text")
                                }
                            }
                        }

                        Button(
                            onClick = { runTranslate() },
                            colors = ButtonDefaults.buttonColors(containerColor = SgDeepPink, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("translate_submit_button")
                        ) {
                            Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Translate", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Translation result card
        val current = activeResult
        if (current != null) {
            item {
                val isFav = history.firstOrNull { it.id == current.id }?.isFavorite ?: current.isFavorite
                Surface(
                    modifier = Modifier.fillMaxWidth().testTag("translate_result_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = SgDarkNavy,
                    border = BorderStroke(
                        1.5.dp,
                        Brush.linearGradient(listOf(SgSkyBlue, SgDeepPink))
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (current.isPlaceholder) SgDeepPink.copy(alpha = 0.25f) else Color(0xFF10B981).copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = if (current.isPlaceholder) "Placeholder Preview" else "Verified Local Match",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (current.isPlaceholder) Color(0xFFFBCFE8) else Color(0xFF6EE7B7),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "${sourceLang.shortBadge} → ${targetLang.shortBadge}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SgSkyBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = current.translatedText,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )

                        statusExplanation?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1)
                            )
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("translation", current.translatedText))
                                onNotify("Copied to clipboard")
                            }) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", tint = Color.White)
                            }
                            IconButton(onClick = {
                                val cap = voiceManager.checkTtsLanguage(targetLang)
                                if (!cap.isAvailable) onNotify(cap.note)
                                else voiceManager.speak(current.translatedText, targetLang, 1.0f)
                                    .onFailure { onNotify(it.message ?: "Speech unavailable") }
                            }) {
                                Icon(Icons.Filled.VolumeUp, contentDescription = "Listen", tint = SgSkyBlue)
                            }
                            IconButton(onClick = {
                                onToggleFavorite(current.id, !isFav)
                                activeResult = current.copy(isFavorite = !isFav)
                            }) {
                                Icon(
                                    imageVector = if (isFav) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = "Save favorite",
                                    tint = if (isFav) SgDeepPink else Color.White
                                )
                            }
                            IconButton(onClick = {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "${current.sourceText}\n→ ${current.translatedText}\n\nSONINKE TEXT • SG GROUP")
                                }
                                context.startActivity(Intent.createChooser(share, "Share translation"))
                            }) {
                                Icon(Icons.Filled.Share, contentDescription = "Share text", tint = Color.White)
                            }
                            IconButton(onClick = {
                                QuoteImageExporter.renderAndShareQuote(
                                    context = context,
                                    quoteText = current.translatedText,
                                    subtitle = current.sourceText,
                                    accentStyle = 1
                                ).onFailure { onNotify("Could not create quote card: ${it.message}") }
                            }) {
                                Icon(Icons.Filled.Image, contentDescription = "Share as image", tint = SgSkyBlue)
                            }
                        }
                    }
                }
            }
        }

        // Translation History
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("History (${history.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (history.any { !it.isFavorite }) {
                    TextButton(onClick = onClearHistory) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear")
                    }
                }
            }
        }

        if (history.isEmpty()) {
            item {
                Text(
                    "Your recent translations will appear here offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(history.take(25), key = { it.id }) { item ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${item.sourceLanguage.uppercase()} → ${item.targetLanguage.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SgSkyBlue,
                                    fontWeight = FontWeight.Bold
                                )
                                if (item.isPlaceholder) {
                                    Text(
                                        "Preview",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SgDeepPink
                                    )
                                }
                            }
                            Text(item.sourceText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.translatedText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onToggleFavorite(item.id, !item.isFavorite) }) {
                            Icon(
                                if (item.isFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = "Toggle saved",
                                tint = if (item.isFavorite) SgDeepPink else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteTranslation(item.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

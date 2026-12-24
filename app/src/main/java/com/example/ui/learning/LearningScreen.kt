package com.example.ui.learning

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DictionaryTextFormatter
import com.example.database.DictionaryEntryEntity
import com.example.database.LearningProgressEntity
import com.example.ui.theme.SgDarkNavy
import com.example.ui.theme.SgDeepPink
import com.example.ui.theme.SgSkyBlue

private data class LessonModule(
    val id: String,
    val title: String,
    val category: String,
    val level: String,
    val summary: String,
    val sampleChars: List<String> = emptyList()
)

private val learningModules = listOf(
    LessonModule("alpha_special", "Soninke Special Letters", "Alphabet", "Beginner", "Practice typing Ŋ/ŋ and Ɲ/ɲ cleanly using the Smart Soninke Keyboard. Verify local orthography preferences with native specialists.", listOf("ŋ", "Ŋ", "ɲ", "Ɲ", "ñ", "Ñ")),
    LessonModule("alpha_vowels", "Vowel Length & Accents", "Alphabet", "Beginner", "Explore extended vowel glyphs available in the configurable keyboard special-character strip.", listOf("é", "è", "ë", "à", "ó", "ú", "í")),
    LessonModule("vocab_bank", "Personal Vocabulary Review", "Vocabulary", "Beginner", "Review words you have verified and saved inside your offline Soninke Dictionary.", emptyList()),
    LessonModule("grammar_notes", "Grammar Study Workspace", "Grammar", "Intermediate", "Author and verify grammar rules with community teachers using Text Editor folders.", emptyList()),
    LessonModule("reading_docs", "Reading Practice", "Reading", "Intermediate", "Re-read your saved Soninke stories, poems, and documents in distraction-free Full Screen mode.", emptyList()),
    LessonModule("writing_drill", "Guided Writing Drill", "Writing", "Advanced", "Switch between Latin and Ajami scripts and compose paragraphs with custom keyboard shortcuts.", emptyList()),
    LessonModule("pronunciation_lab", "Pronunciation Recording Lab", "Pronunciation", "Advanced", "Attach real native speaker audio recordings inside Dictionary entries to master tone and cadence.", emptyList())
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LearningScreen(
    dictionaryEntries: List<DictionaryEntryEntity>,
    progressList: List<LearningProgressEntity>,
    onMarkLessonCompleted: (String, Int) -> Unit,
    onOpenDictionary: () -> Unit,
    onNavigateBack: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedLevel by remember { mutableStateOf("All") }
    var quizActive by remember { mutableStateOf(false) }
    var quizIndex by remember { mutableIntStateOf(0) }
    var quizScore by remember { mutableIntStateOf(0) }

    val progressMap = remember(progressList) { progressList.associateBy { it.lessonId } }
    val completedCount = remember(progressList) { progressList.count { it.completed } }
    val visibleModules = remember(selectedLevel) {
        if (selectedLevel == "All") learningModules else learningModules.filter { it.level == selectedLevel }
    }

    val quizEligible = remember(dictionaryEntries) {
        dictionaryEntries.filter { entry ->
            val en = DictionaryTextFormatter.primaryDefinition(entry.enTranslation)
            val fr = DictionaryTextFormatter.primaryDefinition(entry.frTranslation)
            val gloss = en.ifBlank { fr }
            !entry.soninkeWord.startsWith("-") && gloss.length in 2..48
        }
    }
    var quizSeed by remember { mutableIntStateOf(0) }
    val quizRound = remember(quizEligible, quizSeed) {
        if (quizEligible.size < 2) emptyList()
        else quizEligible.shuffled(kotlin.random.Random(quizSeed)).take(5)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Learn Soninke", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("learning_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Progress Hero Card
            item {
                val ratio = if (learningModules.isEmpty()) 0f else completedCount.toFloat() / learningModules.size
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = SgDarkNavy,
                    border = BorderStroke(1.dp, Brush.linearGradient(listOf(SgSkyBlue, SgDeepPink)))
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.School, contentDescription = null, tint = SgSkyBlue, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Your Learning Progress", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                                Text(
                                    "$completedCount of ${learningModules.size} modules completed • ${DictionaryTextFormatter.formatCount(dictionaryEntries.size)} words in bank",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFBAE6FD)
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { ratio.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)),
                            color = SgDeepPink,
                            trackColor = Color.White.copy(alpha = 0.16f)
                        )
                    }
                }
            }

            // Interactive Vocabulary Quiz (strictly from real user dictionary — never invented words)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, SgDeepPink.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Quiz, contentDescription = null, tint = SgDeepPink)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Vocabulary Quiz", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        if (quizEligible.size < 2) {
                            Text(
                                "Add at least 2 verified words with English or French translations in Dictionary to unlock personalized quizzes. No unverified vocabulary is preloaded.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(onClick = onOpenDictionary) {
                                Text("Open Dictionary")
                            }
                        } else if (!quizActive) {
                            Text(
                                "Practice with ${DictionaryTextFormatter.formatCount(quizEligible.size)} verified words from your offline dictionary.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    quizSeed += 1
                                    quizActive = true
                                    quizIndex = 0
                                    quizScore = 0
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SgDeepPink),
                                modifier = Modifier.testTag("start_quiz_button")
                            ) {
                                Text("Start Quiz", fontWeight = FontWeight.Bold)
                            }
                        } else if (quizIndex >= quizRound.size) {
                            val total = quizRound.size
                            val pct = if (total == 0) 0 else (quizScore * 100) / total
                            Text("Quiz complete! Score: $quizScore / $total ($pct%)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    onMarkLessonCompleted("vocab_bank", pct)
                                    quizActive = false
                                }) {
                                    Text("Save Score")
                                }
                                OutlinedButton(onClick = { quizActive = false }) { Text("Close") }
                            }
                        } else {
                            val current = quizRound[quizIndex]
                            val meaning = DictionaryTextFormatter.primaryDefinition(current.enTranslation)
                                .ifBlank { DictionaryTextFormatter.primaryDefinition(current.frTranslation) }
                            val options = remember(quizIndex, quizSeed, quizEligible) {
                                val distractors = quizEligible
                                    .asSequence()
                                    .filter { it.id != current.id }
                                    .map {
                                        DictionaryTextFormatter.primaryDefinition(it.enTranslation)
                                            .ifBlank { DictionaryTextFormatter.primaryDefinition(it.frTranslation) }
                                    }
                                    .filter { it.isNotBlank() && it != meaning }
                                    .distinct()
                                    .toList()
                                    .shuffled(kotlin.random.Random(quizSeed * 31 + quizIndex))
                                    .take(3)
                                (listOf(meaning) + distractors).shuffled(kotlin.random.Random(quizSeed * 17 + quizIndex))
                            }
                            Text(
                                "Question ${quizIndex + 1}/${quizRound.size}: What matches “${current.soninkeWord}”?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                options.forEach { option ->
                                    OutlinedButton(
                                        onClick = {
                                            if (option == meaning) {
                                                quizScore += 1
                                                onNotify("Correct!")
                                            } else {
                                                onNotify("Answer: $meaning")
                                            }
                                            quizIndex += 1
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(option)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Level filter chips
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All", "Beginner", "Intermediate", "Advanced").forEach { lvl ->
                        FilterChip(
                            selected = selectedLevel == lvl,
                            onClick = { selectedLevel = lvl },
                            label = { Text(lvl) }
                        )
                    }
                }
            }

            // Modules list
            items(visibleModules, key = { it.id }) { mod ->
                val done = progressMap[mod.id]?.completed == true
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (done) Color(0xFF10B981).copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(8.dp), color = SgSkyBlue.copy(alpha = 0.14f)) {
                                    Text(mod.category, style = MaterialTheme.typography.labelSmall, color = SgSkyBlue, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                }
                                Surface(shape = RoundedCornerShape(8.dp), color = SgDeepPink.copy(alpha = 0.12f)) {
                                    Text(mod.level, style = MaterialTheme.typography.labelSmall, color = SgDeepPink, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                }
                            }
                            if (done) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Completed", tint = Color(0xFF10B981), modifier = Modifier.size(20.dp))
                            }
                        }

                        Text(mod.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(mod.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        if (mod.sampleChars.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                mod.sampleChars.forEach { ch ->
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(ch, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onMarkLessonCompleted(mod.id, 100) },
                                colors = if (done) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface)
                                else ButtonDefaults.buttonColors()
                            ) {
                                Text(if (done) "Completed" else "Mark Complete")
                            }
                        }
                    }
                }
            }
        }
    }
}

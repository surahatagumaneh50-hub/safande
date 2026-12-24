package com.example.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiRequest
import com.example.ai.AiSuggestionResult
import com.example.ai.AiTask
import com.example.ai.AiWritingProvider
import com.example.ai.UnconfiguredAiWritingProvider
import com.example.models.WritingLanguage
import com.example.ui.theme.SgDeepPink
import kotlinx.coroutines.launch

@Composable
fun AiAssistantDialog(
    selectedText: String,
    sourceLanguage: WritingLanguage,
    provider: AiWritingProvider = remember { UnconfiguredAiWritingProvider() },
    onAcceptProposal: (text: String, isTitle: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedTask by remember { mutableStateOf(AiTask.IMPROVE) }
    var targetLanguage by remember { mutableStateOf(WritingLanguage.ENGLISH) }
    var promptNote by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<AiSuggestionResult?>(null) }
    var isWorking by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = SgDeepPink)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Writing Assistant", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        provider.providerName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!provider.isLiveConfigured) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Live Gemini AI requires enabling Firebase AI Logic (no API keys are stored in the app). Outputs below are clearly labeled placeholder previews.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // Task selector chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AiTask.entries.forEach { task ->
                    FilterChip(
                        selected = selectedTask == task,
                        onClick = {
                            selectedTask = task
                            result = null
                        },
                        label = { Text(task.label) }
                    )
                }
            }

            if (selectedTask == AiTask.TRANSLATE) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("To:", style = MaterialTheme.typography.labelMedium)
                    WritingLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = targetLanguage == lang,
                            onClick = { targetLanguage = lang },
                            label = { Text(lang.shortBadge) }
                        )
                    }
                }
            }

            if (selectedTask == AiTask.GENERATE_DOC) {
                OutlinedTextField(
                    value = promptNote,
                    onValueChange = { promptNote = it },
                    label = { Text("What would you like to draft?") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (selectedText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                        Text("Original (${sourceLanguage.shortBadge})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(selectedText.take(220), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Button(
                enabled = !isWorking,
                onClick = {
                    isWorking = true
                    scope.launch {
                        provider.execute(
                            AiRequest(
                                task = selectedTask,
                                sourceText = selectedText,
                                sourceLanguage = sourceLanguage,
                                targetLanguage = targetLanguage,
                                promptNote = promptNote
                            )
                        ).onSuccess { result = it }
                        isWorking = false
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isWorking) "Previewing…" else "Preview ${selectedTask.label}")
            }

            result?.let { proposal ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            if (proposal.isPlaceholder) "Placeholder Preview" else "Proposed Change",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = SgDeepPink
                        )
                        Text(proposal.proposedText, style = MaterialTheme.typography.bodyMedium)
                        Text(proposal.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { result = null },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reject")
                            }
                            Button(
                                onClick = {
                                    onAcceptProposal(proposal.proposedText, selectedTask == AiTask.GENERATE_TITLE)
                                    onDismiss()
                                },
                                enabled = !proposal.isPlaceholder,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Accept")
                            }
                        }
                    }
                }
            }

            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Close")
            }
        }
    }
}

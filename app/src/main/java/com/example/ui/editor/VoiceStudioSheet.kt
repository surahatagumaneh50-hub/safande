package com.example.ui.editor

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AttachmentType
import com.example.data.DocumentAttachment
import com.example.keyboard.VoiceInputBridge
import com.example.models.WritingLanguage
import com.example.ui.theme.SgDeepPink
import com.example.utilities.TextUtilities
import com.example.voice.VoiceStudioManager

@Composable
fun VoiceStudioDialog(
    documentText: String,
    language: WritingLanguage,
    audioAttachments: List<DocumentAttachment>,
    onDictatedText: (String) -> Unit,
    onAddVoiceNote: (path: String, label: String) -> Unit,
    onDeleteAttachment: (String) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val manager = remember { VoiceStudioManager(context) }

    var ttsReady by remember { mutableStateOf(false) }
    var readingLanguage by remember(language) { mutableStateOf(language) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var isReading by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var playingId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        manager.initTts { ready -> ttsReady = ready }
    }
    DisposableEffect(Unit) {
        onDispose { manager.release() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            manager.startRecording()
                .onSuccess { isRecording = true }
                .onFailure { onNotify("Could not start recording: ${it.message}") }
        } else {
            onNotify("Microphone permission denied")
        }
    }

    val ttsStatus = remember(ttsReady, readingLanguage) { manager.checkTtsLanguage(readingLanguage) }
    val sttStatus = remember(readingLanguage) { manager.checkSttAvailability(readingLanguage) }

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
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Voice Studio", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }

            // Language capability selector
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WritingLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = readingLanguage == lang,
                        onClick = { readingLanguage = lang },
                        label = { Text(lang.shortBadge) }
                    )
                }
            }

            // 1. Speech-to-Text Dictation
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Speech-to-Text Dictation", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(sttStatus.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(
                        enabled = sttStatus.isAvailable,
                        onClick = {
                            val launched = VoiceInputBridge.launch(context, readingLanguage) { text ->
                                onDictatedText(text)
                                onNotify("Dictated text inserted")
                            }
                            if (!launched) onNotify("Speech service unavailable")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Start Dictation (${readingLanguage.displayName})")
                    }
                }
            }

            // 2. Text-to-Speech Document Reader
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Read Document Aloud", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text(ttsStatus.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                            FilterChip(
                                selected = playbackSpeed == speed,
                                onClick = { playbackSpeed = speed },
                                label = { Text("${speed}x") }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = ttsStatus.isAvailable && documentText.isNotBlank(),
                            onClick = {
                                manager.speak(documentText, readingLanguage, playbackSpeed)
                                    .onSuccess { isReading = true }
                                    .onFailure { onNotify(it.message ?: "TTS error") }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isReading) "Restart" else "Read Aloud")
                        }
                        OutlinedButton(
                            onClick = {
                                manager.stopSpeaking()
                                isReading = false
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Stop")
                        }
                    }
                }
            }

            // 3. Voice Notes Recorder & Audio Attachments
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Voice Notes (Local & Private)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Recordings stay strictly on this device inside app-private storage. Microphone permission is requested only when you tap Record.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRecording) MaterialTheme.colorScheme.error else SgDeepPink,
                            contentColor = Color.White
                        ),
                        onClick = {
                            if (isRecording) {
                                val file = manager.stopRecording()
                                isRecording = false
                                if (file != null) {
                                    onAddVoiceNote(file.absolutePath, "Voice Note ${audioAttachments.size + 1}")
                                    onNotify("Voice note attached")
                                }
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    manager.startRecording()
                                        .onSuccess { isRecording = true }
                                        .onFailure { onNotify("Recording failed: ${it.message}") }
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isRecording) "Stop & Attach Note" else "Record Voice Note")
                    }

                    if (audioAttachments.isNotEmpty()) {
                        HorizontalDivider()
                        audioAttachments.forEach { note ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        if (playingId == note.id) {
                                            manager.stopAudio()
                                            playingId = null
                                        } else {
                                            manager.playAudioFile(note.path) { playingId = null }
                                                .onSuccess { playingId = note.id }
                                                .onFailure { onNotify("Could not play note") }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (playingId == note.id) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                        contentDescription = "Play voice note",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(note.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(TextUtilities.formatTimestamp(note.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onDeleteAttachment(note.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete voice note", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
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

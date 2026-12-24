package com.example.ui.voice

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.database.DictionaryEntryEntity
import com.example.models.WritingLanguage
import com.example.ui.theme.SgDeepPink
import com.example.ui.theme.SgSkyBlue
import com.example.voice.VoiceStudioManager
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceStudioScreen(
    dictionaryEntries: List<DictionaryEntryEntity>,
    onCreateDocumentFromTranscript: (String, WritingLanguage) -> Unit,
    onNavigateBack: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val voiceManager = remember { VoiceStudioManager(context) }
    var ttsReady by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        voiceManager.initTts { ttsReady = it }
        onDispose { voiceManager.release() }
    }

    var selectedLanguage by remember { mutableStateOf(WritingLanguage.FRENCH) }
    var transcript by remember { mutableStateOf("") }
    var speechRate by remember { mutableFloatStateOf(1.0f) }
    var isRecording by remember { mutableStateOf(false) }
    var lastRecordingPath by remember { mutableStateOf<String?>(null) }

    val sttLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                transcript = if (transcript.isBlank()) spoken else "$transcript $spoken"
            }
        }
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceManager.startRecording()
                .onSuccess {
                    isRecording = true
                    onNotify("Recording voice note…")
                }
                .onFailure { onNotify("Could not start microphone: ${it.message}") }
        } else {
            onNotify("Microphone permission is required to record pronunciation notes.")
        }
    }

    val sttCapability = remember(selectedLanguage) { voiceManager.checkSttAvailability(selectedLanguage) }
    val ttsCapability = remember(selectedLanguage, ttsReady) { voiceManager.checkTtsLanguage(selectedLanguage) }
    val audioLibrary = remember(dictionaryEntries) {
        dictionaryEntries.filter { !it.pronunciationUri.isNullOrBlank() && File(it.pronunciationUri).exists() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Voice & Pronunciation Studio", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("voice_back_button")) {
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WritingLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = selectedLanguage == lang,
                            onClick = { selectedLanguage = lang },
                            label = { Text(lang.displayName) }
                        )
                    }
                }
            }

            // Speech-to-Text
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Voice to Text", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            sttCapability.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (sttCapability.isAvailable) MaterialTheme.colorScheme.onSurfaceVariant else SgDeepPink
                        )
                        OutlinedTextField(
                            value = transcript,
                            onValueChange = { transcript = it },
                            placeholder = { Text("Dictated or typed text appears here…") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("voice_transcript_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (!sttCapability.isAvailable) {
                                        onNotify(sttCapability.note)
                                    } else {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, VoiceStudioManager.localeFor(selectedLanguage).toLanguageTag())
                                        }
                                        runCatching { sttLauncher.launch(intent) }
                                            .onFailure { onNotify("Speech recognizer unavailable on this device") }
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("voice_dictate_button")
                            ) {
                                Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Dictate")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (transcript.isNotBlank()) onCreateDocumentFromTranscript(transcript, selectedLanguage)
                                },
                                enabled = transcript.isNotBlank(),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Save as Doc")
                            }
                        }
                    }
                }
            }

            // Text-to-Speech
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Text to Speech (Read Aloud)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            ttsCapability.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (ttsCapability.isAvailable) MaterialTheme.colorScheme.onSurfaceVariant else SgDeepPink
                        )
                        Text("Reading speed: ${"%.1f".format(speechRate)}×", style = MaterialTheme.typography.labelMedium)
                        Slider(value = speechRate, onValueChange = { speechRate = it }, valueRange = 0.6f..1.8f)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (!ttsCapability.isAvailable) onNotify(ttsCapability.note)
                                    else voiceManager.speak(transcript, selectedLanguage, speechRate)
                                        .onFailure { onNotify(it.message ?: "Could not read text") }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Read Aloud")
                            }
                            OutlinedButton(onClick = { voiceManager.stopSpeaking() }) {
                                Icon(Icons.Filled.Stop, contentDescription = "Stop")
                            }
                        }
                    }
                }
            }

            // Local Voice Note Recorder (Pronunciation capture)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, SgSkyBlue.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Local Pronunciation Recorder", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Record native Soninke pronunciation notes offline on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (isRecording) {
                                        val file = voiceManager.stopRecording()
                                        isRecording = false
                                        lastRecordingPath = file?.absolutePath
                                        onNotify(if (file != null) "Recording saved locally" else "Recording stopped")
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            voiceManager.startRecording()
                                                .onSuccess {
                                                    isRecording = true
                                                    onNotify("Recording voice note…")
                                                }
                                                .onFailure { onNotify("Could not start recorder: ${it.message}") }
                                        } else {
                                            audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = if (isRecording) MaterialTheme.colorScheme.error else SgDeepPink),
                                modifier = Modifier.weight(1f).testTag("voice_record_button")
                            ) {
                                Icon(if (isRecording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isRecording) "Stop" else "Record")
                            }
                            if (!lastRecordingPath.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        voiceManager.playAudioFile(lastRecordingPath!!) {}
                                            .onFailure { onNotify("Could not play recording") }
                                    }
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Play")
                                    Text("Play")
                                }
                            }
                        }
                    }
                }
            }

            // Pronunciation Audio Library from Dictionary
            item {
                Text("Pronunciation Audio Library (${audioLibrary.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (audioLibrary.isEmpty()) {
                item {
                    Text(
                        "Attach pronunciation recordings inside Dictionary entries to build your offline audio library.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(audioLibrary, key = { it.id }) { entry ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.soninkeWord, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(entry.enTranslation.ifBlank { entry.category }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = {
                                entry.pronunciationUri?.let { path ->
                                    voiceManager.playAudioFile(path) {}.onFailure { onNotify("Could not play audio") }
                                }
                            }) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Play ${entry.soninkeWord}", tint = SgSkyBlue)
                            }
                        }
                    }
                }
            }
        }
    }
}

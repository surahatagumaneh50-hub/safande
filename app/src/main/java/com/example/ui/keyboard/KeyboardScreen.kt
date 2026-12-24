package com.example.ui.keyboard

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.keyboard.KeyboardLayouts
import com.example.keyboard.KeyboardPalettes
import com.example.keyboard.KeyboardStatusHelper
import com.example.keyboard.KeyboardSystemStatus
import com.example.models.KeyboardHeightMode
import com.example.models.KeyboardThemeMode
import com.example.models.WritingLanguage
import com.example.models.WritingSystem
import com.example.settings.AppSettings
import com.example.ui.theme.SgDarkNavy
import com.example.ui.theme.SgDeepPink
import com.example.ui.theme.SgSkyBlue
import com.example.ui.theme.editorFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeyboardScreen(
    settings: AppSettings,
    status: KeyboardSystemStatus,
    onRefreshStatus: () -> Unit,
    onSelectKeyboardTheme: (KeyboardThemeMode) -> Unit,
    onSelectKeyboardLanguage: (WritingLanguage) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onToggleNumberRow: (Boolean) -> Unit = {},
    onSelectHeightMode: (KeyboardHeightMode) -> Unit = {},
    onToggleAutoCorrect: (Boolean) -> Unit = {},
    onAddShortcut: (String, String) -> Unit = { _, _ -> },
    onRemoveShortcut: (String) -> Unit = {},
    onUpdateCustomChars: (List<String>) -> Unit,
    onResetCustomChars: () -> Unit,
    onAddDictionaryWord: (String) -> Unit,
    onRemoveDictionaryWord: (String) -> Unit,
    onClearDictionary: () -> Unit,
    onImportDictionaryWords: (List<String>) -> Unit,
    onSelectWritingSystem: (WritingSystem) -> Unit = {},
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var testText by remember { mutableStateOf("") }
    var newCharInput by remember { mutableStateOf("") }
    var newDictWordInput by remember { mutableStateOf("") }
    var shortcutTriggerInput by remember { mutableStateOf("") }
    var shortcutExpansionInput by remember { mutableStateOf("") }
    var previewLanguage by remember(settings.keyboardLanguage) { mutableStateOf(settings.keyboardLanguage) }

    val importDictLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                            reader.readLines()
                                .flatMap { it.split(",", ";", "\t") }
                                .map { it.trim() }
                                .filter { it.length >= 2 }
                        } ?: emptyList()
                    }
                }
                res.onSuccess { words ->
                    if (words.isEmpty()) {
                        onNotify("No valid words found in file")
                    } else {
                        onImportDictionaryWords(words)
                    }
                }.onFailure {
                    onNotify("Could not read dictionary file")
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Soninke Keyboard",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "System-wide Android IME for WhatsApp, TikTok, Instagram, Telegram & Chrome",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onRefreshStatus) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Refresh")
                }
            }
        }

        // Honest live system status + prominent ENABLE / SELECT buttons
        item {
            val statusColor = when {
                status.isDefaultSelected -> Color(0xFF10B981)
                status.isEnabled -> SgSkyBlue
                else -> Color(0xFFF59E0B)
            }
            val statusIcon = if (status.isEnabled) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber
            val statusHeadline = when {
                status.isDefaultSelected -> stringResource(R.string.kb_status_active)
                status.isEnabled -> stringResource(R.string.kb_status_enabled)
                else -> stringResource(R.string.kb_status_not_enabled)
            }
            val statusSubtitle = when {
                status.isDefaultSelected -> "Active everywhere: WhatsApp, TikTok, Instagram, Facebook, Telegram, Messenger, Chrome, Gmail, SMS & Notes."
                status.isEnabled -> "Enabled in Android Settings! Tap SELECT SONINKE KEYBOARD below to make it active."
                else -> "Enable Soninke Keyboard in Android Settings so it appears automatically in every compatible app."
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, statusColor.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(statusColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(statusIcon, contentDescription = null, tint = statusColor, modifier = Modifier.size(24.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(statusHeadline, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                statusSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (!KeyboardStatusHelper.openInputMethodSettings(context)) {
                                onNotify("Could not open Android keyboard settings")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!status.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (!status.isEnabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kb_enable_button")
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.kb_enable_button), fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            if (!status.isEnabled) {
                                onNotify("Please enable Soninke Keyboard in Android Settings first")
                            } else if (!KeyboardStatusHelper.showInputMethodPicker(context)) {
                                onNotify("Could not open Android keyboard picker")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kb_select_button")
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.kb_select_button), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Writing Systems selector (Latin, Ajami, N'ti with honest Unicode support status)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SgSkyBlue.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Writing System", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WritingSystem.entries.forEach { system ->
                            FilterChip(
                                selected = settings.preferredWritingSystem == system,
                                onClick = {
                                    onSelectWritingSystem(system)
                                    if (system == WritingSystem.AJAMI) {
                                        previewLanguage = WritingLanguage.ARABIC
                                        onSelectKeyboardLanguage(WritingLanguage.ARABIC)
                                    } else if (system == WritingSystem.LATIN) {
                                        previewLanguage = WritingLanguage.SONINKE
                                        onSelectKeyboardLanguage(WritingLanguage.SONINKE)
                                    }
                                },
                                label = { Text(system.label) },
                                modifier = Modifier.testTag("kb_script_${system.code}")
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (settings.preferredWritingSystem.isFullySupported) {
                            SgSkyBlue.copy(alpha = 0.1f)
                        } else {
                            SgDeepPink.copy(alpha = 0.1f)
                        }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = settings.preferredWritingSystem.scriptHint,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (settings.preferredWritingSystem.isFullySupported) MaterialTheme.colorScheme.primary else SgDeepPink
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = settings.preferredWritingSystem.supportNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Gradient Live Keyboard Preview + Theme Picker
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Keyboard Design & Live Preview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KeyboardThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.keyboardThemeMode == mode,
                                onClick = { onSelectKeyboardTheme(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WritingLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = previewLanguage == lang,
                                onClick = {
                                    previewLanguage = lang
                                    onSelectKeyboardLanguage(lang)
                                },
                                label = { Text("${lang.shortBadge} • ${lang.displayName}") }
                            )
                        }
                    }

                    MiniKeyboardPreview(
                        language = previewLanguage,
                        themeMode = settings.keyboardThemeMode,
                        dictionarySample = settings.soninkeDictionaryWords.take(3)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Key haptic feedback", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Gentle vibration on key press", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.hapticFeedbackEnabled,
                            onCheckedChange = onToggleHaptic
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dedicated number row", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Always display 1–0 above letters", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.showNumberRow,
                            onCheckedChange = onToggleNumberRow
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Optional autocorrection", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Conservative correction & shortcut expansion on space (off on passwords)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.autoCorrectEnabled,
                            onCheckedChange = onToggleAutoCorrect
                        )
                    }

                    Text("Keyboard height", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeyboardHeightMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.keyboardHeightMode == mode,
                                onClick = { onSelectHeightMode(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                }
            }
        }

        // Custom text shortcuts (offline expansion inside IME suggestion bar)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Text Shortcuts (${settings.customShortcuts.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Type a short trigger to see its full expansion in the suggestion bar (e.g. \"sg\" → \"SG Group\").",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = shortcutTriggerInput,
                            onValueChange = { if (it.length <= 16) shortcutTriggerInput = it },
                            placeholder = { Text("Trigger") },
                            singleLine = true,
                            modifier = Modifier.weight(0.38f)
                        )
                        OutlinedTextField(
                            value = shortcutExpansionInput,
                            onValueChange = { shortcutExpansionInput = it },
                            placeholder = { Text("Expansion text") },
                            singleLine = true,
                            modifier = Modifier.weight(0.62f)
                        )
                    }
                    Button(
                        enabled = shortcutTriggerInput.isNotBlank() && shortcutExpansionInput.isNotBlank(),
                        onClick = {
                            onAddShortcut(shortcutTriggerInput.trim(), shortcutExpansionInput.trim())
                            shortcutTriggerInput = ""
                            shortcutExpansionInput = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Shortcut")
                    }
                    if (settings.customShortcuts.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            settings.customShortcuts.forEach { (trigger, expansion) ->
                                InputChip(
                                    selected = false,
                                    onClick = { onRemoveShortcut(trigger) },
                                    label = { Text("$trigger → $expansion", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    trailingIcon = {
                                        Icon(Icons.Filled.Close, contentDescription = "Remove $trigger", modifier = Modifier.size(14.dp))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // System-wide setup steps + app compatibility list
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("How to activate system-wide", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    SetupStepRow("1", "Tap Enable Soninke Keyboard and turn on \"Soninke Keyboard\" in Android Settings.")
                    SetupStepRow("2", "Return here and tap Select Soninke Keyboard, then pick Soninke Keyboard.")
                    SetupStepRow("3", "Open WhatsApp, TikTok, Instagram, Facebook, Telegram, Messenger, Chrome, Gmail, SMS, or Notes and tap any text field.")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("WhatsApp", "TikTok", "Instagram", "Facebook", "Telegram", "Messenger", "Chrome", "Gmail", "SMS", "Notes").forEach { app ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            ) {
                                Text(
                                    text = app,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Interactive keyboard test field
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Keyboard, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Test keyboard here", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(
                        value = testText,
                        onValueChange = { testText = it },
                        placeholder = { Text(stringResource(R.string.kb_test_hint)) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kb_test_input")
                    )
                }
            }
        }

        // Customizable Local Soninke Dictionary (NO invented vocabulary)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Book, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Soninke Word Dictionary (${settings.soninkeDictionaryWords.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (settings.soninkeDictionaryWords.isNotEmpty()) {
                            TextButton(onClick = onClearDictionary) {
                                Text("Clear", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    Text(
                        "Add verified Soninke words here or tap \"+ word\" on the keyboard suggestion bar while typing. No unverified vocabulary is preloaded.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newDictWordInput,
                            onValueChange = { newDictWordInput = it },
                            placeholder = { Text("Add a Soninke word…") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kb_dict_input")
                        )
                        Button(
                            onClick = {
                                val word = newDictWordInput.trim()
                                if (word.isNotEmpty()) {
                                    onAddDictionaryWord(word)
                                    newDictWordInput = ""
                                }
                            },
                            modifier = Modifier.testTag("kb_dict_add_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add word", modifier = Modifier.size(18.dp))
                        }
                    }

                    OutlinedButton(
                        onClick = { importDictLauncher.launch(arrayOf("text/plain", "text/csv")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Import word list (.txt / .csv)")
                    }

                    if (settings.soninkeDictionaryWords.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            settings.soninkeDictionaryWords.take(40).forEach { word ->
                                InputChip(
                                    selected = false,
                                    onClick = { onRemoveDictionaryWord(word) },
                                    label = { Text(word) },
                                    trailingIcon = {
                                        Icon(Icons.Filled.Close, contentDescription = "Remove $word", modifier = Modifier.size(14.dp))
                                    }
                                )
                            }
                        }
                        if (settings.soninkeDictionaryWords.size > 40) {
                            Text(
                                "Showing first 40 of ${settings.soninkeDictionaryWords.size} saved words.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Configurable Soninke special characters
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Soninke Special Keys", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        TextButton(onClick = {
                            onResetCustomChars()
                            onNotify("Reset to default Soninke characters")
                        }) {
                            Text("Reset")
                        }
                    }
                    Text(
                        text = stringResource(R.string.kb_orthography_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        settings.customSoninkeCharacters.forEach { ch ->
                            InputChip(
                                selected = false,
                                onClick = {
                                    if (settings.customSoninkeCharacters.size > 1) {
                                        onUpdateCustomChars(settings.customSoninkeCharacters.filterNot { it == ch })
                                    }
                                },
                                label = { Text(ch, fontWeight = FontWeight.Bold) },
                                trailingIcon = {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove $ch", modifier = Modifier.size(14.dp))
                                }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newCharInput,
                            onValueChange = { if (it.length <= 4) newCharInput = it },
                            placeholder = { Text("Add char (e.g. ɛ, ɔ)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val cleaned = newCharInput.trim()
                                if (cleaned.isNotEmpty() && cleaned !in settings.customSoninkeCharacters) {
                                    onUpdateCustomChars(settings.customSoninkeCharacters + cleaned)
                                    newCharInput = ""
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add character", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Privacy pledge
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Filled.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.kb_privacy_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupStepRow(number: String, text: String) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(SgDarkNavy),
            contentAlignment = Alignment.Center
        ) {
            Text(number, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = SgSkyBlue)
        }
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun MiniKeyboardPreview(
    language: WritingLanguage,
    themeMode: KeyboardThemeMode,
    dictionarySample: List<String>
) {
    val palette = remember(themeMode) { KeyboardPalettes.forTheme(themeMode) }
    val rows = remember(language) { KeyboardLayouts.letterRows(language) }
    val font = editorFontFamily(language.isRtl)
    val previewSuggestions = remember(language, dictionarySample) {
        when {
            language == WritingLanguage.SONINKE && dictionarySample.isNotEmpty() -> dictionarySample
            language == WritingLanguage.SONINKE -> listOf("+", "Add words", "ŊƝ")
            language == WritingLanguage.FRENCH -> listOf("bonjour", "merci", "bien")
            language == WritingLanguage.SPANISH -> listOf("hola", "gracias", "bien")
            language == WritingLanguage.ARABIC -> listOf("السلام", "مرحبا", "شكرا")
            else -> listOf("the", "hello", "thanks")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(palette.bgStart), Color(palette.bgMid), Color(palette.bgEnd))
                )
            )
            .padding(6.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // Suggestion Bar preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(palette.toolbarBackground))
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(shape = RoundedCornerShape(6.dp), color = Color(palette.accentKeyBackground)) {
                    Text(
                        language.shortBadge,
                        color = Color(palette.accentText),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
                previewSuggestions.forEach { s ->
                    Text(
                        text = s,
                        color = Color(palette.keyText),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                Text("ŊƝ  🎤", color = Color(palette.keyText), fontSize = 10.sp)
            }

            // Letter rows with superscript digits 1-0 on top row
            rows.forEachIndexed { rowIndex, rowKeys ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (rowIndex == 2 && !language.isRtl) {
                        Box(
                            modifier = Modifier
                                .weight(1.3f)
                                .height(30.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(palette.specialKeyBackground)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("⇧", color = Color(palette.keyText), fontSize = 12.sp)
                        }
                    }
                    rowKeys.forEachIndexed { keyIndex, k ->
                        val digit = if (rowIndex == 0) KeyboardLayouts.topRowDigitHint(language, keyIndex) else null
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(palette.keyBackground))
                        ) {
                            Text(
                                text = k,
                                color = Color(palette.keyText),
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = font),
                                modifier = Modifier.align(Alignment.Center)
                            )
                            if (digit != null) {
                                Text(
                                    text = digit,
                                    color = Color(palette.hintText),
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 1.dp, end = 2.dp)
                                )
                            }
                        }
                    }
                    if (rowIndex == 2) {
                        Box(
                            modifier = Modifier
                                .weight(1.3f)
                                .height(30.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(palette.specialKeyBackground)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("⌫", color = Color(palette.keyText), fontSize = 12.sp)
                        }
                    }
                }
            }

            // Bottom action row with Emoji, Globe, Spacebar (language), Enter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                PreviewActionKey("?123", Color(palette.specialKeyBackground), Color(palette.keyText), Modifier.weight(1.3f))
                PreviewActionKey("😊", Color(palette.specialKeyBackground), Color(palette.keyText), Modifier.weight(1f))
                PreviewActionKey("🌐", Color(palette.specialKeyBackground), Color(palette.keyText), Modifier.weight(1f))
                PreviewActionKey(language.nativeName, Color(palette.keyBackground), Color(palette.keyText), Modifier.weight(3.2f))
                PreviewActionKey(".", Color(palette.keyBackground), Color(palette.keyText), Modifier.weight(0.8f))
                PreviewActionKey("↵", Color(palette.accentKeyBackground), Color(palette.accentText), Modifier.weight(1.4f))
            }
        }
    }
}

@Composable
private fun PreviewActionKey(
    label: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

package com.example.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.models.AppThemeMode
import com.example.models.DocumentFormat
import com.example.models.StorageStats
import com.example.models.WritingLanguage
import com.example.settings.AppSettings
import com.example.sync.SyncConflictResolution
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.SoninkeLogoMark
import com.example.ui.theme.SgDeepPink
import com.example.utilities.TextUtilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    settings: AppSettings,
    storageStats: StorageStats,
    onSetAppLanguage: (WritingLanguage) -> Unit,
    onSetDefaultWritingLanguage: (WritingLanguage) -> Unit,
    onSetKeyboardLanguage: (WritingLanguage) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetDefaultFontSize: (Float) -> Unit,
    onSetDefaultFormat: (DocumentFormat) -> Unit,
    onSetAutoSaveEnabled: (Boolean) -> Unit,
    onSetAutoSaveDelay: (Int) -> Unit,
    onSetSyncConflictResolution: (SyncConflictResolution) -> Unit = {},
    onExportBackupJson: suspend () -> String,
    onRestoreBackupJson: (String) -> Unit,
    onEmptyTrash: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutAppDialog by remember { mutableStateOf(false) }
    var showAboutSgDialog by remember { mutableStateOf(false) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }

    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = runCatching {
                    val json = onExportBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Cannot write backup file")
                    }
                }
                res.onSuccess { onNotify("Backup saved successfully") }
                    .onFailure { onNotify("Backup failed: ${it.message}") }
            }
        }
    }

    val backupImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        } ?: error("Cannot read backup file")
                    }
                }
                res.onSuccess { json -> onRestoreBackupJson(json) }
                    .onFailure { onNotify("Restore failed: ${it.message}") }
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium
            )
        }

        // Theme & Appearance
        item {
            SettingsCard(title = "Appearance", icon = Icons.Filled.Palette) {
                Text("Theme", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("theme_chip_${mode.code}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Default font size", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${settings.defaultFontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = settings.defaultFontSizeSp,
                    onValueChange = onSetDefaultFontSize,
                    valueRange = 13f..26f,
                    steps = 12
                )
            }
        }

        // Languages
        item {
            SettingsCard(title = "Languages", icon = Icons.Filled.Language) {
                LanguageChipSelector(
                    label = "Application language",
                    selected = settings.appLanguage,
                    onSelect = onSetAppLanguage
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LanguageChipSelector(
                    label = "Default writing language",
                    selected = settings.defaultWritingLanguage,
                    onSelect = onSetDefaultWritingLanguage
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LanguageChipSelector(
                    label = "Default keyboard language",
                    selected = settings.keyboardLanguage,
                    onSelect = onSetKeyboardLanguage
                )
            }
        }

        // Editor & Auto-Save
        item {
            SettingsCard(title = "Editor & Auto-Save", icon = Icons.Filled.Save) {
                Text("Default document format", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DocumentFormat.entries.forEach { fmt ->
                        FilterChip(
                            selected = settings.defaultDocumentFormat == fmt,
                            onClick = { onSetDefaultFormat(fmt) },
                            label = { Text(fmt.label) }
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Automatic saving", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("Save changes automatically while typing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = settings.autoSaveEnabled,
                        onCheckedChange = onSetAutoSaveEnabled
                    )
                }
                if (settings.autoSaveEnabled) {
                    Text("Auto-save delay", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 5, 10).forEach { sec ->
                            FilterChip(
                                selected = settings.autoSaveDelaySeconds == sec,
                                onClick = { onSetAutoSaveDelay(sec) },
                                label = { Text("${sec}s") }
                            )
                        }
                    }
                }
            }
        }

        // Backup & Storage Management
        item {
            SettingsCard(title = "Storage & Local Backup", icon = Icons.Filled.Storage) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatColumn("Documents", storageStats.activeDocumentCount.toString())
                    StatColumn("Folders", storageStats.folderCount.toString())
                    StatColumn("Words", storageStats.totalWords.toString())
                    StatColumn("Size", TextUtilities.formatByteSize(storageStats.estimatedBytes))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ClickableSettingRow(
                    icon = Icons.Filled.CloudUpload,
                    title = "Export Backup (JSON)",
                    subtitle = "Save all documents & folders to a file you choose"
                ) {
                    backupExportLauncher.launch("soninke_text_backup.json")
                }
                ClickableSettingRow(
                    icon = Icons.Filled.CloudDownload,
                    title = "Restore Backup (JSON)",
                    subtitle = "Import documents & folders from a local backup file"
                ) {
                    backupImportLauncher.launch(arrayOf("application/json", "text/plain"))
                }
                if (storageStats.deletedDocumentCount > 0) {
                    ClickableSettingRow(
                        icon = Icons.Filled.DeleteSweep,
                        title = "Empty Recycle Bin (${storageStats.deletedDocumentCount})",
                        subtitle = "Permanently remove deleted documents"
                    ) {
                        showEmptyTrashConfirm = true
                    }
                }
            }
        }

        // Optional Cloud Backup Architecture (Local-Only until configured)
        item {
            SettingsCard(title = "Optional Cloud Backup & Sync", icon = Icons.Filled.CloudOff) {
                Text(
                    "Status: Local-Only • No Account Connected",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Your Room database stays the primary offline source of truth. No documents are ever uploaded automatically without your explicit sign-in and consent.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Preferred conflict resolution (when cloud sync is connected)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SyncConflictResolution.entries.forEach { policy ->
                        FilterChip(
                            selected = settings.syncConflictResolution == policy,
                            onClick = { onSetSyncConflictResolution(policy) },
                            label = { Text(policy.label) }
                        )
                    }
                }
            }
        }

        // Privacy & About
        item {
            SettingsCard(title = "Privacy & About", icon = Icons.Filled.Info) {
                ClickableSettingRow(
                    icon = Icons.Filled.PrivacyTip,
                    title = stringResource(R.string.privacy_title),
                    subtitle = "100% offline • No ads • No tracking"
                ) { showPrivacyDialog = true }
                ClickableSettingRow(
                    icon = Icons.Filled.Info,
                    title = stringResource(R.string.about_app_title),
                    subtitle = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                ) { showAboutAppDialog = true }
                ClickableSettingRow(
                    icon = Icons.Filled.Info,
                    title = stringResource(R.string.about_sg_group_title),
                    subtitle = "Owned and developed by SG Group"
                ) { showAboutSgDialog = true }
            }
        }

        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SoninkeLogoMark(size = 38.dp)
                Text("SONINKE TEXT • SG Group", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Version ${BuildConfig.VERSION_NAME} • Offline First",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(stringResource(R.string.privacy_title)) },
            text = {
                Text(
                    "SONINKE TEXT and Soninke Keyboard are strictly offline-first:\n\n" +
                        "• All documents stay privately on your device inside a local Room database.\n" +
                        "• No account registration is required.\n" +
                        "• No advertisements or analytics SDKs are included.\n" +
                        "• Soninke Keyboard never logs, collects, or transmits anything you type.\n" +
                        "• Data only leaves your device when you explicitly export, back up, print, or share a document.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Got it") }
            }
        )
    }

    if (showAboutAppDialog) {
        AlertDialog(
            onDismissRequest = { showAboutAppDialog = false },
            title = { Text(stringResource(R.string.about_app_title)) },
            text = {
                Text(
                    "SONINKE TEXT combines a rich-text multilingual writing studio, local document manager, Unicode PDF/TXT exporter, and a genuine Android system keyboard supporting Soninke (snk), English (en), French (fr), Spanish (es), and Arabic (ar).\n\n" +
                        "Version: ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutAppDialog = false }) { Text("Close") }
            }
        )
    }

    if (showAboutSgDialog) {
        AlertDialog(
            onDismissRequest = { showAboutSgDialog = false },
            title = { Text(stringResource(R.string.about_sg_group_title)) },
            text = {
                Text(
                    "SG Group designs focused, respectful digital tools that empower multilingual communities to write, preserve, and share their languages natively on modern Android devices.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutSgDialog = false }) { Text("Close") }
            }
        )
    }

    if (showEmptyTrashConfirm) {
        ConfirmActionDialog(
            title = "Empty Recycle Bin?",
            message = "Permanently remove all ${storageStats.deletedDocumentCount} deleted document(s)? This cannot be undone.",
            confirmLabel = "Empty Bin",
            isDestructive = true,
            onDismiss = { showEmptyTrashConfirm = false },
            onConfirm = {
                onEmptyTrash()
                showEmptyTrashConfirm = false
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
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
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }
}

@Composable
private fun LanguageChipSelector(
    label: String,
    selected: WritingLanguage,
    onSelect: (WritingLanguage) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WritingLanguage.entries.forEach { lang ->
                FilterChip(
                    selected = selected == lang,
                    onClick = { onSelect(lang) },
                    label = { Text(lang.displayName) }
                )
            }
        }
    }
}

@Composable
private fun ClickableSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = SgDeepPink, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

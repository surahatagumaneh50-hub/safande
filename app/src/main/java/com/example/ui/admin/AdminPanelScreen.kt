package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.DictionaryTextFormatter
import com.example.database.AdminRoleEntity
import com.example.database.CommunityPostEntity
import com.example.database.ContentReportEntity
import com.example.database.DictionaryEntryEntity
import com.example.models.StorageStats
import com.example.models.WritingSystem
import com.example.settings.SettingsRepository
import com.example.ui.theme.SgDarkNavy
import com.example.ui.theme.SgDeepPink
import com.example.ui.theme.SgSkyBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    adminPinHash: String,
    storageStats: StorageStats,
    dictionaryEntries: List<DictionaryEntryEntity>,
    moderationQueue: List<DictionaryEntryEntity>,
    moderationPosts: List<CommunityPostEntity>,
    contentReports: List<ContentReportEntity>,
    adminRoles: List<AdminRoleEntity>,
    translationCount: Int,
    onSetAdminPin: (String) -> Unit,
    onSetDictionaryStatus: (String, String) -> Unit,
    onDeleteDictionaryEntry: (String) -> Unit,
    onSetPostApproval: (String, String) -> Unit,
    onDeletePost: (String) -> Unit,
    onResolveReport: (String) -> Unit,
    onUpsertRole: (String, String) -> Unit,
    onRemoveRole: (String) -> Unit,
    onNavigateBack: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var unlocked by remember(adminPinHash) { mutableStateOf(adminPinHash.isBlank()) }
    var pinInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var newRoleEmail by remember { mutableStateOf("") }
    var newRoleValue by remember { mutableStateOf("MODERATOR") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin & Moderation", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        if (!unlocked) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = SgSkyBlue, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text("Admin PIN Required", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Enter your local administrator PIN to manage vocabulary approvals, reports, and moderation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 8) pinInput = it },
                    label = { Text("PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_pin_input")
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (SettingsRepository.hashPin(pinInput.trim()) == adminPinHash) {
                            unlocked = true
                            pinInput = ""
                        } else {
                            onNotify("Incorrect PIN")
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("admin_unlock_button")
                ) { Text("Unlock") }
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Honest scope note
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SgDarkNavy,
                    border = BorderStroke(1.dp, SgSkyBlue.copy(alpha = 0.4f))
                ) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = SgSkyBlue)
                        Text(
                            "Local device administration. Server-side RBAC, remote bans, and global moderation require connecting a cloud backend with authenticated roles.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE0F2FE)
                        )
                    }
                }
            }

            // Real Room Analytics
            item {
                Text("Real Local Analytics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricTile("${storageStats.activeDocumentCount}", "Docs", SgSkyBlue, Modifier.weight(1f))
                    MetricTile(DictionaryTextFormatter.formatCount(dictionaryEntries.size), "Words", Color(0xFF10B981), Modifier.weight(1f))
                    MetricTile("$translationCount", "Transl.", SgDeepPink, Modifier.weight(1f))
                    MetricTile("${contentReports.count { it.status == "OPEN" }}", "Reports", Color(0xFFF59E0B), Modifier.weight(1f))
                }
            }

            // Vocabulary Approval Queue
            item {
                Text("Dictionary Review Queue (${moderationQueue.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (moderationQueue.isEmpty()) {
                item { Text("No pending or draft dictionary words.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(moderationQueue, key = { it.id }) { entry ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.soninkeWord, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${entry.verificationStatus} • ${entry.enTranslation.ifBlank { entry.frTranslation }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onSetDictionaryStatus(entry.id, "VERIFIED") }) {
                                Icon(Icons.Filled.Check, contentDescription = "Approve", tint = Color(0xFF10B981))
                            }
                            IconButton(onClick = { onDeleteDictionaryEntry(entry.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // Community Moderation Queue
            item {
                Text("Flagged / Pending Posts (${moderationPosts.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (moderationPosts.isEmpty()) {
                item { Text("No flagged or pending community posts.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(moderationPosts, key = { it.id }) { post ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, SgDeepPink.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${post.authorName} • ${post.approvalStatus} (${post.reportCount} reports)", style = MaterialTheme.typography.labelSmall, color = SgDeepPink, fontWeight = FontWeight.Bold)
                            Text(post.soninkeText, style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onSetPostApproval(post.id, "APPROVED") }) { Text("Approve") }
                                OutlinedButton(onClick = { onDeletePost(post.id) }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }

            // Open Reports
            if (contentReports.isNotEmpty()) {
                item { Text("Reports (${contentReports.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                items(contentReports, key = { it.id }) { report ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(report.reason, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(report.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (report.status == "OPEN") {
                                TextButton(onClick = { onResolveReport(report.id) }) { Text("Resolve") }
                            }
                        }
                    }
                }
            }

            // Writing Systems Status
            item {
                Text("Writing Systems Status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WritingSystem.entries.forEach { sys ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(sys.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        if (sys.isFullySupported) "ACTIVE" else "PENDING FONT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sys.isFullySupported) Color(0xFF10B981) else SgDeepPink,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(sys.supportNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Local Roles Registry
            item {
                Text("Role Registry (${adminRoles.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newRoleEmail,
                        onValueChange = { newRoleEmail = it },
                        placeholder = { Text("member@example.com") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        enabled = newRoleEmail.contains("@"),
                        onClick = {
                            onUpsertRole(newRoleEmail, newRoleValue)
                            newRoleEmail = ""
                        }
                    ) { Icon(Icons.Filled.Add, contentDescription = "Add role") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                    listOf("OWNER", "ADMIN", "MODERATOR").forEach { role ->
                        FilterChip(selected = newRoleValue == role, onClick = { newRoleValue = role }, label = { Text(role) })
                    }
                }
            }
            items(adminRoles, key = { it.userEmail }) { role ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(role.userEmail, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(role.role, style = MaterialTheme.typography.labelSmall, color = SgSkyBlue, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { onRemoveRole(role.userEmail) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Remove role")
                    }
                }
            }

            // Admin PIN Security
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Admin PIN Protection", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newPinInput,
                                onValueChange = { if (it.length <= 8) newPinInput = it },
                                placeholder = { Text("4–8 digit PIN") },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                enabled = newPinInput.length >= 4,
                                onClick = {
                                    onSetAdminPin(newPinInput)
                                    newPinInput = ""
                                }
                            ) { Text("Set PIN") }
                        }
                        if (adminPinHash.isNotBlank()) {
                            TextButton(onClick = { onSetAdminPin("") }) {
                                Text("Remove PIN Lock", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(value: String, label: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

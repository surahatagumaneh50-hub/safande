package com.example.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.database.DocumentVersionEntity
import com.example.utilities.TextUtilities

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorSwatchDialog(
    title: String,
    swatches: List<Pair<String, Color>>,
    onSelectHex: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    swatches.forEach { (hex, color) ->
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onSelectHex(hex)
                                    onDismiss()
                                },
                            shape = CircleShape,
                            color = color,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
                        ) {}
                    }
                }
                OutlinedButton(
                    onClick = {
                        onClear()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Clear Color")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun InsertTableDialog(
    onInsert: (rows: Int, cols: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var rows by remember { mutableIntStateOf(3) }
    var cols by remember { mutableIntStateOf(3) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert Table") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Inserts a structured Markdown-style table at the cursor that persists in TXT & PDF exports.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StepperRow("Rows", rows, 1..10) { rows = it }
                StepperRow("Columns", cols, 1..6) { cols = it }
            }
        },
        confirmButton = {
            Button(onClick = {
                onInsert(rows, cols)
                onDismiss()
            }) { Text("Insert") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                enabled = value > range.first,
                onClick = { onValueChange((value - 1).coerceIn(range)) }
            ) { Text("-") }
            Text(value.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedButton(
                enabled = value < range.last,
                onClick = { onValueChange((value + 1).coerceIn(range)) }
            ) { Text("+") }
        }
    }
}

@Composable
fun PageChromeDialog(
    initialHeader: String,
    initialFooter: String,
    initialShowPageNumbers: Boolean,
    onSave: (header: String, footer: String, showPageNumbers: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var header by remember { mutableStateOf(initialHeader) }
    var footer by remember { mutableStateOf(initialFooter) }
    var showPageNumbers by remember { mutableStateOf(initialShowPageNumbers) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Header, Footer & Page Numbers") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = header,
                    onValueChange = { header = it },
                    label = { Text("Document header") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = footer,
                    onValueChange = { footer = it },
                    label = { Text("Document footer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Show page numbers in PDF", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = showPageNumbers,
                        onCheckedChange = { showPageNumbers = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(header.trim(), footer.trim(), showPageNumbers)
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun VersionHistoryDialog(
    versions: List<DocumentVersionEntity>,
    onSaveSnapshot: (String) -> Unit,
    onRestore: (DocumentVersionEntity) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var labelInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Version History")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = labelInput,
                        onValueChange = { labelInput = it },
                        placeholder = { Text("Snapshot label…") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onSaveSnapshot(labelInput.trim().ifEmpty { "Manual snapshot" })
                            labelInput = ""
                        }
                    ) { Text("Save") }
                }
                HorizontalDivider()
                if (versions.isEmpty()) {
                    Text(
                        "No saved snapshots yet. Save a version above before major edits.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(versions, key = { it.id }) { version ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(version.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                        Text(
                                            "${TextUtilities.formatTimestamp(version.createdAt)} • ${TextUtilities.countWords(version.content)} words",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = {
                                        onRestore(version)
                                        onDismiss()
                                    }) {
                                        Icon(Icons.Filled.Restore, contentDescription = "Restore version", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { onDelete(version.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete version", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun ExportOptionsDialog(
    onSaveTxt: () -> Unit,
    onSavePdf: () -> Unit,
    onShareText: () -> Unit,
    onSharePdf: () -> Unit,
    onShareQuoteImage: ((Int) -> Unit)? = null,
    onPrint: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.editor_export_share)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ExportOptionRow(Icons.Filled.TextSnippet, "Save as TXT (Unicode UTF-8)") {
                    onDismiss()
                    onSaveTxt()
                }
                ExportOptionRow(Icons.Filled.PictureAsPdf, "Save as PDF (Rich formatting & RTL)") {
                    onDismiss()
                    onSavePdf()
                }
                ExportOptionRow(Icons.Filled.Share, "Share Plain Text") {
                    onDismiss()
                    onShareText()
                }
                ExportOptionRow(Icons.Filled.PictureAsPdf, "Share PDF Document") {
                    onDismiss()
                    onSharePdf()
                }
                if (onShareQuoteImage != null) {
                    ExportOptionRow(Icons.Filled.Share, "Share as Quote Image (SG Navy)") {
                        onDismiss()
                        onShareQuoteImage(0)
                    }
                    ExportOptionRow(Icons.Filled.Share, "Share as Quote Image (Blue/Pink)") {
                        onDismiss()
                        onShareQuoteImage(1)
                    }
                    ExportOptionRow(Icons.Filled.Share, "Share as Quote Image (Violet)") {
                        onDismiss()
                        onShareQuoteImage(2)
                    }
                }
                ExportOptionRow(Icons.Filled.Print, "Print Document") {
                    onDismiss()
                    onPrint()
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "DOCX export is planned for a future release and is intentionally not faked.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun ExportOptionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

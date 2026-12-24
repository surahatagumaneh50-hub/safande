package com.example.ui.documents

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.database.DocumentEntity
import com.example.database.FolderEntity
import com.example.export.DocumentExporter
import com.example.models.DocumentFormat
import com.example.models.SortOption
import com.example.models.WritingLanguage
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DocumentRowCard
import com.example.ui.components.TextInputDialog
import com.example.ui.theme.FolderSwatches
import com.example.ui.theme.SgDeepPink
import com.example.ui.theme.SgSkyBlue
import com.example.utilities.TextUtilities

@Composable
fun DocumentsScreen(
    activeDocuments: List<DocumentEntity>,
    deletedDocuments: List<DocumentEntity>,
    folders: List<FolderEntity>,
    searchQuery: String,
    sortOption: SortOption,
    initialTab: Int = 0,
    onSearchChange: (String) -> Unit,
    onSortChange: (SortOption) -> Unit,
    onCreateDocument: (folderId: String?) -> Unit,
    onOpenDocument: (String) -> Unit,
    onRenameDocument: (String, String) -> Unit,
    onToggleFavorite: (DocumentEntity) -> Unit,
    onDuplicateDocument: (DocumentEntity) -> Unit,
    onMoveDocument: (String, String?) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onRestoreFromTrash: (String) -> Unit,
    onDeletePermanently: (String) -> Unit,
    onEmptyTrash: () -> Unit,
    onCreateFolder: (String, Int) -> Unit,
    onRenameFolder: (FolderEntity, String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onImportTextDocument: (title: String, content: String, language: WritingLanguage) -> Unit = { _, _, _ -> },
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var selectedFolder by remember { mutableStateOf<FolderEntity?>(null) }
    var selectedLanguageFilter by remember { mutableStateOf<WritingLanguage?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }

    val importTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val readResult = runCatching {
                    withContext(Dispatchers.IO) {
                        val content = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        } ?: error("Cannot read file")
                        val rawName = uri.lastPathSegment?.substringAfterLast("/")?.substringBeforeLast(".") ?: "Imported Document"
                        rawName to content
                    }
                }
                readResult.onSuccess { (title, content) ->
                    val detectedLang = if (TextUtilities.containsArabic(content)) WritingLanguage.ARABIC else WritingLanguage.SONINKE
                    onImportTextDocument(title, content, detectedLang)
                }.onFailure {
                    onNotify("Could not import TXT file: ${it.message}")
                }
            }
        }
    }

    // Dialog states
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var folderToRename by remember { mutableStateOf<FolderEntity?>(null) }
    var folderToDelete by remember { mutableStateOf<FolderEntity?>(null) }
    var docMenuTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var docToRename by remember { mutableStateOf<DocumentEntity?>(null) }
    var docToMove by remember { mutableStateOf<DocumentEntity?>(null) }
    var docDetailsTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var docToTrash by remember { mutableStateOf<DocumentEntity?>(null) }
    var docToDeleteForever by remember { mutableStateOf<DocumentEntity?>(null) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }

    if (selectedFolder != null) {
        BackHandler { selectedFolder = null }
    }

    val folderLookup = remember(folders) { folders.associate { it.id to it.name } }

    fun applyFilterAndSort(source: List<DocumentEntity>): List<DocumentEntity> {
        val q = searchQuery.trim().lowercase()
        val langFiltered = selectedLanguageFilter?.let { lang ->
            source.filter { it.languageCode.equals(lang.code, ignoreCase = true) }
        } ?: source
        val filtered = if (q.isEmpty()) langFiltered else {
            langFiltered.filter {
                it.title.lowercase().contains(q) || it.content.lowercase().contains(q)
            }
        }
        return when (sortOption) {
            SortOption.MODIFIED_DESC -> filtered.sortedByDescending { it.modifiedAt }
            SortOption.MODIFIED_ASC -> filtered.sortedBy { it.modifiedAt }
            SortOption.CREATED_DESC -> filtered.sortedByDescending { it.createdAt }
            SortOption.NAME_ASC -> filtered.sortedBy { it.title.ifBlank { "Untitled" }.lowercase() }
            SortOption.NAME_DESC -> filtered.sortedByDescending { it.title.ifBlank { "Untitled" }.lowercase() }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selectedFolder != null) {
                    IconButton(onClick = { selectedFolder = null }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = selectedFolder?.name ?: stringResource(R.string.nav_documents),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { showImportDialog = true },
                    modifier = Modifier.testTag("docs_import_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FileOpen,
                        contentDescription = "Import document"
                    )
                }
                IconButton(
                    onClick = { showNewFolderDialog = true },
                    modifier = Modifier.testTag("docs_new_folder_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CreateNewFolder,
                        contentDescription = stringResource(R.string.action_create_folder)
                    )
                }
                Box {
                    IconButton(
                        onClick = { showSortMenu = true },
                        modifier = Modifier.testTag("docs_sort_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = "Sort documents"
                        )
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        SortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.label,
                                        fontWeight = if (option == sortOption) FontWeight.Bold else FontWeight.Normal,
                                        color = if (option == sortOption) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    onSortChange(option)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(stringResource(R.string.search_documents_hint)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_clear))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("docs_search_input")
            )

            // Language filter chips
            if (selectedFolder == null && (selectedTab == 0 || selectedTab == 1)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedLanguageFilter == null,
                        onClick = { selectedLanguageFilter = null },
                        label = { Text("All") }
                    )
                    WritingLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = selectedLanguageFilter == lang,
                            onClick = { selectedLanguageFilter = if (selectedLanguageFilter == lang) null else lang },
                            label = { Text(lang.shortBadge) }
                        )
                    }
                }
            }

            if (selectedFolder == null) {
                SecondaryScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    edgePadding = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val tabs = listOf(
                        stringResource(R.string.docs_tab_all) + " (${activeDocuments.size})",
                        stringResource(R.string.docs_tab_favorites),
                        stringResource(R.string.docs_tab_folders) + " (${folders.size})",
                        stringResource(R.string.docs_tab_trash) + if (deletedDocuments.isNotEmpty()) " (${deletedDocuments.size})" else ""
                    )
                    tabs.forEachIndexed { index, label ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag("docs_tab_$index")
                        )
                    }
                }
            }

            // Body content
            val activeFolder = selectedFolder
            if (activeFolder != null) {
                val folderDocs = applyFilterAndSort(activeDocuments.filter { it.folderId == activeFolder.id })
                DocumentListContent(
                    documents = folderDocs,
                    folderLookup = folderLookup,
                    emptyTitle = "This folder is empty",
                    emptySubtitle = "Tap + to create a document inside ${activeFolder.name}.",
                    onOpenDocument = onOpenDocument,
                    onToggleFavorite = onToggleFavorite,
                    onMoreClick = { docMenuTarget = it }
                )
            } else {
                when (selectedTab) {
                    0 -> DocumentListContent(
                        documents = applyFilterAndSort(activeDocuments),
                        folderLookup = folderLookup,
                        emptyTitle = "No documents yet",
                        emptySubtitle = "Tap + to start writing in Soninke, English, French, Spanish, or Arabic.",
                        onOpenDocument = onOpenDocument,
                        onToggleFavorite = onToggleFavorite,
                        onMoreClick = { docMenuTarget = it }
                    )
                    1 -> DocumentListContent(
                        documents = applyFilterAndSort(activeDocuments.filter { it.isFavorite }),
                        folderLookup = folderLookup,
                        emptyTitle = "No favorite documents",
                        emptySubtitle = "Star any document to pin it here for quick access.",
                        onOpenDocument = onOpenDocument,
                        onToggleFavorite = onToggleFavorite,
                        onMoreClick = { docMenuTarget = it }
                    )
                    2 -> FoldersTabContent(
                        folders = folders,
                        documents = activeDocuments,
                        onFolderClick = { selectedFolder = it },
                        onCreateFolder = { showNewFolderDialog = true },
                        onRenameFolder = { folderToRename = it },
                        onDeleteFolder = { folderToDelete = it }
                    )
                    3 -> RecycleBinTabContent(
                        deletedDocuments = deletedDocuments,
                        onRestore = onRestoreFromTrash,
                        onDeleteForever = { docToDeleteForever = it },
                        onEmptyTrash = { showEmptyTrashConfirm = true }
                    )
                }
            }
        }

        // Floating Action Button to create new document (hidden in Recycle Bin)
        if (selectedTab != 3 || selectedFolder != null) {
            FloatingActionButton(
                onClick = { onCreateDocument(selectedFolder?.id) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .testTag("docs_fab_create")
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.action_new_document))
            }
        }
    }

    // Document options dialog
    docMenuTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { docMenuTarget = null },
            title = { Text(target.title.ifBlank { stringResource(R.string.editor_title_hint) }, maxLines = 1) },
            text = {
                Column {
                    ActionSheetRow(Icons.Filled.DriveFileRenameOutline, stringResource(R.string.action_rename)) {
                        docMenuTarget = null
                        docToRename = target
                    }
                    ActionSheetRow(Icons.Filled.ContentCopy, stringResource(R.string.action_duplicate)) {
                        docMenuTarget = null
                        onDuplicateDocument(target)
                    }
                    ActionSheetRow(Icons.Filled.DriveFileMove, stringResource(R.string.action_move_folder)) {
                        docMenuTarget = null
                        docToMove = target
                    }
                    ActionSheetRow(Icons.Filled.Share, "Share plain text") {
                        docMenuTarget = null
                        DocumentExporter.sharePlainText(context, target)
                            .onFailure { onNotify("Could not share document") }
                    }
                    ActionSheetRow(Icons.Filled.Info, stringResource(R.string.action_details)) {
                        docMenuTarget = null
                        docDetailsTarget = target
                    }
                    ActionSheetRow(
                        icon = Icons.Filled.Delete,
                        label = stringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.error
                    ) {
                        docMenuTarget = null
                        docToTrash = target
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { docMenuTarget = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showNewFolderDialog) {
        TextInputDialog(
            title = stringResource(R.string.action_create_folder),
            initialValue = "",
            placeholder = "Folder name",
            confirmLabel = "Create",
            onDismiss = { showNewFolderDialog = false },
            onConfirm = { name ->
                onCreateFolder(name, folders.size % FolderSwatches.size)
                showNewFolderDialog = false
            }
        )
    }

    folderToRename?.let { folder ->
        TextInputDialog(
            title = "Rename Folder",
            initialValue = folder.name,
            placeholder = "Folder name",
            confirmLabel = stringResource(R.string.action_save),
            onDismiss = { folderToRename = null },
            onConfirm = { name ->
                onRenameFolder(folder, name)
                folderToRename = null
            }
        )
    }

    folderToDelete?.let { folder ->
        ConfirmActionDialog(
            title = "Delete folder?",
            message = "Documents inside \"${folder.name}\" will remain safely in All Documents.",
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            onDismiss = { folderToDelete = null },
            onConfirm = {
                onDeleteFolder(folder.id)
                folderToDelete = null
            }
        )
    }

    docToRename?.let { doc ->
        TextInputDialog(
            title = stringResource(R.string.action_rename),
            initialValue = doc.title,
            placeholder = stringResource(R.string.editor_title_hint),
            confirmLabel = stringResource(R.string.action_save),
            onDismiss = { docToRename = null },
            onConfirm = { name ->
                onRenameDocument(doc.id, name)
                docToRename = null
            }
        )
    }

    docToMove?.let { doc ->
        AlertDialog(
            onDismissRequest = { docToMove = null },
            title = { Text(stringResource(R.string.action_move_folder)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ActionSheetRow(
                        icon = Icons.Outlined.Description,
                        label = "No folder (Root)"
                    ) {
                        onMoveDocument(doc.id, null)
                        docToMove = null
                    }
                    folders.forEach { folder ->
                        ActionSheetRow(
                            icon = Icons.Filled.Folder,
                            label = folder.name,
                            tint = FolderSwatches[folder.colorIndex % FolderSwatches.size]
                        ) {
                            onMoveDocument(doc.id, folder.id)
                            docToMove = null
                        }
                    }
                    if (folders.isEmpty()) {
                        Text(
                            text = "No folders yet. Create a folder first.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { docToMove = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    docDetailsTarget?.let { doc ->
        val lang = WritingLanguage.fromCode(doc.languageCode)
        val fmt = DocumentFormat.fromCode(doc.formatCode)
        AlertDialog(
            onDismissRequest = { docDetailsTarget = null },
            title = { Text(stringResource(R.string.action_details)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DetailLine("Title", doc.title.ifBlank { "Untitled Document" })
                    DetailLine("Language", "${lang.displayName} (${lang.code})")
                    DetailLine("Format", fmt.label)
                    DetailLine("Folder", doc.folderId?.let { folderLookup[it] } ?: "None")
                    DetailLine("Words", TextUtilities.countWords(doc.content).toString())
                    DetailLine("Characters", TextUtilities.countCharacters(doc.content).toString())
                    DetailLine("Created", TextUtilities.formatFullDate(doc.createdAt))
                    DetailLine("Modified", TextUtilities.formatFullDate(doc.modifiedAt))
                    DetailLine("ID", doc.id.take(12) + "…")
                }
            },
            confirmButton = {
                Button(onClick = { docDetailsTarget = null }) { Text("Done") }
            }
        )
    }

    docToTrash?.let { doc ->
        ConfirmActionDialog(
            title = stringResource(R.string.confirm_delete_title),
            message = stringResource(R.string.confirm_delete_message),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            onDismiss = { docToTrash = null },
            onConfirm = {
                onMoveToTrash(doc.id)
                docToTrash = null
            }
        )
    }

    docToDeleteForever?.let { doc ->
        ConfirmActionDialog(
            title = stringResource(R.string.confirm_permanent_delete_title),
            message = stringResource(R.string.confirm_permanent_delete_message),
            confirmLabel = stringResource(R.string.action_delete_forever),
            isDestructive = true,
            onDismiss = { docToDeleteForever = null },
            onConfirm = {
                onDeletePermanently(doc.id)
                docToDeleteForever = null
            }
        )
    }

    if (showEmptyTrashConfirm) {
        ConfirmActionDialog(
            title = "Empty Recycle Bin?",
            message = "All ${deletedDocuments.size} deleted document(s) will be permanently removed.",
            confirmLabel = "Empty Bin",
            isDestructive = true,
            onDismiss = { showEmptyTrashConfirm = false },
            onConfirm = {
                onEmptyTrash()
                showEmptyTrashConfirm = false
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Document") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            showImportDialog = false
                            importTxtLauncher.launch(arrayOf("text/plain", "text/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Import TXT (UTF-8)")
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            "• PDF text extraction is not bundled offline in this build (no heavy native PDF parser included).\n• DOCX import/export is planned for a future release and is intentionally not faked.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun DocumentListContent(
    documents: List<DocumentEntity>,
    folderLookup: Map<String, String>,
    emptyTitle: String,
    emptySubtitle: String,
    onOpenDocument: (String) -> Unit,
    onToggleFavorite: (DocumentEntity) -> Unit,
    onMoreClick: (DocumentEntity) -> Unit
) {
    if (documents.isEmpty()) {
        EmptyStateBlock(Icons.Outlined.Description, emptyTitle, emptySubtitle)
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(documents, key = { it.id }) { doc ->
                DocumentRowCard(
                    document = doc,
                    folderName = doc.folderId?.let { folderLookup[it] },
                    onClick = { onOpenDocument(doc.id) },
                    onToggleFavorite = { onToggleFavorite(doc) },
                    onMoreClick = { onMoreClick(doc) }
                )
            }
        }
    }
}

@Composable
private fun FoldersTabContent(
    folders: List<FolderEntity>,
    documents: List<DocumentEntity>,
    onFolderClick: (FolderEntity) -> Unit,
    onCreateFolder: () -> Unit,
    onRenameFolder: (FolderEntity) -> Unit,
    onDeleteFolder: (FolderEntity) -> Unit
) {
    if (folders.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.FolderOpen,
                contentDescription = null,
                tint = SgSkyBlue,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text("No folders yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Organize your writing by language, topic, or project.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(onClick = onCreateFolder) {
                Icon(Icons.Filled.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_create_folder))
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(folders, key = { it.id }) { folder ->
                val count = documents.count { it.folderId == folder.id }
                val swatch = FolderSwatches[folder.colorIndex % FolderSwatches.size]
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onFolderClick(folder) },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(swatch.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Folder, contentDescription = null, tint = swatch)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(folder.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                "$count document${if (count == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onRenameFolder(folder) }) {
                            Icon(Icons.Filled.DriveFileRenameOutline, contentDescription = "Rename folder", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDeleteFolder(folder) }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Delete folder",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecycleBinTabContent(
    deletedDocuments: List<DocumentEntity>,
    onRestore: (String) -> Unit,
    onDeleteForever: (DocumentEntity) -> Unit,
    onEmptyTrash: () -> Unit
) {
    if (deletedDocuments.isEmpty()) {
        EmptyStateBlock(
            icon = Icons.Outlined.DeleteOutline,
            title = "Recycle Bin is empty",
            subtitle = "Deleted documents stay here safely until you restore or remove them."
        )
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${deletedDocuments.size} item(s) in bin",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = onEmptyTrash) {
                        Text("Empty Bin", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            items(deletedDocuments, key = { it.id }) { doc ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = doc.title.ifBlank { "Untitled Document" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                text = "Deleted ${doc.deletedAt?.let { TextUtilities.formatTimestamp(it) } ?: "recently"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onRestore(doc.id) }) {
                            Icon(Icons.Filled.RestoreFromTrash, contentDescription = stringResource(R.string.action_restore), tint = SgDeepPink)
                        }
                        IconButton(onClick = { onDeleteForever(doc) }) {
                            Icon(Icons.Filled.DeleteForever, contentDescription = stringResource(R.string.action_delete_forever), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStateBlock(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
        Spacer(modifier = Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ActionSheetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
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
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = tint)
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

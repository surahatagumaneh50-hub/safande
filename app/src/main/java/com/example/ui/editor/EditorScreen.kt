package com.example.ui.editor

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.ViewHeadline
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AttachmentType
import com.example.data.RichTextCodec
import com.example.editor.EditorFontFamilyChoice
import com.example.editor.EditorViewModel
import com.example.editor.SaveStatus
import com.example.export.DocumentExporter
import com.example.export.QuoteImageExporter
import com.example.keyboard.KeyboardLayouts
import com.example.models.TextAlignMode
import com.example.models.WritingLanguage
import com.example.repository.DocumentRepository
import com.example.settings.AppSettings
import com.example.ui.theme.ArabicFontFamily
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.SgDeepPink
import com.example.utilities.TextUtilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private val TextColorSwatches = listOf(
    "#101827" to Color(0xFF101827),
    "#0284C7" to Color(0xFF0284C7),
    "#FF1493" to Color(0xFFFF1493),
    "#7C3AED" to Color(0xFF7C3AED),
    "#059669" to Color(0xFF059669),
    "#D97706" to Color(0xFFD97706),
    "#DC2626" to Color(0xFFDC2626),
    "#FFFFFF" to Color(0xFFFFFFFF)
)

private val HighlightColorSwatches = listOf(
    "#FEF08A" to Color(0xFFFEF08A),
    "#BAE6FD" to Color(0xFFBAE6FD),
    "#FBCFE8" to Color(0xFFFBCFE8),
    "#BBF7D0" to Color(0xFFBBF7D0),
    "#DDD6FE" to Color(0xFFDDD6FE),
    "#FED7AA" to Color(0xFFFED7AA)
)

@Composable
fun EditorScreen(
    documentId: String,
    repository: DocumentRepository,
    settings: AppSettings,
    onNavigateBack: () -> Unit,
    onNotify: (String) -> Unit
) {
    val viewModel: EditorViewModel = viewModel(
        key = "editor_$documentId",
        factory = EditorViewModel.Factory(documentId, repository)
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val versions by viewModel.versions.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var isFullScreen by remember { mutableStateOf(false) }
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var findMatchIndex by remember { mutableIntStateOf(0) }
    var showSpecialChars by remember { mutableStateOf(true) }

    var showLanguageMenu by remember { mutableStateOf(false) }
    var showFontSizeMenu by remember { mutableStateOf(false) }
    var showFontFamilyMenu by remember { mutableStateOf(false) }
    var showTextColorDialog by remember { mutableStateOf(false) }
    var showHighlightDialog by remember { mutableStateOf(false) }
    var showTableDialog by remember { mutableStateOf(false) }
    var showPageChromeDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }
    var showVoiceDialog by remember { mutableStateOf(false) }

    LaunchedEffect(settings.autoSaveEnabled, settings.autoSaveDelaySeconds) {
        viewModel.configureAutoSave(settings.autoSaveEnabled, settings.autoSaveDelaySeconds)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                viewModel.saveNow()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            viewModel.saveNow()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler {
        if (isFullScreen) {
            isFullScreen = false
        } else {
            viewModel.saveNow()
            onNavigateBack()
        }
    }

    // Zero-permission Android Photo Picker for image attachments
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    runCatching {
                        val dir = File(context.filesDir, "attachments").apply { mkdirs() }
                        val target = File(dir, "img_${UUID.randomUUID()}.jpg")
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            target.outputStream().use { output -> input.copyTo(output) }
                        } ?: error("Cannot read image")
                        target.absolutePath
                    }
                }
                savedPath.onSuccess { path ->
                    viewModel.addAttachment(
                        type = AttachmentType.IMAGE,
                        path = path,
                        label = "Image ${state.attachments.count { it.type == AttachmentType.IMAGE } + 1}"
                    )
                    onNotify("Image attached")
                }.onFailure {
                    onNotify("Could not attach image")
                }
            }
        }
    }

    val exportTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            val doc = viewModel.toDocumentEntity()
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        DocumentExporter.writeTxt(out, doc)
                    } ?: Result.failure(IllegalStateException("Could not open destination"))
                }
                res.onSuccess { onNotify("TXT exported successfully") }
                    .onFailure { onNotify("TXT export failed: ${it.message}") }
            }
        }
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val doc = viewModel.toDocumentEntity()
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        DocumentExporter.writePdf(context, out, doc)
                    } ?: Result.failure(IllegalStateException("Could not open destination"))
                }
                res.onSuccess { onNotify("PDF exported successfully") }
                    .onFailure { onNotify("PDF export failed: ${it.message}") }
            }
        }
    }

    val matches = remember(state.textValue.text, findQuery) {
        if (findQuery.isBlank()) emptyList()
        else {
            val source = state.textValue.text.lowercase()
            val target = findQuery.lowercase()
            buildList {
                var idx = source.indexOf(target)
                while (idx >= 0) {
                    add(idx to (idx + target.length))
                    idx = source.indexOf(target, idx + target.length.coerceAtLeast(1))
                }
            }
        }
    }

    if (state.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (state.notFound) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Document not found", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(12.dp))
            TextButton(onClick = onNavigateBack) { Text("Return") }
        }
        return
    }

    val isRtl = state.language.isRtl || TextUtilities.containsArabic(state.textValue.text)
    val layoutDirection = if (state.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val bodyFont = remember(state.fontFamily, isRtl) {
        when {
            isRtl || state.fontFamily == EditorFontFamilyChoice.ARABIC -> ArabicFontFamily
            state.fontFamily == EditorFontFamilyChoice.SERIF -> FontFamily.Serif
            state.fontFamily == EditorFontFamilyChoice.MONO -> FontFamily.Monospace
            else -> BodyFontFamily
        }
    }
    val textAlign = when (state.alignment) {
        TextAlignMode.CENTER -> TextAlign.Center
        TextAlignMode.END -> TextAlign.End
        TextAlignMode.START -> TextAlign.Start
    }

    val spanVisualTransformation = remember(state.spans, state.textValue.text) {
        VisualTransformation { annotated ->
            TransformedText(RichTextCodec.toAnnotatedString(annotated.text, state.spans), OffsetMapping.Identity)
        }
    }

    val wordCount = remember(state.textValue.text) { TextUtilities.countWords(state.textValue.text) }
    val charCount = state.textValue.text.length
    val imageAttachments = remember(state.attachments) { state.attachments.filter { it.type == AttachmentType.IMAGE } }
    val audioAttachments = remember(state.attachments) { state.attachments.filter { it.type == AttachmentType.AUDIO } }
    val clipboard = remember { context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Top App Bar
        AnimatedVisibility(visible = !isFullScreen) {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, shadowElevation = 1.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            viewModel.saveNow()
                            onNavigateBack()
                        },
                        modifier = Modifier.testTag("editor_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }

                    Box {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showLanguageMenu = true }
                                .testTag("editor_language_button"),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${state.language.shortBadge} ▾",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        DropdownMenu(expanded = showLanguageMenu, onDismissRequest = { showLanguageMenu = false }) {
                            WritingLanguage.entries.forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text("${lang.displayName} (${lang.nativeName})") },
                                    trailingIcon = if (lang == state.language) {
                                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    onClick = {
                                        viewModel.setLanguage(lang)
                                        showLanguageMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))
                    SaveStatusIndicator(status = state.saveStatus, modifier = Modifier.weight(1f))

                    IconButton(onClick = { showAiDialog = true }, modifier = Modifier.testTag("editor_ai_button")) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = "AI Writing Assistant", tint = SgDeepPink, modifier = Modifier.size(21.dp))
                    }
                    IconButton(onClick = { showVoiceDialog = true }, modifier = Modifier.testTag("editor_voice_button")) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = "Voice Studio", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
                    }
                    IconButton(onClick = { viewModel.toggleFavorite() }, modifier = Modifier.testTag("editor_favorite_button")) {
                        Icon(
                            imageVector = if (state.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = stringResource(R.string.cd_favorite),
                            tint = if (state.isFavorite) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = { showFindBar = !showFindBar }, modifier = Modifier.testTag("editor_find_button")) {
                        Icon(Icons.Filled.FindReplace, contentDescription = "Find and replace", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { showExportDialog = true }, modifier = Modifier.testTag("editor_export_button")) {
                        Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.editor_export_share), modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { isFullScreen = true }, modifier = Modifier.testTag("editor_fullscreen_button")) {
                        Icon(Icons.Filled.Fullscreen, contentDescription = stringResource(R.string.cd_fullscreen), modifier = Modifier.size(21.dp))
                    }
                }
            }
        }

        AnimatedVisibility(visible = isFullScreen) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SaveStatusIndicator(status = state.saveStatus, modifier = Modifier.weight(1f))
                IconButton(onClick = { isFullScreen = false }) {
                    Icon(Icons.Filled.FullscreenExit, contentDescription = stringResource(R.string.cd_fullscreen))
                }
            }
        }

        // Find & Replace Bar
        AnimatedVisibility(visible = showFindBar && !isFullScreen) {
            Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = findQuery,
                            onValueChange = { findQuery = it; findMatchIndex = 0 },
                            placeholder = { Text(stringResource(R.string.editor_find_hint)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (matches.isEmpty()) "0" else "${findMatchIndex + 1}/${matches.size}",
                            style = MaterialTheme.typography.labelMedium
                        )
                        IconButton(
                            enabled = matches.isNotEmpty(),
                            onClick = {
                                val next = (findMatchIndex - 1 + matches.size) % matches.size
                                findMatchIndex = next
                                val (s, e) = matches[next]
                                viewModel.selectRange(s, e)
                            }
                        ) { Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Previous match") }
                        IconButton(
                            enabled = matches.isNotEmpty(),
                            onClick = {
                                val next = (findMatchIndex + 1) % matches.size
                                findMatchIndex = next
                                val (s, e) = matches[next]
                                viewModel.selectRange(s, e)
                            }
                        ) { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Next match") }
                        IconButton(onClick = { showFindBar = false; findQuery = ""; replaceQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close find and replace")
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = replaceQuery,
                            onValueChange = { replaceQuery = it },
                            placeholder = { Text("Replace with…") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            enabled = matches.isNotEmpty(),
                            onClick = {
                                val safeIdx = findMatchIndex.coerceIn(0, matches.lastIndex)
                                val (s, e) = matches[safeIdx]
                                viewModel.replaceCurrentMatch(s, e, replaceQuery)
                            }
                        ) { Text("Replace") }
                        OutlinedButton(
                            enabled = matches.isNotEmpty(),
                            onClick = {
                                val count = viewModel.replaceAll(findQuery, replaceQuery)
                                onNotify("Replaced $count occurrence(s)")
                            }
                        ) { Text("All") }
                    }
                }
            }
        }

        // Document Canvas
        val scrollState = rememberScrollState()
        CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                if (state.headerText.isNotBlank()) {
                    Text(
                        text = state.headerText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        textAlign = TextAlign.Center
                    )
                }

                BasicTextField(
                    value = state.title,
                    onValueChange = viewModel::onTitleChanged,
                    textStyle = TextStyle(
                        fontFamily = bodyFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        lineHeight = 30.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = textAlign
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    singleLine = false,
                    maxLines = 3,
                    decorationBox = { inner ->
                        Box {
                            if (state.title.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.editor_title_hint),
                                    style = TextStyle(
                                        fontFamily = bodyFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    )
                                )
                            }
                            inner()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("editor_title_input")
                )

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(14.dp))

                BasicTextField(
                    value = state.textValue,
                    onValueChange = viewModel::onTextValueChanged,
                    visualTransformation = spanVisualTransformation,
                    textStyle = TextStyle(
                        fontFamily = bodyFont,
                        fontWeight = FontWeight.Normal,
                        fontSize = state.fontSizeSp.sp,
                        lineHeight = (state.fontSizeSp * 1.55f).sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = textAlign
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { inner ->
                        Box(modifier = Modifier.fillMaxWidth().padding(bottom = 28.dp)) {
                            if (state.textValue.text.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.editor_body_hint),
                                    style = TextStyle(
                                        fontFamily = bodyFont,
                                        fontSize = state.fontSizeSp.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    )
                                )
                            }
                            inner()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("editor_body_input")
                )

                // Attached Images Strip
                if (imageAttachments.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Attached Images (${imageAttachments.size})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        imageAttachments.forEach { img ->
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                AsyncImage(
                                    model = File(img.path),
                                    contentDescription = img.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                IconButton(
                                    onClick = { viewModel.removeAttachment(img.id) },
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.65f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Remove image", tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                if (audioAttachments.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.clickable { showVoiceDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "${audioAttachments.size} voice note(s) attached — tap to play",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                if (state.footerText.isNotBlank() || state.showPageNumbers) {
                    Spacer(modifier = Modifier.height(24.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(6.dp))
                    val footerLine = buildString {
                        if (state.footerText.isNotBlank()) append(state.footerText)
                        if (state.showPageNumbers) {
                            if (isNotEmpty()) append("  •  ")
                            append("Page 1")
                        }
                    }
                    Text(
                        text = footerLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Special-Character Insertion Strip
        AnimatedVisibility(visible = showSpecialChars && !isFullScreen) {
            val chars = remember(state.language, settings.customSoninkeCharacters) {
                KeyboardLayouts.specialCharsPanel(state.language, settings.customSoninkeCharacters)
            }
            Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.language.shortBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SgDeepPink,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    chars.forEach { ch ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewModel.insertAtCursor(ch) },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = ch,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = bodyFont),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Phase 2 Rich Editing Toolbar
        AnimatedVisibility(visible = !isFullScreen) {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, shadowElevation = 4.dp) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ToolbarIcon(Icons.AutoMirrored.Filled.Undo, stringResource(R.string.cd_undo), enabled = state.canUndo) { viewModel.undo() }
                        ToolbarIcon(Icons.AutoMirrored.Filled.Redo, stringResource(R.string.cd_redo), enabled = state.canRedo) { viewModel.redo() }
                        ToolbarIcon(Icons.Filled.Save, "Save document") {
                            viewModel.saveNow()
                            onNotify("Document saved locally")
                        }
                        ToolbarDivider()
                        ToolbarIcon(Icons.Filled.FormatBold, "Bold") {
                            if (state.textValue.selection.collapsed) onNotify("Select text to apply Bold")
                            else viewModel.toggleFormatting(bold = true)
                        }
                        ToolbarIcon(Icons.Filled.FormatItalic, "Italic") {
                            if (state.textValue.selection.collapsed) onNotify("Select text to apply Italic")
                            else viewModel.toggleFormatting(italic = true)
                        }
                        ToolbarIcon(Icons.Filled.FormatUnderlined, "Underline") {
                            if (state.textValue.selection.collapsed) onNotify("Select text to apply Underline")
                            else viewModel.toggleFormatting(underline = true)
                        }
                        ToolbarIcon(Icons.Filled.FormatStrikethrough, "Strikethrough") {
                            if (state.textValue.selection.collapsed) onNotify("Select text to apply Strikethrough")
                            else viewModel.toggleFormatting(strikethrough = true)
                        }
                        ToolbarIcon(Icons.Filled.FormatColorText, "Text color") {
                            if (state.textValue.selection.collapsed) onNotify("Select text to change color")
                            else showTextColorDialog = true
                        }
                        ToolbarIcon(Icons.Filled.FormatColorFill, "Highlight color") {
                            if (state.textValue.selection.collapsed) onNotify("Select text to highlight")
                            else showHighlightDialog = true
                        }
                        ToolbarDivider()
                        Box {
                            ToolbarIcon(Icons.Filled.FontDownload, "Font family") { showFontFamilyMenu = true }
                            DropdownMenu(expanded = showFontFamilyMenu, onDismissRequest = { showFontFamilyMenu = false }) {
                                EditorFontFamilyChoice.entries.forEach { family ->
                                    DropdownMenuItem(
                                        text = { Text(family.label) },
                                        trailingIcon = if (family == state.fontFamily) {
                                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        } else null,
                                        onClick = {
                                            viewModel.setFontFamily(family)
                                            showFontFamilyMenu = false
                                        }
                                    )
                                }
                            }
                        }
                        Box {
                            ToolbarIcon(Icons.Filled.FormatSize, "Font size") { showFontSizeMenu = true }
                            DropdownMenu(expanded = showFontSizeMenu, onDismissRequest = { showFontSizeMenu = false }) {
                                listOf(14f, 16f, 17f, 19f, 22f, 26f, 30f).forEach { sz ->
                                    DropdownMenuItem(
                                        text = { Text("${sz.toInt()} sp") },
                                        trailingIcon = if (sz == state.fontSizeSp) {
                                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        } else null,
                                        onClick = {
                                            viewModel.setFontSize(sz)
                                            showFontSizeMenu = false
                                        }
                                    )
                                }
                            }
                        }
                        ToolbarIcon(Icons.AutoMirrored.Filled.FormatAlignLeft, "Align start", active = state.alignment == TextAlignMode.START) {
                            viewModel.setAlignment(TextAlignMode.START)
                        }
                        ToolbarIcon(Icons.Filled.FormatAlignCenter, "Align center", active = state.alignment == TextAlignMode.CENTER) {
                            viewModel.setAlignment(TextAlignMode.CENTER)
                        }
                        ToolbarIcon(Icons.AutoMirrored.Filled.FormatAlignRight, "Align end", active = state.alignment == TextAlignMode.END) {
                            viewModel.setAlignment(TextAlignMode.END)
                        }
                        ToolbarDivider()
                        ToolbarIcon(Icons.AutoMirrored.Filled.FormatListBulleted, "Bulleted list") { viewModel.toggleBulletList() }
                        ToolbarIcon(Icons.Filled.FormatListNumbered, "Numbered list") { viewModel.toggleNumberedList() }
                        ToolbarIcon(Icons.Filled.TableChart, "Insert table") { showTableDialog = true }
                        ToolbarIcon(Icons.Filled.Image, "Attach image") {
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        ToolbarIcon(Icons.Filled.ViewHeadline, "Header, footer and page numbers") { showPageChromeDialog = true }
                        ToolbarIcon(Icons.Filled.History, "Version history") { showHistoryDialog = true }
                        ToolbarDivider()
                        ToolbarIcon(Icons.Filled.SelectAll, "Select all") { viewModel.selectAll() }
                        ToolbarIcon(Icons.Filled.ContentCopy, "Copy") {
                            val sel = state.textValue.selection
                            val toCopy = if (sel.collapsed) state.textValue.text else state.textValue.text.substring(sel.min, sel.max)
                            clipboard?.setPrimaryClip(ClipData.newPlainText("SONINKE TEXT", toCopy))
                            onNotify("Copied")
                        }
                        ToolbarIcon(Icons.Filled.ContentCut, "Cut") {
                            val sel = state.textValue.selection
                            if (!sel.collapsed) {
                                clipboard?.setPrimaryClip(ClipData.newPlainText("SONINKE TEXT", state.textValue.text.substring(sel.min, sel.max)))
                                viewModel.insertAtCursor("")
                                onNotify("Cut")
                            }
                        }
                        ToolbarIcon(Icons.Filled.ContentPaste, "Paste") {
                            val pasted = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                            if (!pasted.isNullOrEmpty()) viewModel.insertAtCursor(pasted)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$wordCount words  •  $charCount chars  •  ${state.fontFamily.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (showSpecialChars) "Hide ŊƝ" else "Show ŊƝ",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = SgDeepPink,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { showSpecialChars = !showSpecialChars }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }

    // Dialogs
    if (showTextColorDialog) {
        ColorSwatchDialog(
            title = "Text Color",
            swatches = TextColorSwatches,
            onSelectHex = { viewModel.toggleFormatting(textColorHex = it) },
            onClear = { viewModel.toggleFormatting(clearTextColor = true) },
            onDismiss = { showTextColorDialog = false }
        )
    }

    if (showHighlightDialog) {
        ColorSwatchDialog(
            title = "Highlight Color",
            swatches = HighlightColorSwatches,
            onSelectHex = { viewModel.toggleFormatting(highlightColorHex = it) },
            onClear = { viewModel.toggleFormatting(clearHighlightColor = true) },
            onDismiss = { showHighlightDialog = false }
        )
    }

    if (showTableDialog) {
        InsertTableDialog(
            onInsert = { r, c -> viewModel.insertTable(r, c) },
            onDismiss = { showTableDialog = false }
        )
    }

    if (showPageChromeDialog) {
        PageChromeDialog(
            initialHeader = state.headerText,
            initialFooter = state.footerText,
            initialShowPageNumbers = state.showPageNumbers,
            onSave = { h, f, num -> viewModel.setPageChrome(h, f, num) },
            onDismiss = { showPageChromeDialog = false }
        )
    }

    if (showHistoryDialog) {
        VersionHistoryDialog(
            versions = versions,
            onSaveSnapshot = { label ->
                viewModel.saveVersionSnapshot(label) { ok ->
                    onNotify(if (ok) "Snapshot saved" else "Could not save snapshot")
                }
            },
            onRestore = {
                viewModel.restoreVersion(it)
                onNotify("Restored \"${it.label}\"")
            },
            onDelete = { viewModel.deleteVersion(it) },
            onDismiss = { showHistoryDialog = false }
        )
    }

    if (showExportDialog) {
        val currentDoc = viewModel.toDocumentEntity()
        val baseName = TextUtilities.sanitizeFileName(currentDoc.title)
        ExportOptionsDialog(
            onSaveTxt = { exportTxtLauncher.launch("$baseName.txt") },
            onSavePdf = { exportPdfLauncher.launch("$baseName.pdf") },
            onShareText = {
                DocumentExporter.sharePlainText(context, currentDoc)
                    .onFailure { onNotify("Share failed: ${it.message}") }
            },
            onSharePdf = {
                scope.launch {
                    val fileResult = withContext(Dispatchers.IO) {
                        DocumentExporter.exportPdfToCache(context, currentDoc)
                    }
                    fileResult.onSuccess { file ->
                        DocumentExporter.shareFile(context, file, "application/pdf", "Share PDF")
                    }.onFailure { onNotify("PDF share failed: ${it.message}") }
                }
            },
            onShareQuoteImage = { style ->
                val quote = viewModel.selectedOrFullText().ifBlank { currentDoc.title }
                QuoteImageExporter.renderAndShareQuote(
                    context = context,
                    quoteText = quote,
                    subtitle = currentDoc.title.takeIf { it != quote }.orEmpty(),
                    accentStyle = style
                ).onFailure { onNotify("Quote image failed: ${it.message}") }
            },
            onPrint = {
                DocumentExporter.printDocument(context, currentDoc)
                    .onFailure { onNotify("Print unavailable: ${it.message}") }
            },
            onDismiss = { showExportDialog = false }
        )
    }

    if (showAiDialog) {
        Dialog(onDismissRequest = { showAiDialog = false }) {
            AiAssistantDialog(
                selectedText = viewModel.selectedOrFullText(),
                sourceLanguage = state.language,
                onAcceptProposal = { text, isTitle -> viewModel.applyAiText(text, isTitle) },
                onDismiss = { showAiDialog = false }
            )
        }
    }

    if (showVoiceDialog) {
        Dialog(onDismissRequest = { showVoiceDialog = false }) {
            VoiceStudioDialog(
                documentText = state.textValue.text,
                language = state.language,
                audioAttachments = audioAttachments,
                onDictatedText = { viewModel.insertAtCursor(it) },
                onAddVoiceNote = { path, label -> viewModel.addAttachment(AttachmentType.AUDIO, path, label) },
                onDeleteAttachment = { viewModel.removeAttachment(it) },
                onNotify = onNotify,
                onDismiss = { showVoiceDialog = false }
            )
        }
    }
}

@Composable
private fun SaveStatusIndicator(status: SaveStatus, modifier: Modifier = Modifier) {
    val (label, dotColor) = when (status) {
        SaveStatus.SAVED -> stringResource(R.string.editor_saved) to Color(0xFF10B981)
        SaveStatus.SAVING -> stringResource(R.string.editor_saving) to Color(0xFF38BDF8)
        SaveStatus.UNSAVED -> stringResource(R.string.editor_unsaved) to Color(0xFFF59E0B)
        SaveStatus.ERROR -> "Error" to Color(0xFFE11D48)
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ToolbarIcon(
    icon: ImageVector,
    cd: String,
    enabled: Boolean = true,
    active: Boolean = false,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            imageVector = icon,
            contentDescription = cd,
            tint = when {
                !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                active -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ToolbarDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .width(1.dp)
            .height(22.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

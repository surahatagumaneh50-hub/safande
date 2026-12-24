package com.example.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.keyboard.KeyboardStatusHelper
import com.example.ui.MainViewModel
import com.example.ui.admin.AdminPanelScreen
import com.example.ui.community.CommunityScreen
import com.example.ui.components.SoninkeSplashOverlay
import com.example.ui.dictionary.DictionaryScreen
import com.example.ui.documents.DocumentsScreen
import com.example.ui.editor.EditorScreen
import com.example.ui.home.HomeScreen
import com.example.ui.keyboard.KeyboardScreen
import com.example.ui.learning.LearningScreen
import com.example.ui.profile.ProfileScreen
import com.example.ui.saved.SavedWordsScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.translate.TranslateScreen
import com.example.ui.voice.VoiceStudioScreen

object AppRoutes {
    const val HOME = "home"
    const val KEYBOARD = "keyboard"
    const val TRANSLATE = "translate"
    const val DICTIONARY = "dictionary"
    const val PROFILE = "profile"

    // Secondary routes accessible from Home quick access cards and Profile
    const val DOCUMENTS = "documents"
    const val VOICE = "voice"
    const val LEARNING = "learning"
    const val COMMUNITY = "community"
    const val SAVED = "saved"
    const val ADMIN = "admin"
    const val SETTINGS = "settings"
    const val EDITOR = "editor/{docId}"

    fun editorRoute(docId: String): String = "editor/$docId"
}

private data class TopLevelTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

// Exact 5 primary tabs required by the redesigned SONINKE TEXT ecosystem
private val topLevelTabs = listOf(
    TopLevelTab(AppRoutes.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TopLevelTab(AppRoutes.KEYBOARD, R.string.nav_keyboard, Icons.Filled.Keyboard, Icons.Outlined.Keyboard, "nav_keyboard"),
    TopLevelTab(AppRoutes.TRANSLATE, R.string.nav_translate, Icons.Filled.Translate, Icons.Outlined.Translate, "nav_translate"),
    TopLevelTab(AppRoutes.DICTIONARY, R.string.nav_dictionary, Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook, "nav_dictionary"),
    TopLevelTab(AppRoutes.PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

@Composable
fun SoninkeTextAppRoot(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showSplash by rememberSaveable { mutableStateOf(true) }

    val activeDocuments by viewModel.activeDocuments.collectAsStateWithLifecycle()
    val deletedDocuments by viewModel.deletedDocuments.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val dictEntries by viewModel.dictionaryEntries.collectAsStateWithLifecycle()
    val dictFavorites by viewModel.dictionaryFavorites.collectAsStateWithLifecycle()
    val dictRecent by viewModel.dictionaryRecent.collectAsStateWithLifecycle()
    val dictQueue by viewModel.dictionaryQueue.collectAsStateWithLifecycle()
    val isDictSeeding by viewModel.isDictionarySeeding.collectAsStateWithLifecycle()

    val translationHistory by viewModel.translationHistory.collectAsStateWithLifecycle()
    val favoriteTranslations by viewModel.favoriteTranslations.collectAsStateWithLifecycle()
    val learningProgress by viewModel.learningProgress.collectAsStateWithLifecycle()
    val communityPosts by viewModel.communityPosts.collectAsStateWithLifecycle()
    val moderationPosts by viewModel.moderationPosts.collectAsStateWithLifecycle()
    val contentReports by viewModel.contentReports.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val adminRoles by viewModel.adminRoles.collectAsStateWithLifecycle()

    var docsInitialTab by remember { mutableIntStateOf(0) }
    var keyboardStatus by remember { mutableStateOf(KeyboardStatusHelper.getStatus(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                keyboardStatus = KeyboardStatusHelper.getStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showChrome = currentRoute in topLevelTabs.map { it.route }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(AppRoutes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (showChrome && !useRail) {
                        NavigationBar {
                            topLevelTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showChrome && useRail) {
                        NavigationRail(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                            topLevelTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = AppRoutes.HOME,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(AppRoutes.HOME) {
                            HomeScreen(
                                displayName = settings.profileDisplayName,
                                appLanguage = settings.appLanguage,
                                recentDocuments = activeDocuments,
                                folders = folders,
                                storageStats = storageStats,
                                dictionaryEntries = dictEntries,
                                favoriteWords = dictFavorites,
                                recentlyUsedTools = settings.recentlyUsedTools,
                                notifications = notifications,
                                isKeyboardEnabled = keyboardStatus.isEnabled,
                                onSelectAppLanguage = viewModel::setAppLanguage,
                                onOpenProfile = { navigateTopLevel(AppRoutes.PROFILE) },
                                onOpenKeyboard = {
                                    viewModel.recordToolUsed("keyboard")
                                    navigateTopLevel(AppRoutes.KEYBOARD)
                                },
                                onOpenTranslate = {
                                    viewModel.recordToolUsed("translate")
                                    navigateTopLevel(AppRoutes.TRANSLATE)
                                },
                                onOpenDictionary = {
                                    viewModel.recordToolUsed("dictionary")
                                    navigateTopLevel(AppRoutes.DICTIONARY)
                                },
                                onOpenDocuments = {
                                    viewModel.recordToolUsed("editor")
                                    docsInitialTab = 0
                                    navController.navigate(AppRoutes.DOCUMENTS)
                                },
                                onOpenVoiceStudio = {
                                    viewModel.recordToolUsed("voice")
                                    navController.navigate(AppRoutes.VOICE)
                                },
                                onOpenLearning = {
                                    viewModel.recordToolUsed("learning")
                                    navController.navigate(AppRoutes.LEARNING)
                                },
                                onOpenCommunity = {
                                    viewModel.recordToolUsed("community")
                                    navController.navigate(AppRoutes.COMMUNITY)
                                },
                                onOpenSavedWords = {
                                    viewModel.recordToolUsed("saved")
                                    navController.navigate(AppRoutes.SAVED)
                                },
                                onCreateDocument = {
                                    viewModel.recordToolUsed("editor")
                                    viewModel.createDocument { newId ->
                                        navController.navigate(AppRoutes.editorRoute(newId))
                                    }
                                },
                                onOpenDocument = { docId ->
                                    viewModel.recordToolUsed("editor")
                                    navController.navigate(AppRoutes.editorRoute(docId))
                                },
                                onToggleDocFavorite = viewModel::toggleFavorite,
                                onToggleWordFavorite = viewModel::toggleDictionaryFavorite,
                                onMarkNotificationsRead = viewModel::markAllNotificationsRead,
                                onClearNotifications = viewModel::clearNotifications,
                                onNotify = viewModel::showMessage,
                                modifier = Modifier
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .widthIn(max = 760.dp)
                            )
                        }

                        composable(AppRoutes.KEYBOARD) {
                            KeyboardScreen(
                                settings = settings,
                                status = keyboardStatus,
                                onRefreshStatus = { keyboardStatus = KeyboardStatusHelper.getStatus(context) },
                                onSelectKeyboardTheme = viewModel::setKeyboardThemeMode,
                                onSelectKeyboardLanguage = viewModel::setKeyboardLanguage,
                                onToggleHaptic = viewModel::setHapticFeedbackEnabled,
                                onToggleNumberRow = viewModel::setShowNumberRow,
                                onSelectHeightMode = viewModel::setKeyboardHeightMode,
                                onToggleAutoCorrect = viewModel::setAutoCorrectEnabled,
                                onAddShortcut = viewModel::addCustomShortcut,
                                onRemoveShortcut = viewModel::removeCustomShortcut,
                                onUpdateCustomChars = viewModel::setCustomSoninkeCharacters,
                                onResetCustomChars = viewModel::resetCustomSoninkeCharacters,
                                onAddDictionaryWord = viewModel::addSoninkeDictionaryWord,
                                onRemoveDictionaryWord = viewModel::removeSoninkeDictionaryWord,
                                onClearDictionary = viewModel::clearSoninkeDictionary,
                                onImportDictionaryWords = viewModel::importSoninkeDictionaryWords,
                                onSelectWritingSystem = viewModel::setPreferredWritingSystem,
                                onNotify = viewModel::showMessage,
                                modifier = Modifier
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .widthIn(max = 760.dp)
                            )
                        }

                        composable(AppRoutes.TRANSLATE) {
                            TranslateScreen(
                                dictionaryEntries = dictEntries,
                                history = translationHistory,
                                onSaveTranslation = viewModel::saveTranslation,
                                onToggleFavorite = viewModel::setTranslationFavorite,
                                onDeleteTranslation = viewModel::deleteTranslation,
                                onClearHistory = viewModel::clearNonFavoriteTranslations,
                                onNotify = viewModel::showMessage,
                                modifier = Modifier
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .widthIn(max = 760.dp)
                            )
                        }

                        composable(AppRoutes.DICTIONARY) {
                            DictionaryScreen(
                                allEntries = dictEntries,
                                favorites = dictFavorites,
                                recentlyViewed = dictRecent,
                                moderationQueue = dictQueue,
                                isSeeding = isDictSeeding,
                                onAddEntry = viewModel::addDictionaryEntry,
                                onUpdateEntry = viewModel::updateDictionaryEntry,
                                onToggleFavorite = viewModel::toggleDictionaryFavorite,
                                onMarkViewed = viewModel::markDictionaryEntryViewed,
                                onSetStatus = viewModel::setDictionaryEntryStatus,
                                onDeleteEntry = viewModel::deleteDictionaryEntry,
                                onNotify = viewModel::showMessage,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                            )
                        }

                        composable(AppRoutes.PROFILE) {
                            ProfileScreen(
                                settings = settings,
                                storageStats = storageStats,
                                favoriteWordsCount = dictFavorites.size + favoriteTranslations.size,
                                dictionaryCount = dictEntries.size,
                                completedLessonsCount = learningProgress.count { it.completed },
                                onUpdateProfile = viewModel::setProfile,
                                onSetThemeMode = viewModel::setThemeMode,
                                onSetAppLanguage = viewModel::setAppLanguage,
                                onToggleNotifications = viewModel::setNotificationsEnabled,
                                onOpenDocuments = { navController.navigate(AppRoutes.DOCUMENTS) },
                                onOpenSavedWords = { navController.navigate(AppRoutes.SAVED) },
                                onOpenKeyboard = { navigateTopLevel(AppRoutes.KEYBOARD) },
                                onOpenFullSettings = { navController.navigate(AppRoutes.SETTINGS) },
                                onOpenAdminPanel = { navController.navigate(AppRoutes.ADMIN) },
                                modifier = Modifier
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .widthIn(max = 760.dp)
                            )
                        }

                        composable(AppRoutes.DOCUMENTS) {
                            DocumentsScreen(
                                activeDocuments = activeDocuments,
                                deletedDocuments = deletedDocuments,
                                folders = folders,
                                searchQuery = searchQuery,
                                sortOption = sortOption,
                                initialTab = docsInitialTab,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSortChange = viewModel::updateSortOption,
                                onCreateDocument = { folderId ->
                                    viewModel.createDocument(folderId = folderId) { newId ->
                                        navController.navigate(AppRoutes.editorRoute(newId))
                                    }
                                },
                                onOpenDocument = { docId ->
                                    navController.navigate(AppRoutes.editorRoute(docId))
                                },
                                onRenameDocument = viewModel::renameDocument,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onDuplicateDocument = viewModel::duplicateDocument,
                                onMoveDocument = viewModel::moveDocumentToFolder,
                                onMoveToTrash = viewModel::moveToTrash,
                                onRestoreFromTrash = viewModel::restoreFromTrash,
                                onDeletePermanently = viewModel::deletePermanently,
                                onEmptyTrash = viewModel::emptyTrash,
                                onCreateFolder = viewModel::createFolder,
                                onRenameFolder = viewModel::renameFolder,
                                onDeleteFolder = viewModel::deleteFolder,
                                onImportTextDocument = { title, content, lang ->
                                    viewModel.importTextDocument(title, content, lang) { newId ->
                                        navController.navigate(AppRoutes.editorRoute(newId))
                                    }
                                },
                                onNotify = viewModel::showMessage,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                            )
                        }

                        composable(AppRoutes.VOICE) {
                            VoiceStudioScreen(
                                dictionaryEntries = dictEntries,
                                onCreateDocumentFromTranscript = { text, lang ->
                                    viewModel.importTextDocument("Voice Note", text, lang) { newId ->
                                        navController.navigate(AppRoutes.editorRoute(newId))
                                    }
                                },
                                onNavigateBack = { navController.popBackStack() },
                                onNotify = viewModel::showMessage,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                            )
                        }

                        composable(AppRoutes.LEARNING) {
                            LearningScreen(
                                dictionaryEntries = dictEntries,
                                progressList = learningProgress,
                                onMarkLessonCompleted = viewModel::markLessonCompleted,
                                onOpenDictionary = { navigateTopLevel(AppRoutes.DICTIONARY) },
                                onNavigateBack = { navController.popBackStack() },
                                onNotify = viewModel::showMessage,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                            )
                        }

                        composable(AppRoutes.COMMUNITY) {
                            CommunityScreen(
                                posts = communityPosts,
                                observeComments = viewModel::observeComments,
                                onPublishPost = { cat, text, note ->
                                    viewModel.publishCommunityPost(cat, text, note)
                                },
                                onToggleLike = viewModel::togglePostLike,
                                onAddComment = viewModel::addComment,
                                onReportPost = viewModel::reportPost,
                                onNavigateBack = { navController.popBackStack() },
                                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                            )
                        }

                        composable(AppRoutes.SAVED) {
                            SavedWordsScreen(
                                favoriteWords = dictFavorites,
                                favoriteTranslations = favoriteTranslations,
                                onUnfavoriteWord = viewModel::toggleDictionaryFavorite,
                                onUnfavoriteTranslation = { id -> viewModel.setTranslationFavorite(id, false) },
                                onNavigateBack = { navController.popBackStack() },
                                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                            )
                        }

                        composable(AppRoutes.ADMIN) {
                            AdminPanelScreen(
                                adminPinHash = settings.adminPinHash,
                                storageStats = storageStats,
                                dictionaryEntries = dictEntries,
                                moderationQueue = dictQueue,
                                moderationPosts = moderationPosts,
                                contentReports = contentReports,
                                adminRoles = adminRoles,
                                translationCount = translationHistory.size,
                                onSetAdminPin = viewModel::setAdminPin,
                                onSetDictionaryStatus = viewModel::setDictionaryEntryStatus,
                                onDeleteDictionaryEntry = viewModel::deleteDictionaryEntry,
                                onSetPostApproval = viewModel::setPostApproval,
                                onDeletePost = viewModel::deletePost,
                                onResolveReport = viewModel::resolveReport,
                                onUpsertRole = viewModel::upsertAdminRole,
                                onRemoveRole = viewModel::removeAdminRole,
                                onNavigateBack = { navController.popBackStack() },
                                onNotify = viewModel::showMessage,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                            )
                        }

                        composable(AppRoutes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                storageStats = storageStats,
                                onSetAppLanguage = viewModel::setAppLanguage,
                                onSetDefaultWritingLanguage = viewModel::setDefaultWritingLanguage,
                                onSetKeyboardLanguage = viewModel::setKeyboardLanguage,
                                onSetThemeMode = viewModel::setThemeMode,
                                onSetDefaultFontSize = viewModel::setDefaultFontSizeSp,
                                onSetDefaultFormat = viewModel::setDefaultDocumentFormat,
                                onSetAutoSaveEnabled = viewModel::setAutoSaveEnabled,
                                onSetAutoSaveDelay = viewModel::setAutoSaveDelaySeconds,
                                onSetSyncConflictResolution = viewModel::setSyncConflictResolution,
                                onExportBackupJson = viewModel::exportBackupJson,
                                onRestoreBackupJson = viewModel::restoreBackupJson,
                                onEmptyTrash = viewModel::emptyTrash,
                                onNotify = viewModel::showMessage,
                                modifier = Modifier
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .widthIn(max = 760.dp)
                            )
                        }

                        composable(
                            route = AppRoutes.EDITOR,
                            arguments = listOf(navArgument("docId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val docId = backStackEntry.arguments?.getString("docId") ?: return@composable
                            EditorScreen(
                                documentId = docId,
                                repository = viewModel.documentRepository,
                                settings = settings,
                                onNavigateBack = { navController.popBackStack() },
                                onNotify = viewModel::showMessage
                            )
                        }
                    }
                }
            }
        }

        // Animated cold-launch splash overlay
        SoninkeSplashOverlay(
            visible = showSplash,
            onFinished = { showSplash = false }
        )
    }
}

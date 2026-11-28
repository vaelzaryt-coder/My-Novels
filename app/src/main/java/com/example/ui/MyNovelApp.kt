package com.example.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.StudioRepository
import com.example.data.ai.AiWritingRepository
import com.example.data.remote.DriveAuthState
import com.example.data.remote.GoogleDriveDocsService
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.authStateFlow
import com.example.firebase.signOut
import com.example.model.BackupScope
import com.example.ui.components.CreateNovelDialog
import com.example.ui.components.RestoreConflictDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BackupSyncScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ManuscriptEditorScreen
import com.example.ui.screens.NovelDetailScreen
import com.example.ui.screens.ProfileAndSettingsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.WorkspaceScreen
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MyNovelTheme
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoyalGlow
import com.example.ui.theme.RoyalSapphire
import com.example.ui.theme.SoftSilver
import com.example.ui.theme.WarmParchment
import com.example.ui.viewmodel.StudioStatusBanner
import com.example.ui.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

private object StudioRoutes {
    const val DASHBOARD = "dashboard"
    const val LIBRARY = "library"
    const val WORKSPACE = "workspace?tab={tab}"
    const val BACKUP = "backup"
    const val PROFILE = "profile"
    const val SEARCH = "search"
    const val NOVEL_DETAIL = "novel/{novelId}"
    const val EDITOR = "editor/{novelId}/{chapterId}"

    fun workspace(tab: Int = 0) = "workspace?tab=$tab"
    fun novelDetail(novelId: String) = "novel/$novelId"
    fun editor(novelId: String, chapterId: String) = "editor/$novelId/$chapterId"
}

private data class NavTabItem(
    val route: String,
    val basePrefix: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val tag: String
)

private fun resolveFileDisplayName(context: Context, uri: Uri): String? {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) return cursor.getString(idx)
        }
    }
    return uri.lastPathSegment
}

@Composable
fun MyNovelApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    var checkingAutoSignIn by remember { mutableStateOf(Firebase.auth.currentUser == null) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { checkingAutoSignIn = false },
                onUnauthenticated = { checkingAutoSignIn = false },
                scope = scope
            )
        } else {
            checkingAutoSignIn = false
        }
    }

    if (checkingAutoSignIn) {
        MyNovelTheme(darkTheme = true) {
            Box(
                modifier = Modifier.fillMaxSize().background(ObsidianVoid),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = RoyalSapphire)
                    Spacer(Modifier.height(12.dp))
                    Text("Preparing your writing studio...", color = SoftSilver)
                }
            }
        }
        return
    }

    val user = currentUser
    if (user == null) {
        MyNovelTheme(darkTheme = true) {
            AuthScreen(onAuthSuccess = { checkingAutoSignIn = false })
        }
    } else {
        key(user.uid) {
            AuthenticatedStudioShell(
                uid = user.uid,
                displayName = user.displayName,
                onSignOut = {
                    signOut(
                        credentialManager = credentialManager,
                        scope = scope
                    )
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedStudioShell(
    uid: String,
    displayName: String?,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val factory = remember(uid) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return StudioViewModel(
                    repository = StudioRepository(context.applicationContext, uid),
                    aiRepository = AiWritingRepository(),
                    driveDocsService = GoogleDriveDocsService(),
                    currentUserId = uid,
                    displayName = displayName
                ) as T
            }
        }
    }
    val viewModel: StudioViewModel = viewModel(key = "studio_$uid", factory = factory)

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val banner by viewModel.banner.collectAsStateWithLifecycle()
    val saveStatus by viewModel.saveStatus.collectAsStateWithLifecycle()
    val pomodoro by viewModel.pomodoro.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val driveAuthState by viewModel.driveAuthState.collectAsStateWithLifecycle()
    val driveBackupFiles by viewModel.driveBackupFiles.collectAsStateWithLifecycle()
    val driveDocsList by viewModel.driveDocsList.collectAsStateWithLifecycle()
    val lastDocExport by viewModel.lastGoogleDocExport.collectAsStateWithLifecycle()
    val driveBusy by viewModel.driveBusy.collectAsStateWithLifecycle()
    val restoreConflict by viewModel.restoreConflict.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(banner) {
        when (val b = banner) {
            is StudioStatusBanner.Info -> {
                snackbarHostState.showSnackbar(b.message)
                viewModel.clearBanner()
            }
            is StudioStatusBanner.Error -> {
                snackbarHostState.showSnackbar(b.message)
                viewModel.clearBanner()
            }
            StudioStatusBanner.Idle -> Unit
        }
    }

    var showCreateNovelDialog by remember { mutableStateOf(false) }

    val globalImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importDocumentFromUri(context, uri, resolveFileDisplayName(context, uri))
        }
    }

    fun launchGlobalImport() {
        globalImportLauncher.launch(
            arrayOf(
                "text/plain",
                "text/markdown",
                "text/html",
                "application/json",
                "application/epub+zip",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            )
        )
    }

    MyNovelTheme(darkTheme = state.preferences.darkAppTheme) {
        val navController = rememberNavController()
        val backEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backEntry?.destination?.route.orEmpty()

        val showTopLevelNav = currentRoute in setOf(
            StudioRoutes.DASHBOARD,
            StudioRoutes.LIBRARY,
            StudioRoutes.WORKSPACE,
            StudioRoutes.BACKUP,
            StudioRoutes.PROFILE
        )

        val tabs = remember {
            listOf(
                NavTabItem(StudioRoutes.DASHBOARD, StudioRoutes.DASHBOARD, "Dashboard", Icons.Rounded.Home, "nav_dashboard"),
                NavTabItem(StudioRoutes.LIBRARY, StudioRoutes.LIBRARY, "Library", Icons.Rounded.MenuBook, "nav_library"),
                NavTabItem(StudioRoutes.workspace(0), "workspace", "Workspace", Icons.Rounded.AutoAwesome, "nav_workspace"),
                NavTabItem(StudioRoutes.BACKUP, StudioRoutes.BACKUP, "Backup", Icons.Rounded.CloudSync, "nav_backup"),
                NavTabItem(StudioRoutes.PROFILE, StudioRoutes.PROFILE, "Profile", Icons.Rounded.Person, "nav_profile")
            )
        }

        fun navigateTopTab(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
            val useRail = maxWidth >= 720.dp && showTopLevelNav

            Scaffold(
                containerColor = ObsidianVoid,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (showTopLevelNav && !useRail) {
                        NavigationBar(
                            containerColor = MidnightNavy,
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentRoute.startsWith(tab.basePrefix)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopTab(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(22.dp)) },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = RoyalGlow,
                                        selectedTextColor = WarmParchment,
                                        indicatorColor = RoyalSapphire.copy(alpha = 0.25f),
                                        unselectedIconColor = SoftSilver,
                                        unselectedTextColor = SoftSilver
                                    ),
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MidnightNavy,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(Modifier.height(16.dp))
                            tabs.forEach { tab ->
                                val selected = currentRoute.startsWith(tab.basePrefix)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopTab(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = RoyalGlow,
                                        selectedTextColor = WarmParchment,
                                        indicatorColor = RoyalSapphire.copy(alpha = 0.25f),
                                        unselectedIconColor = SoftSilver,
                                        unselectedTextColor = SoftSilver
                                    )
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = StudioRoutes.DASHBOARD,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) {
                        composable(StudioRoutes.DASHBOARD) {
                            DashboardScreen(
                                state = state,
                                driveConnected = driveAuthState is DriveAuthState.Authorized,
                                onContinueWriting = { novelId, chapId ->
                                    navController.navigate(StudioRoutes.editor(novelId, chapId))
                                },
                                onOpenNovel = { novelId ->
                                    navController.navigate(StudioRoutes.novelDetail(novelId))
                                },
                                onCreateNovelClick = { showCreateNovelDialog = true },
                                onOpenSearch = { navController.navigate(StudioRoutes.SEARCH) },
                                onOpenSettings = { navigateTopTab(StudioRoutes.PROFILE) },
                                onOpenQuickNote = { navigateTopTab(StudioRoutes.workspace(3)) },
                                onOpenBackup = { navigateTopTab(StudioRoutes.BACKUP) },
                                onOpenWorkspace = { navigateTopTab(StudioRoutes.workspace(0)) },
                                onImportManuscript = { launchGlobalImport() },
                                onUpdateGoals = { daily, weekly -> viewModel.updateWritingGoals(daily, weekly) }
                            )
                        }

                        composable(StudioRoutes.LIBRARY) {
                            LibraryScreen(
                                novels = state.novels,
                                onOpenNovel = { novelId -> navController.navigate(StudioRoutes.novelDetail(novelId)) },
                                onCreateNovel = { showCreateNovelDialog = true },
                                onImportManuscript = { launchGlobalImport() },
                                onToggleFavorite = { viewModel.toggleFavoriteNovel(it) },
                                onToggleArchive = { viewModel.toggleArchiveNovel(it) },
                                onDuplicateNovel = { viewModel.duplicateNovel(it) },
                                onDeleteNovel = { viewModel.deleteNovel(it) }
                            )
                        }

                        composable(
                            route = StudioRoutes.WORKSPACE,
                            arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 })
                        ) { entry ->
                            val initialTab = entry.arguments?.getInt("tab") ?: 0
                            WorkspaceScreen(
                                novels = state.novels,
                                characters = state.characters,
                                worldEntries = state.worldEntries,
                                storyPlans = state.storyPlans,
                                quickNotes = state.quickNotes,
                                initialTab = initialTab,
                                onSaveCharacter = viewModel::saveCharacter,
                                onDeleteCharacter = viewModel::deleteCharacter,
                                onSaveWorldEntry = viewModel::saveWorldEntry,
                                onDeleteWorldEntry = viewModel::deleteWorldEntry,
                                onSaveStoryPlan = viewModel::saveStoryPlan,
                                onDeleteStoryPlan = viewModel::deleteStoryPlan,
                                onSaveQuickNote = viewModel::saveQuickNote,
                                onDeleteQuickNote = viewModel::deleteQuickNote
                            )
                        }

                        composable(StudioRoutes.BACKUP) {
                            BackupSyncScreen(
                                profile = state.profile,
                                preferences = state.preferences,
                                novels = state.novels,
                                volumes = state.volumes,
                                chapters = state.chapters,
                                backups = state.backups,
                                driveAuthState = driveAuthState,
                                driveBackupFiles = driveBackupFiles,
                                driveDocsList = driveDocsList,
                                lastGoogleDocExport = lastDocExport,
                                driveBusy = driveBusy,
                                onConnectDrive = viewModel::connectGoogleDrive,
                                onDriveResolutionResult = viewModel::handleDriveResolutionResult,
                                onDisconnectDrive = viewModel::disconnectGoogleDrive,
                                onRefreshDrive = { viewModel.refreshDriveLists() },
                                onUpdateDriveFolder = viewModel::updateDriveFolderName,
                                onUpdateAutoBackup = { enabled, freq ->
                                    viewModel.saveProfile(
                                        state.profile.copy(
                                            autoBackupEnabled = enabled,
                                            backupFrequency = freq.name
                                        )
                                    )
                                },
                                onCreateDriveBackup = { sc, nId, vId, cId ->
                                    viewModel.createDriveBackup(sc, nId, vId, cId)
                                },
                                onRestoreDriveFile = viewModel::restoreFromDriveBackup,
                                onCreateStudioSnapshot = viewModel::createLocalCloudStudioSnapshot,
                                onExportToUri = { uri, n, vols, chaps, opts ->
                                    viewModel.exportToUri(context, uri, n, vols, chaps, opts)
                                },
                                onExportJsonBackupUri = { uri, sc, nId ->
                                    viewModel.exportJsonBackupToUri(context, uri, sc, nId)
                                },
                                onShareExport = { n, vols, chaps, opts ->
                                    viewModel.shareExportedManuscript(context, n, vols, chaps, opts)
                                },
                                onExportGoogleDocs = { n, vols, chaps, opts, updateExisting ->
                                    viewModel.exportToGoogleDocs(n, vols, chaps, opts, updateExisting)
                                },
                                onImportGoogleDoc = viewModel::importFromGoogleDoc,
                                onImportLocalDocument = { uri, name ->
                                    viewModel.importDocumentFromUri(context, uri, name)
                                }
                            )
                        }

                        composable(StudioRoutes.PROFILE) {
                            ProfileAndSettingsScreen(
                                state = state,
                                onSaveProfile = viewModel::saveProfile,
                                onUpdatePreferences = viewModel::updatePreferences,
                                onSignOut = onSignOut
                            )
                        }

                        composable(StudioRoutes.SEARCH) {
                            SearchScreen(
                                recentSearches = state.preferences.recentSearches,
                                onBack = { navController.popBackStack() },
                                onExecuteSearch = viewModel::searchAll,
                                onRecordQuery = viewModel::recordSearchQuery,
                                onNavigateHit = { hit ->
                                    when {
                                        hit.chapterId.isNotBlank() && hit.novelId.isNotBlank() ->
                                            navController.navigate(StudioRoutes.editor(hit.novelId, hit.chapterId))
                                        hit.novelId.isNotBlank() && hit.category == "Novel" ->
                                            navController.navigate(StudioRoutes.novelDetail(hit.novelId))
                                        hit.category == "Character" -> navigateTopTab(StudioRoutes.workspace(0))
                                        hit.category == "World" -> navigateTopTab(StudioRoutes.workspace(1))
                                        hit.category == "Note" -> navigateTopTab(StudioRoutes.workspace(3))
                                        hit.novelId.isNotBlank() -> navController.navigate(StudioRoutes.novelDetail(hit.novelId))
                                    }
                                }
                            )
                        }

                        composable(
                            route = StudioRoutes.NOVEL_DETAIL,
                            arguments = listOf(navArgument("novelId") { type = NavType.StringType })
                        ) { entry ->
                            val novelId = entry.arguments?.getString("novelId").orEmpty()
                            val novel = state.novels.firstOrNull { it.id == novelId }
                            val novelVols = state.volumes.filter { it.novelId == novelId }.sortedBy { it.orderIndex }
                            NovelDetailScreen(
                                novel = novel,
                                volumes = state.volumes,
                                chapters = state.chapters,
                                driveConnected = driveAuthState is DriveAuthState.Authorized,
                                onBack = { navController.popBackStack() },
                                onOpenEditor = { nId, cId -> navController.navigate(StudioRoutes.editor(nId, cId)) },
                                onSaveNovel = viewModel::saveNovel,
                                onCreateChapter = { nId, vId, title ->
                                    viewModel.createChapter(nId, vId, title) { created ->
                                        navController.navigate(StudioRoutes.editor(nId, created.id))
                                    }
                                },
                                onSaveChapterMeta = viewModel::saveChapterMeta,
                                onDuplicateChapter = viewModel::duplicateChapter,
                                onReorderChapters = viewModel::reorderChapters,
                                onMoveChapterToVolume = viewModel::moveChapterToVolume,
                                onDeleteChapter = viewModel::deleteChapter,
                                onSaveVolume = viewModel::saveVolume,
                                onDeleteVolume = viewModel::deleteVolume,
                                onExportToUri = { uri, opts, chaps ->
                                    if (novel != null) viewModel.exportToUri(context, uri, novel, novelVols, chaps, opts)
                                },
                                onShareExport = { opts, chaps ->
                                    if (novel != null) viewModel.shareExportedManuscript(context, novel, novelVols, chaps, opts)
                                },
                                onExportGoogleDocs = { opts, chaps, updateExisting ->
                                    if (novel != null) viewModel.exportToGoogleDocs(novel, novelVols, chaps, opts, updateExisting)
                                }
                            )
                        }

                        composable(
                            route = StudioRoutes.EDITOR,
                            arguments = listOf(
                                navArgument("novelId") { type = NavType.StringType },
                                navArgument("chapterId") { type = NavType.StringType }
                            )
                        ) { entry ->
                            val novelId = entry.arguments?.getString("novelId").orEmpty()
                            val chapterId = entry.arguments?.getString("chapterId").orEmpty()
                            val novel = state.novels.firstOrNull { it.id == novelId }
                            val chaptersInNovel = state.chapters
                                .filter { it.novelId == novelId && !it.archived }
                                .sortedBy { it.orderIndex }
                            val activeChapter = chaptersInNovel.firstOrNull { it.id == chapterId }

                            ManuscriptEditorScreen(
                                novel = novel,
                                chaptersInNovel = chaptersInNovel,
                                activeChapter = activeChapter,
                                preferences = state.preferences,
                                saveStatus = saveStatus,
                                pomodoro = pomodoro,
                                aiState = aiState,
                                canUndo = viewModel.canUndo(),
                                canRedo = viewModel.canRedo(),
                                onBack = { navController.popBackStack() },
                                onSwitchChapter = { targetChapId ->
                                    navController.navigate(StudioRoutes.editor(novelId, targetChapId)) {
                                        popUpTo(StudioRoutes.EDITOR) { inclusive = true }
                                    }
                                },
                                onInitChapterSession = viewModel::initEditorSession,
                                onRecordUndo = viewModel::recordUndoSnapshot,
                                onUndo = viewModel::undoText,
                                onRedo = viewModel::redoText,
                                onLiveDraftChange = viewModel::updateLiveDraft,
                                onAutosave = viewModel::autosaveChapterContent,
                                onUpdatePreferences = viewModel::updatePreferences,
                                onToggleAmbientSound = viewModel::toggleAmbientSound,
                                onStartPomodoro = viewModel::startPomodoro,
                                onStopPomodoro = viewModel::stopPomodoro,
                                onRunAi = viewModel::runAiAssistant,
                                onResetAi = viewModel::resetAiAssistant,
                                onNotify = viewModel::notifyMessage
                            )
                        }
                    }
                }
            }
        }

        if (showCreateNovelDialog) {
            CreateNovelDialog(
                onDismiss = { showCreateNovelDialog = false },
                onCreate = { title, sub, genre, desc, target, template ->
                    showCreateNovelDialog = false
                    viewModel.createNovel(title, sub, genre, desc, target, template) { created ->
                        navController.navigate(StudioRoutes.novelDetail(created.id))
                    }
                }
            )
        }

        restoreConflict?.let { conflict ->
            RestoreConflictDialog(
                conflict = conflict,
                onKeepNewerLocal = { viewModel.resolveRestoreConflict(keepNewerLocal = true) },
                onOverwriteFromBackup = { viewModel.resolveRestoreConflict(keepNewerLocal = false) },
                onDismiss = viewModel::dismissRestoreConflict
            )
        }
    }
}

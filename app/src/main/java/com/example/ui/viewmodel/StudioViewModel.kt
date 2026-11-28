package com.example.ui.viewmodel

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AmbientSoundPlayer
import com.example.data.BackupRestoreConflict
import com.example.data.StudioRepository
import com.example.data.ai.AiStreamState
import com.example.data.ai.AiToolKind
import com.example.data.ai.AiWritingRepository
import com.example.data.export.ManuscriptCodec
import com.example.data.remote.DriveAuthState
import com.example.data.remote.DriveBackupFile
import com.example.data.remote.GoogleDocExportResult
import com.example.data.remote.GoogleDriveDocsService
import com.example.model.AuthorProfile
import com.example.model.BackupFrequency
import com.example.model.BackupProvider
import com.example.model.BackupRecord
import com.example.model.BackupScope
import com.example.model.Chapter
import com.example.model.CharacterProfile
import com.example.model.EditorPreferences
import com.example.model.ExportOptions
import com.example.model.Novel
import com.example.model.QuickNote
import com.example.model.SearchHit
import com.example.model.StoryPlanItem
import com.example.model.Volume
import com.example.model.WorldEntry
import com.example.model.WritingActivity
import com.example.model.countWords
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

sealed interface StudioStatusBanner {
    data object Idle : StudioStatusBanner
    data class Info(val message: String) : StudioStatusBanner
    data class Error(val message: String) : StudioStatusBanner
}

data class PomodoroState(
    val running: Boolean = false,
    val totalMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val sessionStartWords: Int = 0,
    val sessionWordsWritten: Int = 0
)

data class StudioUiState(
    val profile: AuthorProfile = AuthorProfile(),
    val novels: List<Novel> = emptyList(),
    val volumes: List<Volume> = emptyList(),
    val chapters: List<Chapter> = emptyList(),
    val characters: List<CharacterProfile> = emptyList(),
    val worldEntries: List<WorldEntry> = emptyList(),
    val storyPlans: List<StoryPlanItem> = emptyList(),
    val quickNotes: List<QuickNote> = emptyList(),
    val activities: List<WritingActivity> = emptyList(),
    val backups: List<BackupRecord> = emptyList(),
    val preferences: EditorPreferences = EditorPreferences(),
    val isReady: Boolean = false
)

class StudioViewModel(
    private val repository: StudioRepository,
    private val aiRepository: AiWritingRepository,
    private val driveDocsService: GoogleDriveDocsService,
    private val currentUserId: String,
    displayName: String?
) : ViewModel() {

    private val ambientPlayer = AmbientSoundPlayer()

    private val _banner = MutableStateFlow<StudioStatusBanner>(StudioStatusBanner.Idle)
    val banner: StateFlow<StudioStatusBanner> = _banner.asStateFlow()

    private val _saveStatus = MutableStateFlow("Saved locally")
    val saveStatus: StateFlow<String> = _saveStatus.asStateFlow()

    private val _aiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val aiState: StateFlow<AiStreamState> = _aiState.asStateFlow()

    private val _driveAuthState = MutableStateFlow<DriveAuthState>(DriveAuthState.Disconnected)
    val driveAuthState: StateFlow<DriveAuthState> = _driveAuthState.asStateFlow()

    private val _driveBackupFiles = MutableStateFlow<List<DriveBackupFile>>(emptyList())
    val driveBackupFiles: StateFlow<List<DriveBackupFile>> = _driveBackupFiles.asStateFlow()

    private val _driveDocsList = MutableStateFlow<List<DriveBackupFile>>(emptyList())
    val driveDocsList: StateFlow<List<DriveBackupFile>> = _driveDocsList.asStateFlow()

    private val _lastGoogleDocExport = MutableStateFlow<GoogleDocExportResult?>(null)
    val lastGoogleDocExport: StateFlow<GoogleDocExportResult?> = _lastGoogleDocExport.asStateFlow()

    private val _driveBusy = MutableStateFlow(false)
    val driveBusy: StateFlow<Boolean> = _driveBusy.asStateFlow()

    private val _restoreConflict = MutableStateFlow<BackupRestoreConflict?>(null)
    val restoreConflict: StateFlow<BackupRestoreConflict?> = _restoreConflict.asStateFlow()

    private val _pomodoro = MutableStateFlow(PomodoroState())
    val pomodoro: StateFlow<PomodoroState> = _pomodoro.asStateFlow()

    private val _liveChapterDrafts = MutableStateFlow<Map<String, Pair<String, String>>>(emptyMap())

    private var timerJob: Job? = null
    private var aiJob: Job? = null
    private var editsSinceLastAutoBackup = 0

    // Editor Undo / Redo stacks keyed per session
    private val undoStack = ArrayDeque<String>()
    private val redoStack = ArrayDeque<String>()
    private var currentEditorChapterId: String = ""

    private val corePart1 = combine(
        repository.profile,
        repository.novels,
        repository.volumes,
        repository.chapters,
        repository.characters
    ) { p, n, v, c, ch ->
        Quint(p ?: AuthorProfile(id = currentUserId, userId = currentUserId), n, v, c, ch)
    }

    private val corePart2 = combine(
        repository.worldEntries,
        repository.storyPlans,
        repository.quickNotes,
        repository.activities,
        repository.backups
    ) { w, sp, q, act, bkp ->
        Quint(w, sp, q, act, bkp)
    }

    val uiState: StateFlow<StudioUiState> = combine(
        corePart1,
        corePart2,
        repository.preferences,
        _liveChapterDrafts
    ) { p1, p2, prefs, drafts ->
        val liveChapters = p1.fourth.map { ch ->
            val draft = drafts[ch.id]
            val effectiveTitle = draft?.first?.takeIf { it.isNotBlank() } ?: ch.title
            val effectiveContent = draft?.second ?: ch.content
            ch.copy(
                title = effectiveTitle,
                content = effectiveContent,
                wordCount = countWords(effectiveContent).toLong()
            )
        }
        val wordsByNovel = liveChapters.filter { !it.archived }
            .groupBy { it.novelId }
            .mapValues { (_, list) -> list.sumOf { it.wordCount } }
        val liveNovels = p1.second.map { novel ->
            val computed = wordsByNovel[novel.id]
            if (computed != null) novel.copy(totalWordCount = computed) else novel
        }
        StudioUiState(
            profile = p1.first,
            novels = liveNovels,
            volumes = p1.third,
            chapters = liveChapters,
            characters = p1.fifth,
            worldEntries = p2.first,
            storyPlans = p2.second,
            quickNotes = p2.third,
            activities = p2.fourth,
            backups = p2.fifth,
            preferences = prefs,
            isReady = true
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        Log.e(TAG, "Stream error", error)
        _banner.value = StudioStatusBanner.Error(error.localizedMessage ?: "Data sync error")
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = StudioUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureInitializedAndSync(displayName)
            repository.startCloudListeners()
        }
    }

    fun clearBanner() {
        _banner.value = StudioStatusBanner.Idle
    }

    fun notifyMessage(msg: String) {
        _banner.value = StudioStatusBanner.Info(msg)
    }

    fun updatePreferences(transform: (EditorPreferences) -> EditorPreferences) {
        viewModelScope.launch {
            repository.updatePreferences(transform)
            val updated = uiState.value.preferences.let(transform)
            ambientPlayer.setEnabled(updated.ambientSoundEnabled)
        }
    }

    fun toggleAmbientSound(enabled: Boolean) {
        ambientPlayer.setEnabled(enabled)
        updatePreferences { it.copy(ambientSoundEnabled = enabled) }
    }

    fun saveProfile(profile: AuthorProfile) {
        viewModelScope.launch {
            val res = repository.saveProfile(profile)
            if (res.isFailure) {
                _banner.value = StudioStatusBanner.Error("Saved locally; cloud sync paused.")
            } else {
                _banner.value = StudioStatusBanner.Info("Author profile saved.")
            }
        }
    }

    fun updateWritingGoals(dailyGoal: Long, weeklyGoal: Long) {
        val current = uiState.value.profile
        saveProfile(
            current.copy(
                dailyWordGoal = dailyGoal.coerceIn(100L, 50_000L),
                weeklyWordGoal = weeklyGoal.coerceIn(500L, 350_000L)
            )
        )
    }

    fun createNovel(
        title: String,
        subtitle: String,
        genre: String,
        description: String,
        targetWords: Long,
        templateName: String,
        onCreated: (Novel) -> Unit = {}
    ) {
        viewModelScope.launch {
            val created = repository.createNovelWithStarterVolume(
                title, subtitle, genre, description, targetWords, templateName
            )
            _banner.value = StudioStatusBanner.Info("Created '${created.title}'")
            onCreated(created)
        }
    }

    fun saveNovel(novel: Novel) {
        viewModelScope.launch {
            repository.saveNovel(novel)
            _banner.value = StudioStatusBanner.Info("Updated '${novel.title}'")
        }
    }

    fun toggleFavoriteNovel(novel: Novel) {
        viewModelScope.launch {
            repository.saveNovel(novel.copy(favorite = !novel.favorite))
        }
    }

    fun toggleArchiveNovel(novel: Novel) {
        viewModelScope.launch {
            repository.saveNovel(novel.copy(archived = !novel.archived))
            _banner.value = StudioStatusBanner.Info(
                if (!novel.archived) "Moved '${novel.title}' to archive." else "Restored '${novel.title}' from archive."
            )
        }
    }

    fun duplicateNovel(novel: Novel) {
        viewModelScope.launch {
            val copy = repository.duplicateNovel(novel)
            _banner.value = StudioStatusBanner.Info("Duplicated '${copy.title}'")
        }
    }

    fun deleteNovel(novelId: String) {
        viewModelScope.launch {
            repository.deleteNovel(novelId)
            _banner.value = StudioStatusBanner.Info("Novel deleted.")
        }
    }

    fun saveVolume(volume: Volume) {
        viewModelScope.launch {
            repository.saveVolume(volume)
        }
    }

    fun deleteVolume(volume: Volume) {
        viewModelScope.launch {
            repository.deleteVolume(volume)
            _banner.value = StudioStatusBanner.Info("Volume removed; chapters preserved.")
        }
    }

    fun createChapter(novelId: String, volumeId: String, title: String, onCreated: (Chapter) -> Unit = {}) {
        viewModelScope.launch {
            val existing = uiState.value.chapters.filter { it.novelId == novelId }
            val nextOrder = (existing.maxOfOrNull { it.orderIndex } ?: -1L) + 1L
            val chapter = Chapter(
                novelId = novelId,
                volumeId = volumeId,
                title = title.ifBlank { "Chapter ${existing.size + 1}" },
                content = "",
                orderIndex = nextOrder
            )
            val saved = repository.saveChapter(chapter)
            repository.logActivity(novelId, saved.id, saved.title, "CREATED", 0L, 0L)
            onCreated(saved)
        }
    }

    fun saveChapterMeta(chapter: Chapter) {
        viewModelScope.launch {
            _saveStatus.value = "Saving..."
            repository.saveChapter(chapter)
            _saveStatus.value = "Saved locally & synced"
        }
    }

    fun initEditorSession(chapter: Chapter) {
        if (currentEditorChapterId != chapter.id) {
            currentEditorChapterId = chapter.id
            undoStack.clear()
            redoStack.clear()
            undoStack.addLast(chapter.content)
        }
    }

    fun recordUndoSnapshot(content: String) {
        if (undoStack.lastOrNull() != content) {
            undoStack.addLast(content)
            if (undoStack.size > 60) undoStack.removeFirst()
            redoStack.clear()
        }
    }

    fun canUndo(): Boolean = undoStack.size > 1
    fun canRedo(): Boolean = redoStack.isNotEmpty()

    fun undoText(currentText: String): String? {
        if (undoStack.size <= 1) return null
        val popped = undoStack.removeLast()
        redoStack.addLast(currentText.ifEmpty { popped })
        return undoStack.lastOrNull()
    }

    fun redoText(): String? {
        if (redoStack.isEmpty()) return null
        val next = redoStack.removeLast()
        undoStack.addLast(next)
        return next
    }

    fun updateLiveDraft(chapterId: String, title: String, content: String) {
        _liveChapterDrafts.value = _liveChapterDrafts.value + (chapterId to (title to content))
    }

    fun autosaveChapterContent(chapter: Chapter, newTitle: String, newContent: String) {
        updateLiveDraft(chapter.id, newTitle.ifBlank { chapter.title }, newContent)
        viewModelScope.launch {
            _saveStatus.value = "Saving..."
            val prevWords = chapter.wordCount
            val nextWords = countWords(newContent).toLong()
            val delta = (nextWords - prevWords).coerceAtLeast(0L)
            if (_pomodoro.value.running) {
                _pomodoro.value = _pomodoro.value.copy(
                    sessionWordsWritten = (nextWords.toInt() - _pomodoro.value.sessionStartWords).coerceAtLeast(0)
                )
            }
            val saved = repository.saveChapter(
                chapter.copy(
                    title = newTitle.ifBlank { chapter.title },
                    content = newContent,
                    wordCount = nextWords
                ),
                wordDeltaForStats = delta
            )
            if (_liveChapterDrafts.value[chapter.id]?.second == newContent) {
                _liveChapterDrafts.value = _liveChapterDrafts.value - chapter.id
            }
            if (delta > 0L) {
                repository.logActivity(saved.novelId, saved.id, saved.title, "EDITED", delta, 1L)
            }
            _saveStatus.value = "Saved locally & synced"
            maybeTriggerAutoBackupAfterEdits()
        }
    }

    fun duplicateChapter(chapter: Chapter) {
        viewModelScope.launch {
            repository.duplicateChapter(chapter)
            _banner.value = StudioStatusBanner.Info("Duplicated '${chapter.title}'")
        }
    }

    fun reorderChapters(novelId: String, orderedIds: List<String>) {
        viewModelScope.launch {
            repository.reorderChapters(novelId, orderedIds)
        }
    }

    fun moveChapterToVolume(chapter: Chapter, targetVolumeId: String) {
        viewModelScope.launch {
            repository.saveChapter(chapter.copy(volumeId = targetVolumeId))
            _banner.value = StudioStatusBanner.Info("Moved '${chapter.title}' without altering content.")
        }
    }

    fun deleteChapter(chapter: Chapter) {
        viewModelScope.launch {
            repository.deleteChapter(chapter)
            _banner.value = StudioStatusBanner.Info("Deleted '${chapter.title}'")
        }
    }

    // Pomodoro / Writing Session Timer
    fun startPomodoro(minutes: Int, currentChapterWordCount: Int) {
        timerJob?.cancel()
        val clamped = minutes.coerceIn(5, 120)
        _pomodoro.value = PomodoroState(
            running = true,
            totalMinutes = clamped,
            remainingSeconds = clamped * 60,
            sessionStartWords = currentChapterWordCount,
            sessionWordsWritten = 0
        )
        timerJob = viewModelScope.launch {
            while (_pomodoro.value.remainingSeconds > 0 && _pomodoro.value.running) {
                delay(1000L)
                _pomodoro.value = _pomodoro.value.copy(
                    remainingSeconds = (_pomodoro.value.remainingSeconds - 1).coerceAtLeast(0)
                )
            }
            if (_pomodoro.value.remainingSeconds == 0) {
                finishPomodoro(currentChapter = null)
            }
        }
    }

    fun stopPomodoro(currentChapter: Chapter?) {
        timerJob?.cancel()
        finishPomodoro(currentChapter)
    }

    private fun finishPomodoro(currentChapter: Chapter?) {
        val state = _pomodoro.value
        val elapsedMin = ((state.totalMinutes * 60 - state.remainingSeconds) / 60).coerceAtLeast(1)
        _pomodoro.value = state.copy(running = false)
        viewModelScope.launch {
            repository.logActivity(
                novelId = currentChapter?.novelId.orEmpty(),
                chapterId = currentChapter?.id.orEmpty(),
                title = currentChapter?.title ?: "Writing Sprint",
                actionType = "SESSION",
                wordsWritten = state.sessionWordsWritten.toLong(),
                durationMinutes = elapsedMin.toLong()
            )
            _banner.value = StudioStatusBanner.Info(
                "Writing session complete: ${state.sessionWordsWritten} words in $elapsedMin min."
            )
            if (uiState.value.profile.autoBackupEnabled &&
                uiState.value.profile.backupFrequency == BackupFrequency.AFTER_SESSION.name
            ) {
                triggerDriveBackupIfAuthorized(BackupScope.FULL_LIBRARY, null, null, null)
            }
        }
    }

    // Character, Worldbuilding, Story Plan, Quick Notes
    fun saveCharacter(character: CharacterProfile) {
        viewModelScope.launch { repository.saveCharacter(character) }
    }

    fun deleteCharacter(id: String) {
        viewModelScope.launch { repository.deleteCharacter(id) }
    }

    fun saveWorldEntry(entry: WorldEntry) {
        viewModelScope.launch { repository.saveWorldEntry(entry) }
    }

    fun deleteWorldEntry(id: String) {
        viewModelScope.launch { repository.deleteWorldEntry(id) }
    }

    fun saveStoryPlan(plan: StoryPlanItem) {
        viewModelScope.launch { repository.saveStoryPlan(plan) }
    }

    fun deleteStoryPlan(id: String) {
        viewModelScope.launch { repository.deleteStoryPlan(id) }
    }

    fun saveQuickNote(note: QuickNote) {
        viewModelScope.launch { repository.saveQuickNote(note) }
    }

    fun deleteQuickNote(id: String) {
        viewModelScope.launch { repository.deleteQuickNote(id) }
    }

    // Built-in AI Writing Assistant (Firebase AI Logic)
    fun runAiAssistant(
        tool: AiToolKind,
        customInstruction: String,
        novel: Novel?,
        chapter: Chapter?,
        selectedText: String?
    ) {
        aiJob?.cancel()
        val snap = uiState.value
        val chars = snap.characters.filter { novel == null || it.novelId == novel.id || it.novelId.isBlank() }
        val lore = snap.worldEntries.filter { novel == null || it.novelId == novel.id || it.novelId.isBlank() }

        aiJob = viewModelScope.launch {
            aiRepository.streamAssistantResponse(
                tool = tool,
                customInstruction = customInstruction,
                novel = novel,
                chapter = chapter,
                selectedText = selectedText,
                characters = chars,
                worldEntries = lore
            ).collect { state ->
                _aiState.value = state
            }
        }
    }

    fun resetAiAssistant() {
        aiJob?.cancel()
        _aiState.value = AiStreamState.Idle
    }

    // Google Drive & Google Docs Integration
    fun connectGoogleDrive(activity: Activity) {
        viewModelScope.launch {
            _driveBusy.value = true
            val state = driveDocsService.requestAuthorization(activity)
            _driveAuthState.value = state
            if (state is DriveAuthState.Authorized) {
                onDriveAuthorized(state.accessToken)
            } else if (state is DriveAuthState.Error) {
                _banner.value = StudioStatusBanner.Error(state.message)
            }
            _driveBusy.value = false
        }
    }

    fun handleDriveResolutionResult(context: Context, data: Intent?) {
        viewModelScope.launch {
            _driveBusy.value = true
            val state = driveDocsService.extractTokenFromIntent(context, data)
            _driveAuthState.value = state
            if (state is DriveAuthState.Authorized) {
                onDriveAuthorized(state.accessToken)
            } else if (state is DriveAuthState.Error) {
                _banner.value = StudioStatusBanner.Error(state.message)
            }
            _driveBusy.value = false
        }
    }

    private suspend fun onDriveAuthorized(accessToken: String) {
        val folderName = uiState.value.preferences.driveFolderName.ifBlank { "My Novel Backups" }
        val folderRes = driveDocsService.ensureBackupFolder(accessToken, folderName)
        folderRes.onSuccess { folder ->
            repository.updatePreferences {
                it.copy(
                    driveFolderId = folder.id,
                    driveFolderName = folder.name,
                    driveConnectedEmail = "Connected"
                )
            }
            refreshDriveLists(accessToken, folder.id)
            _banner.value = StudioStatusBanner.Info("Google Drive connected (${folder.name}).")
        }.onFailure { err ->
            _banner.value = StudioStatusBanner.Error(err.localizedMessage ?: "Failed to prepare Drive folder.")
        }
    }

    fun refreshDriveLists(accessToken: String? = null, folderId: String? = null) {
        val token = accessToken ?: (_driveAuthState.value as? DriveAuthState.Authorized)?.accessToken ?: return
        val targetFolder = folderId ?: uiState.value.preferences.driveFolderId.takeIf { it.isNotBlank() }
        viewModelScope.launch {
            _driveBusy.value = true
            driveDocsService.listBackupFiles(token, targetFolder).onSuccess {
                _driveBackupFiles.value = it
            }
            driveDocsService.listGoogleDocs(token).onSuccess {
                _driveDocsList.value = it
            }
            _driveBusy.value = false
        }
    }

    fun updateDriveFolderName(folderName: String) {
        val clean = folderName.trim().ifBlank { "My Novel Backups" }
        viewModelScope.launch {
            repository.updatePreferences { it.copy(driveFolderName = clean, driveFolderId = "") }
            val token = (_driveAuthState.value as? DriveAuthState.Authorized)?.accessToken
            if (token != null) {
                onDriveAuthorized(token)
            } else {
                _banner.value = StudioStatusBanner.Info("Backup folder preference updated to '$clean'.")
            }
        }
    }

    fun disconnectGoogleDrive() {
        _driveAuthState.value = DriveAuthState.Disconnected
        _driveBackupFiles.value = emptyList()
        _driveDocsList.value = emptyList()
        viewModelScope.launch {
            repository.updatePreferences { it.copy(driveConnectedEmail = "") }
            _banner.value = StudioStatusBanner.Info("Google Drive disconnected. Local manuscripts remain intact.")
        }
    }

    fun createDriveBackup(
        scope: BackupScope,
        novelId: String?,
        volumeId: String?,
        chapterId: String?,
        updateLatestVersion: Boolean = true
    ) {
        val token = (_driveAuthState.value as? DriveAuthState.Authorized)?.accessToken
        if (token == null) {
            _banner.value = StudioStatusBanner.Error("Connect Google Drive first to upload a cloud backup.")
            return
        }
        viewModelScope.launch {
            _driveBusy.value = true
            val json = repository.buildSnapshotJson(scope, novelId, volumeId, chapterId)
            val fileName = when (scope) {
                BackupScope.FULL_LIBRARY -> "MyNovel_FullLibrary_Backup.json"
                BackupScope.NOVEL -> {
                    val title = uiState.value.novels.firstOrNull { it.id == novelId }?.title ?: "Novel"
                    "MyNovel_${title.replace(Regex("[^a-zA-Z0-9]+"), "_")}.json"
                }
                BackupScope.VOLUME -> "MyNovel_Volume_${volumeId ?: "export"}.json"
                BackupScope.CHAPTER -> "MyNovel_Chapter_${chapterId ?: "export"}.json"
            }
            val folderId = uiState.value.preferences.driveFolderId.takeIf { it.isNotBlank() }
            val existingId = if (updateLatestVersion) {
                _driveBackupFiles.value.firstOrNull { it.name == fileName }?.id
            } else null

            val result = driveDocsService.uploadOrUpdateJsonBackup(token, folderId, fileName, existingId, json)
            result.onSuccess { uploaded ->
                repository.recordBackup(
                    label = uploaded.name,
                    provider = BackupProvider.GOOGLE_DRIVE,
                    scope = scope,
                    remoteId = uploaded.id,
                    remoteUrl = uploaded.webViewLink,
                    sizeBytes = uploaded.sizeBytes,
                    status = "COMPLETED"
                )
                refreshDriveLists(token, folderId)
                _banner.value = StudioStatusBanner.Info("Drive backup saved: ${uploaded.name}")
            }.onFailure { err ->
                repository.recordBackup(
                    label = fileName,
                    provider = BackupProvider.GOOGLE_DRIVE,
                    scope = scope,
                    remoteId = "",
                    remoteUrl = "",
                    sizeBytes = json.toByteArray().size.toLong(),
                    status = "FAILED",
                    errorMessage = err.localizedMessage ?: "Upload failed"
                )
                _banner.value = StudioStatusBanner.Error(err.localizedMessage ?: "Google Drive backup failed. Local copy is safe.")
            }
            _driveBusy.value = false
        }
    }

    fun restoreFromDriveBackup(file: DriveBackupFile) {
        val token = (_driveAuthState.value as? DriveAuthState.Authorized)?.accessToken ?: return
        viewModelScope.launch {
            _driveBusy.value = true
            driveDocsService.downloadFileContent(token, file.id).onSuccess { json ->
                try {
                    val conflict = repository.inspectBackupForConflicts(file.name, json)
                    if (conflict != null) {
                        _restoreConflict.value = conflict
                    } else {
                        _banner.value = StudioStatusBanner.Info("Restored library from '${file.name}'.")
                    }
                } catch (e: Exception) {
                    _banner.value = StudioStatusBanner.Error("Invalid backup file: ${e.localizedMessage}")
                }
            }.onFailure { err ->
                _banner.value = StudioStatusBanner.Error(err.localizedMessage ?: "Failed to download Drive backup.")
            }
            _driveBusy.value = false
        }
    }

    fun resolveRestoreConflict(keepNewerLocal: Boolean) {
        val conflict = _restoreConflict.value ?: return
        viewModelScope.launch {
            repository.applyBackupRestore(conflict.payload, keepNewerLocal = keepNewerLocal)
            _restoreConflict.value = null
            _banner.value = StudioStatusBanner.Info(
                if (keepNewerLocal) "Restored backup while preserving newer local chapters."
                else "Restored all items from backup '${conflict.sourceLabel}'."
            )
        }
    }

    fun dismissRestoreConflict() {
        _restoreConflict.value = null
    }

    fun exportToGoogleDocs(
        novel: Novel,
        volumes: List<Volume>,
        chapters: List<Chapter>,
        options: ExportOptions,
        updateExisting: Boolean
    ) {
        val token = (_driveAuthState.value as? DriveAuthState.Authorized)?.accessToken
        if (token == null) {
            _banner.value = StudioStatusBanner.Error("Connect Google Drive & Docs first before exporting to Google Docs.")
            return
        }
        viewModelScope.launch {
            _driveBusy.value = true
            val profile = uiState.value.profile
            if (options.combineChaptersInGoogleDoc || chapters.size <= 1) {
                val docTitle = if (chapters.size == 1 && options.scope == BackupScope.CHAPTER) {
                    "${novel.title} — ${chapters.first().title}"
                } else {
                    novel.title
                }
                val existingId = if (updateExisting) {
                    if (options.scope == BackupScope.CHAPTER && chapters.size == 1) chapters.first().googleDocId
                    else novel.googleDocId
                } else null

                val res = driveDocsService.exportOrUpdateGoogleDoc(
                    accessToken = token,
                    existingDocId = existingId?.takeIf { it.isNotBlank() },
                    title = docTitle,
                    novel = novel,
                    volumes = volumes,
                    chapters = chapters,
                    profile = profile,
                    options = options
                )
                res.onSuccess { docRes ->
                    _lastGoogleDocExport.value = docRes
                    if (options.scope == BackupScope.CHAPTER && chapters.size == 1) {
                        repository.saveChapter(chapters.first().copy(googleDocId = docRes.documentId))
                    } else {
                        repository.saveNovel(novel.copy(googleDocId = docRes.documentId))
                    }
                    repository.recordBackup(
                        label = docRes.title,
                        provider = BackupProvider.GOOGLE_DOCS,
                        scope = options.scope,
                        remoteId = docRes.documentId,
                        remoteUrl = docRes.documentUrl,
                        sizeBytes = chapters.sumOf { it.content.toByteArray().size.toLong() },
                        status = "COMPLETED"
                    )
                    repository.logActivity(novel.id, "", docRes.title, "EXPORTED", chapters.sumOf { it.wordCount }, 0L)
                    refreshDriveLists(token, null)
                    _banner.value = StudioStatusBanner.Info("Exported '${docRes.title}' to Google Docs.")
                }.onFailure { err ->
                    _banner.value = StudioStatusBanner.Error(err.localizedMessage ?: "Google Docs export failed.")
                }
            } else {
                var exportedCount = 0
                var lastRes: GoogleDocExportResult? = null
                for (ch in chapters) {
                    val res = driveDocsService.exportOrUpdateGoogleDoc(
                        accessToken = token,
                        existingDocId = if (updateExisting) ch.googleDocId.takeIf { it.isNotBlank() } else null,
                        title = "${novel.title} — ${ch.title}",
                        novel = novel,
                        volumes = volumes,
                        chapters = listOf(ch),
                        profile = profile,
                        options = options
                    )
                    res.onSuccess { docRes ->
                        exportedCount++
                        lastRes = docRes
                        repository.saveChapter(ch.copy(googleDocId = docRes.documentId))
                    }
                }
                lastRes?.let { _lastGoogleDocExport.value = it }
                _banner.value = StudioStatusBanner.Info("Exported $exportedCount separate chapter Google Docs.")
            }
            _driveBusy.value = false
        }
    }

    fun importFromGoogleDoc(doc: DriveBackupFile) {
        val token = (_driveAuthState.value as? DriveAuthState.Authorized)?.accessToken ?: return
        viewModelScope.launch {
            _driveBusy.value = true
            driveDocsService.importGoogleDocAsText(token, doc.id).onSuccess { (title, body) ->
                val imported = com.example.data.export.ImportedManuscript(
                    title = title,
                    chapters = listOf(title to body)
                )
                repository.importManuscriptAsNovel(imported)
                _banner.value = StudioStatusBanner.Info("Imported Google Doc '$title' into your library.")
            }.onFailure { err ->
                _banner.value = StudioStatusBanner.Error(err.localizedMessage ?: "Failed to import Google Doc.")
            }
            _driveBusy.value = false
        }
    }

    // Local Import, Export & Cloud Studio Snapshot
    fun createLocalCloudStudioSnapshot() {
        viewModelScope.launch {
            val json = repository.buildSnapshotJson(BackupScope.FULL_LIBRARY, null, null, null)
            repository.recordBackup(
                label = "Studio Cloud Snapshot (${uiState.value.novels.size} novels)",
                provider = BackupProvider.CLOUD_STUDIO,
                scope = BackupScope.FULL_LIBRARY,
                remoteId = "firestore_sync",
                remoteUrl = "",
                sizeBytes = json.toByteArray().size.toLong(),
                status = "COMPLETED"
            )
            _banner.value = StudioStatusBanner.Info("Cloud Studio snapshot recorded and synced.")
        }
    }

    fun exportToUri(
        context: Context,
        uri: Uri,
        novel: Novel,
        volumes: List<Volume>,
        chapters: List<Chapter>,
        options: ExportOptions
    ) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        ManuscriptCodec.exportToStream(
                            out, novel, volumes, chapters, uiState.value.profile, options
                        )
                    } ?: error("Unable to open destination file.")
                }
            }
            res.onSuccess {
                repository.logActivity(novel.id, "", "${novel.title} (${options.format.extension.uppercase()})", "EXPORTED", chapters.sumOf { it.wordCount }, 0L)
                _banner.value = StudioStatusBanner.Info("Exported '${novel.title}' as ${options.format.label}.")
            }.onFailure { err ->
                _banner.value = StudioStatusBanner.Error(err.localizedMessage ?: "Export failed.")
            }
        }
    }

    fun exportJsonBackupToUri(context: Context, uri: Uri, scope: BackupScope, novelId: String? = null) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val json = repository.buildSnapshotJson(scope, novelId, null, null)
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("Unable to open backup destination.")
                    json.toByteArray().size.toLong()
                }
            }
            res.onSuccess { size ->
                repository.recordBackup(
                    label = "Local JSON Backup",
                    provider = BackupProvider.LOCAL_FILE,
                    scope = scope,
                    remoteId = "",
                    remoteUrl = "",
                    sizeBytes = size,
                    status = "COMPLETED"
                )
                _banner.value = StudioStatusBanner.Info("Local JSON backup saved (${size / 1024} KB).")
            }.onFailure { err ->
                _banner.value = StudioStatusBanner.Error(err.localizedMessage ?: "Backup export failed.")
            }
        }
    }

    fun shareExportedManuscript(
        context: Context,
        novel: Novel,
        volumes: List<Volume>,
        chapters: List<Chapter>,
        options: ExportOptions
    ) {
        viewModelScope.launch {
            val fileResult = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                    val safeName = novel.title.replace(Regex("[^a-zA-Z0-9]+"), "_").ifBlank { "manuscript" }
                    val outFile = File(dir, "$safeName.${options.format.extension}")
                    FileOutputStream(outFile).use { out ->
                        ManuscriptCodec.exportToStream(out, novel, volumes, chapters, uiState.value.profile, options)
                    }
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                }
            }
            fileResult.onSuccess { uri ->
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = options.format.mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, novel.title)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share ${novel.title}"))
            }.onFailure { err ->
                _banner.value = StudioStatusBanner.Error(err.localizedMessage ?: "Could not prepare share file.")
            }
        }
    }

    fun importDocumentFromUri(context: Context, uri: Uri, displayName: String?) {
        viewModelScope.launch {
            val lower = (displayName ?: uri.lastPathSegment ?: "").lowercase()
            if (lower.endsWith(".json")) {
                val jsonRes = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("Cannot read backup file.")
                    }
                }
                jsonRes.onSuccess { json ->
                    runCatching {
                        val conflict = repository.inspectBackupForConflicts(displayName ?: "Local Backup", json)
                        if (conflict != null) {
                            _restoreConflict.value = conflict
                        } else {
                            _banner.value = StudioStatusBanner.Info("Library backup restored successfully.")
                        }
                    }.onFailure { err ->
                        _banner.value = StudioStatusBanner.Error("Invalid JSON backup: ${err.localizedMessage}")
                    }
                }
            } else {
                val res = withContext(Dispatchers.IO) {
                    runCatching { ManuscriptCodec.importFromUri(context, uri, displayName) }
                }
                res.onSuccess { imported ->
                    val novel = repository.importManuscriptAsNovel(imported)
                    _banner.value = StudioStatusBanner.Info(
                        "Imported '${novel.title}' (${imported.chapters.size} chapters)."
                    )
                }.onFailure { err ->
                    _banner.value = StudioStatusBanner.Error(err.localizedMessage ?: "Import failed.")
                }
            }
        }
    }

    fun recordSearchQuery(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        updatePreferences { prefs ->
            prefs.copy(recentSearches = (listOf(clean) + prefs.recentSearches).distinct().take(8))
        }
    }

    fun searchAll(query: String, categoryFilter: String): List<SearchHit> {
        val q = query.trim()
        if (q.isBlank()) return emptyList()
        val state = uiState.value
        val results = mutableListOf<SearchHit>()

        if (categoryFilter == "All" || categoryFilter == "Novels") {
            state.novels.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.subtitle.contains(q, ignoreCase = true) ||
                    it.description.contains(q, ignoreCase = true) ||
                    it.genre.contains(q, ignoreCase = true)
            }.forEach { n ->
                results.add(SearchHit(n.id, "Novel", n.title, "${n.genre} · ${n.totalWordCount} words", n.description.take(110), novelId = n.id))
            }
        }

        if (categoryFilter == "All" || categoryFilter == "Chapters") {
            state.chapters.filter {
                it.title.contains(q, ignoreCase = true) || it.content.contains(q, ignoreCase = true)
            }.forEach { c ->
                val idx = c.content.indexOf(q, ignoreCase = true)
                val snippet = if (idx >= 0) {
                    val start = (idx - 35).coerceAtLeast(0)
                    val end = (idx + 95).coerceAtMost(c.content.length)
                    "..." + c.content.substring(start, end).replace("\n", " ") + "..."
                } else c.summary.take(100)
                val novelTitle = state.novels.firstOrNull { it.id == c.novelId }?.title ?: "Novel"
                results.add(SearchHit(c.id, "Chapter", c.title, "$novelTitle · ${c.wordCount} words", snippet, novelId = c.novelId, chapterId = c.id))
            }
        }

        if (categoryFilter == "All" || categoryFilter == "Characters") {
            state.characters.filter {
                it.name.contains(q, ignoreCase = true) || it.role.contains(q, ignoreCase = true) || it.background.contains(q, ignoreCase = true)
            }.forEach { ch ->
                results.add(SearchHit(ch.id, "Character", ch.name, ch.role, ch.motivations.ifBlank { ch.background }.take(110), novelId = ch.novelId))
            }
        }

        if (categoryFilter == "All" || categoryFilter == "World") {
            state.worldEntries.filter {
                it.title.contains(q, ignoreCase = true) || it.summary.contains(q, ignoreCase = true) || it.details.contains(q, ignoreCase = true)
            }.forEach { w ->
                results.add(SearchHit(w.id, "World", w.title, w.category, w.summary.ifBlank { w.details }.take(110), novelId = w.novelId))
            }
        }

        if (categoryFilter == "All" || categoryFilter == "Notes") {
            state.quickNotes.filter {
                it.title.contains(q, ignoreCase = true) || it.body.contains(q, ignoreCase = true)
            }.forEach { note ->
                results.add(SearchHit(note.id, "Note", note.title, note.linkedTargetLabel.ifBlank { "Inbox" }, note.body.take(110), novelId = note.linkedNovelId, chapterId = note.linkedChapterId))
            }
        }

        return results
    }

    private fun maybeTriggerAutoBackupAfterEdits() {
        val state = uiState.value
        if (!state.profile.autoBackupEnabled) return
        if (state.profile.backupFrequency != BackupFrequency.AFTER_EDITS.name) return
        editsSinceLastAutoBackup++
        if (editsSinceLastAutoBackup >= state.preferences.backupAfterEditsThreshold) {
            editsSinceLastAutoBackup = 0
            triggerDriveBackupIfAuthorized(BackupScope.FULL_LIBRARY, null, null, null)
        }
    }

    private fun triggerDriveBackupIfAuthorized(
        scope: BackupScope,
        novelId: String?,
        volumeId: String?,
        chapterId: String?
    ) {
        if (_driveAuthState.value is DriveAuthState.Authorized) {
            createDriveBackup(scope, novelId, volumeId, chapterId, updateLatestVersion = true)
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        aiJob?.cancel()
        ambientPlayer.stop()
    }

    private data class Quint<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E
    )

    private companion object {
        const val TAG = "StudioViewModel"
    }
}

package com.example.data

import android.content.Context
import android.util.Log
import com.example.data.export.ImportedManuscript
import com.example.data.export.LibraryBackupPayload
import com.example.data.export.ManuscriptCodec
import com.example.data.local.StudioDao
import com.example.data.local.StudioDatabase
import com.example.data.local.TuoSeedData
import com.example.data.local.toEntity
import com.example.data.prefs.EditorPreferencesStore
import com.example.data.remote.FirestoreStudioDataSource
import com.example.model.AuthorProfile
import com.example.model.BackupProvider
import com.example.model.BackupRecord
import com.example.model.BackupScope
import com.example.model.Chapter
import com.example.model.ChapterStatus
import com.example.model.CharacterProfile
import com.example.model.EditorPreferences
import com.example.model.Novel
import com.example.model.NovelStatus
import com.example.model.QuickNote
import com.example.model.StoryPlanItem
import com.example.model.Volume
import com.example.model.WorldEntry
import com.example.model.WritingActivity
import com.example.model.countWords
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.UUID

data class BackupRestoreConflict(
    val sourceLabel: String,
    val backupTimestampMs: Long,
    val newerLocalChapters: List<String>,
    val payload: LibraryBackupPayload
)

class StudioRepository(
    private val dao: StudioDao,
    private val firestore: FirestoreStudioDataSource,
    private val prefsStore: EditorPreferencesStore,
    private val currentUserId: String
) {
    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    constructor(context: Context, currentUserId: String) : this(
        dao = StudioDatabase.getInstance(context).studioDao(),
        firestore = FirestoreStudioDataSource(context),
        prefsStore = EditorPreferencesStore(context),
        currentUserId = currentUserId
    )

    val preferences: Flow<EditorPreferences> = prefsStore.preferencesFlow

    val profile: Flow<AuthorProfile?> = dao.observeProfile(currentUserId).map { it?.toDomain() }
    val novels: Flow<List<Novel>> = dao.observeNovels(currentUserId).map { list -> list.map { it.toDomain() } }
    val volumes: Flow<List<Volume>> = dao.observeVolumes(currentUserId).map { list -> list.map { it.toDomain() } }
    val chapters: Flow<List<Chapter>> = dao.observeChapters(currentUserId).map { list -> list.map { it.toDomain() } }
    val characters: Flow<List<CharacterProfile>> = dao.observeCharacters(currentUserId).map { list -> list.map { it.toDomain() } }
    val worldEntries: Flow<List<WorldEntry>> = dao.observeWorldEntries(currentUserId).map { list -> list.map { it.toDomain() } }
    val storyPlans: Flow<List<StoryPlanItem>> = dao.observeStoryPlans(currentUserId).map { list -> list.map { it.toDomain() } }
    val quickNotes: Flow<List<QuickNote>> = dao.observeQuickNotes(currentUserId).map { list -> list.map { it.toDomain() } }
    val activities: Flow<List<WritingActivity>> = dao.observeActivities(currentUserId).map { list -> list.map { it.toDomain() } }
    val backups: Flow<List<BackupRecord>> = dao.observeBackups(currentUserId).map { list -> list.map { it.toDomain() } }

    suspend fun ensureInitializedAndSync(displayName: String?) {
        val localNovels = dao.getNovelsSync(currentUserId)
        val localProfile = dao.getProfileSync(currentUserId)

        if (localProfile == null && localNovels.isEmpty()) {
            // Check remote first so returning users restore their cloud library instead of duplicating TUO
            val remoteNovels = runCatching { firestore.observeNovels(currentUserId).first() }.getOrNull().orEmpty()
            val remoteProfile = runCatching { firestore.observeProfile(currentUserId).first() }.getOrNull()

            if (remoteNovels.isNotEmpty() || remoteProfile != null) {
                remoteProfile?.let { dao.upsertProfile(it.toEntity(currentUserId)) }
                dao.upsertNovels(remoteNovels.map { it.toEntity(currentUserId) })
                runCatching { firestore.observeVolumes(currentUserId).first() }.getOrNull()
                    ?.let { dao.upsertVolumes(it.map { v -> v.toEntity(currentUserId) }) }
                runCatching { firestore.observeChapters(currentUserId).first() }.getOrNull()
                    ?.let { dao.upsertChapters(it.map { c -> c.toEntity(currentUserId) }) }
                runCatching { firestore.observeCharacters(currentUserId).first() }.getOrNull()
                    ?.let { dao.upsertCharacters(it.map { ch -> ch.toEntity(currentUserId) }) }
                runCatching { firestore.observeWorldEntries(currentUserId).first() }.getOrNull()
                    ?.let { dao.upsertWorldEntries(it.map { w -> w.toEntity(currentUserId) }) }
                runCatching { firestore.observeStoryPlans(currentUserId).first() }.getOrNull()
                    ?.let { dao.upsertStoryPlans(it.map { sp -> sp.toEntity(currentUserId) }) }
                runCatching { firestore.observeQuickNotes(currentUserId).first() }.getOrNull()
                    ?.let { dao.upsertQuickNotes(it.map { q -> q.toEntity(currentUserId) }) }
            } else {
                seedInitialTuoLibrary(displayName)
            }
        }
    }

    private suspend fun seedInitialTuoLibrary(displayName: String?) {
        val p = TuoSeedData.buildProfile(currentUserId, displayName)
        val n = TuoSeedData.buildNovels(currentUserId)
        val v = TuoSeedData.buildVolumes(currentUserId)
        val c = TuoSeedData.buildChapters(currentUserId)
        val ch = TuoSeedData.buildCharacters(currentUserId)
        val w = TuoSeedData.buildWorldEntries(currentUserId)
        val sp = TuoSeedData.buildStoryPlans(currentUserId)
        val q = TuoSeedData.buildQuickNotes(currentUserId)
        val act = TuoSeedData.buildActivities(currentUserId)

        dao.upsertProfile(p.toEntity(currentUserId))
        dao.upsertNovels(n.map { it.toEntity(currentUserId) })
        dao.upsertVolumes(v.map { it.toEntity(currentUserId) })
        dao.upsertChapters(c.map { it.toEntity(currentUserId) })
        dao.upsertCharacters(ch.map { it.toEntity(currentUserId) })
        dao.upsertWorldEntries(w.map { it.toEntity(currentUserId) })
        dao.upsertStoryPlans(sp.map { it.toEntity(currentUserId) })
        dao.upsertQuickNotes(q.map { it.toEntity(currentUserId) })
        act.forEach { dao.insertActivity(it.toEntity(currentUserId)) }

        syncScope.launch {
            firestore.upsertProfile(p)
            n.forEach { firestore.upsertNovel(it) }
            v.forEach { firestore.upsertVolume(it) }
            c.forEach { firestore.upsertChapter(it) }
            ch.forEach { firestore.upsertCharacter(it) }
            w.forEach { firestore.upsertWorldEntry(it) }
            sp.forEach { firestore.upsertStoryPlan(it) }
            q.forEach { firestore.upsertQuickNote(it) }
            act.forEach { firestore.logActivity(it) }
        }
    }

    fun startCloudListeners() {
        // Safely mirror Firestore updates only when remote items are newer than local Room state
        syncScope.launch {
            firestore.observeChapters(currentUserId)
                .catch { e -> if (e is CancellationException) throw e else Log.w(TAG, "Chapter listener: ${e.message}") }
                .collect { remoteChapters ->
                    val localMap = dao.getChaptersSync(currentUserId).associateBy { it.id }
                    val merged = remoteChapters.filter { remote ->
                        val local = localMap[remote.id]
                        local == null || remote.lastEditedEpochMs > local.lastEditedEpochMs
                    }
                    if (merged.isNotEmpty()) {
                        dao.upsertChapters(merged.map { it.toEntity(currentUserId) })
                    }
                }
        }
    }

    suspend fun updatePreferences(transform: (EditorPreferences) -> EditorPreferences) {
        prefsStore.update(transform)
    }

    suspend fun saveProfile(profile: AuthorProfile): Result<Unit> {
        val clean = profile.copy(id = currentUserId, userId = currentUserId)
        dao.upsertProfile(clean.toEntity(currentUserId))
        return firestore.upsertProfile(clean)
    }

    suspend fun saveNovel(novel: Novel): Result<Unit> {
        val id = novel.id.ifBlank { "novel_${newId()}" }
        val clean = novel.copy(id = id, userId = currentUserId, lastEditedEpochMs = System.currentTimeMillis())
        dao.upsertNovel(clean.toEntity(currentUserId))
        return firestore.upsertNovel(clean)
    }

    suspend fun createNovelWithStarterVolume(
        title: String,
        subtitle: String,
        genre: String,
        description: String,
        targetWords: Long,
        templateName: String
    ): Novel {
        val novelId = "novel_${newId()}"
        val volId = "vol_${newId()}"
        val chapId = "chap_${newId()}"
        val starterContent = when (templateName) {
            "Three-Act Epic" -> "# Chapter I: The Inciting Spark\n\nBegin in motion—show the protagonist's ordinary world cracking at the edges.\n\n* * *\n\nWhat oath or loss forces them across the threshold?"
            "Mystery / Thriller" -> "# Chapter I: The Vanishing Hour\n\nIntroduce the central anomaly before the first page ends.\n\n- Key clue:\n- Red herring:\n- Suspect motive:"
            else -> "# Chapter I\n\nBegin your story here..."
        }
        val chapter = Chapter(
            id = chapId,
            userId = currentUserId,
            novelId = novelId,
            volumeId = volId,
            title = "Chapter I",
            content = starterContent,
            summary = "Opening chapter created from $templateName template.",
            status = ChapterStatus.OUTLINE.name,
            orderIndex = 0L,
            wordCount = countWords(starterContent).toLong(),
            targetWordCount = 2500L
        )
        val volume = Volume(
            id = volId,
            userId = currentUserId,
            novelId = novelId,
            title = "Volume I",
            summary = "Opening arc",
            orderIndex = 0L
        )
        val novel = Novel(
            id = novelId,
            userId = currentUserId,
            title = title.ifBlank { "Untitled Novel" },
            subtitle = subtitle,
            description = description,
            genre = genre.ifBlank { "Fantasy" },
            status = NovelStatus.PLANNING.name,
            coverKey = "tuo_cover",
            targetWordCount = targetWords.coerceAtLeast(5000L),
            totalWordCount = chapter.wordCount,
            chapterCount = 1L,
            volumeCount = 1L
        )
        dao.upsertNovel(novel.toEntity(currentUserId))
        dao.upsertVolume(volume.toEntity(currentUserId))
        dao.upsertChapter(chapter.toEntity(currentUserId))
        logActivity(novelId, chapId, novel.title, "CREATED", chapter.wordCount, 0L)

        syncScope.launch {
            firestore.upsertNovel(novel)
            firestore.upsertVolume(volume)
            firestore.upsertChapter(chapter)
        }
        return novel
    }

    suspend fun duplicateNovel(sourceNovel: Novel): Novel {
        val newNovelId = "novel_${newId()}"
        val oldVolumes = dao.getVolumesSync(currentUserId).filter { it.novelId == sourceNovel.id }.map { it.toDomain() }
        val oldChapters = dao.getChaptersSync(currentUserId).filter { it.novelId == sourceNovel.id }.map { it.toDomain() }
        val volMap = oldVolumes.associate { it.id to "vol_${newId()}" }

        val clonedNovel = sourceNovel.copy(
            id = newNovelId,
            title = "${sourceNovel.title} (Copy)",
            googleDocId = "",
            lastEditedEpochMs = System.currentTimeMillis()
        )
        dao.upsertNovel(clonedNovel.toEntity(currentUserId))

        oldVolumes.forEach { v ->
            val nv = v.copy(id = volMap[v.id] ?: "vol_${newId()}", novelId = newNovelId)
            dao.upsertVolume(nv.toEntity(currentUserId))
            syncScope.launch { firestore.upsertVolume(nv) }
        }
        oldChapters.forEach { c ->
            val nc = c.copy(
                id = "chap_${newId()}",
                novelId = newNovelId,
                volumeId = volMap[c.volumeId] ?: "",
                googleDocId = ""
            )
            dao.upsertChapter(nc.toEntity(currentUserId))
            syncScope.launch { firestore.upsertChapter(nc) }
        }
        syncScope.launch { firestore.upsertNovel(clonedNovel) }
        return clonedNovel
    }

    suspend fun deleteNovel(novelId: String) {
        val vols = dao.getVolumesSync(currentUserId).filter { it.novelId == novelId }
        val chaps = dao.getChaptersSync(currentUserId).filter { it.novelId == novelId }
        chaps.forEach { dao.deleteChapter(currentUserId, it.id) }
        vols.forEach { dao.deleteVolume(currentUserId, it.id) }
        dao.deleteNovel(currentUserId, novelId)

        syncScope.launch {
            chaps.forEach { firestore.deleteDoc("chapters", it.id) }
            vols.forEach { firestore.deleteDoc("volumes", it.id) }
            firestore.deleteDoc("novels", novelId)
        }
    }

    suspend fun saveVolume(volume: Volume): Volume {
        val clean = volume.copy(id = volume.id.ifBlank { "vol_${newId()}" }, userId = currentUserId)
        dao.upsertVolume(clean.toEntity(currentUserId))
        recomputeNovelStats(clean.novelId)
        syncScope.launch { firestore.upsertVolume(clean) }
        return clean
    }

    suspend fun deleteVolume(volume: Volume) {
        // Reassign chapters to unassigned so manuscript content is never lost!
        val affected = dao.getChaptersSync(currentUserId).filter { it.volumeId == volume.id }
        affected.forEach { ch ->
            val updated = ch.toDomain().copy(volumeId = "")
            dao.upsertChapter(updated.toEntity(currentUserId))
            syncScope.launch { firestore.upsertChapter(updated) }
        }
        dao.deleteVolume(currentUserId, volume.id)
        recomputeNovelStats(volume.novelId)
        syncScope.launch { firestore.deleteDoc("volumes", volume.id) }
    }

    suspend fun saveChapter(chapter: Chapter, wordDeltaForStats: Long = 0L): Chapter {
        val words = countWords(chapter.content).toLong()
        val clean = chapter.copy(
            id = chapter.id.ifBlank { "chap_${newId()}" },
            userId = currentUserId,
            wordCount = words,
            lastEditedEpochMs = System.currentTimeMillis()
        )
        dao.upsertChapter(clean.toEntity(currentUserId))
        recomputeNovelStats(clean.novelId)

        if (wordDeltaForStats > 0L) {
            val currentProfile = dao.getProfileSync(currentUserId)?.toDomain()
            if (currentProfile != null) {
                val updatedProfile = currentProfile.copy(
                    todayWordCount = currentProfile.todayWordCount + wordDeltaForStats,
                    weeklyWordCount = currentProfile.weeklyWordCount + wordDeltaForStats
                )
                dao.upsertProfile(updatedProfile.toEntity(currentUserId))
                syncScope.launch { firestore.upsertProfile(updatedProfile) }
            }
        }

        syncScope.launch { firestore.upsertChapter(clean) }
        return clean
    }

    suspend fun duplicateChapter(chapter: Chapter): Chapter {
        val siblings = dao.getChaptersSync(currentUserId).filter { it.novelId == chapter.novelId }
        val nextOrder = (siblings.maxOfOrNull { it.orderIndex } ?: 0L) + 1L
        val cloned = chapter.copy(
            id = "chap_${newId()}",
            title = "${chapter.title} (Copy)",
            orderIndex = nextOrder,
            googleDocId = "",
            lastEditedEpochMs = System.currentTimeMillis()
        )
        return saveChapter(cloned)
    }

    suspend fun reorderChapters(novelId: String, orderedChapterIds: List<String>) {
        val all = dao.getChaptersSync(currentUserId).filter { it.novelId == novelId }.associateBy { it.id }
        orderedChapterIds.forEachIndexed { idx, id ->
            val item = all[id]?.toDomain() ?: return@forEachIndexed
            if (item.orderIndex != idx.toLong()) {
                val updated = item.copy(orderIndex = idx.toLong())
                dao.upsertChapter(updated.toEntity(currentUserId))
                syncScope.launch { firestore.upsertChapter(updated) }
            }
        }
    }

    suspend fun deleteChapter(chapter: Chapter) {
        dao.deleteChapter(currentUserId, chapter.id)
        recomputeNovelStats(chapter.novelId)
        syncScope.launch { firestore.deleteDoc("chapters", chapter.id) }
    }

    private suspend fun recomputeNovelStats(novelId: String) {
        val novelEntity = dao.getNovelsSync(currentUserId).firstOrNull { it.id == novelId } ?: return
        val activeChapters = dao.getChaptersSync(currentUserId).filter { it.novelId == novelId && !it.archived }
        val activeVolumes = dao.getVolumesSync(currentUserId).filter { it.novelId == novelId && !it.archived }
        val updated = novelEntity.toDomain().copy(
            totalWordCount = activeChapters.sumOf { it.wordCount },
            chapterCount = activeChapters.size.toLong(),
            volumeCount = activeVolumes.size.toLong(),
            lastEditedEpochMs = System.currentTimeMillis()
        )
        dao.upsertNovel(updated.toEntity(currentUserId))
        syncScope.launch { firestore.upsertNovel(updated) }
    }

    suspend fun saveCharacter(character: CharacterProfile): CharacterProfile {
        val clean = character.copy(id = character.id.ifBlank { "char_${newId()}" }, userId = currentUserId)
        dao.upsertCharacter(clean.toEntity(currentUserId))
        syncScope.launch { firestore.upsertCharacter(clean) }
        return clean
    }

    suspend fun deleteCharacter(id: String) {
        dao.deleteCharacter(currentUserId, id)
        syncScope.launch { firestore.deleteDoc("characters", id) }
    }

    suspend fun saveWorldEntry(entry: WorldEntry): WorldEntry {
        val clean = entry.copy(id = entry.id.ifBlank { "world_${newId()}" }, userId = currentUserId)
        dao.upsertWorldEntry(clean.toEntity(currentUserId))
        syncScope.launch { firestore.upsertWorldEntry(clean) }
        return clean
    }

    suspend fun deleteWorldEntry(id: String) {
        dao.deleteWorldEntry(currentUserId, id)
        syncScope.launch { firestore.deleteDoc("worldEntries", id) }
    }

    suspend fun saveStoryPlan(plan: StoryPlanItem): StoryPlanItem {
        val clean = plan.copy(id = plan.id.ifBlank { "plan_${newId()}" }, userId = currentUserId)
        dao.upsertStoryPlan(clean.toEntity(currentUserId))
        syncScope.launch { firestore.upsertStoryPlan(clean) }
        return clean
    }

    suspend fun deleteStoryPlan(id: String) {
        dao.deleteStoryPlan(currentUserId, id)
        syncScope.launch { firestore.deleteDoc("storyPlans", id) }
    }

    suspend fun saveQuickNote(note: QuickNote): QuickNote {
        val clean = note.copy(id = note.id.ifBlank { "note_${newId()}" }, userId = currentUserId)
        dao.upsertQuickNote(clean.toEntity(currentUserId))
        syncScope.launch { firestore.upsertQuickNote(clean) }
        return clean
    }

    suspend fun deleteQuickNote(id: String) {
        dao.deleteQuickNote(currentUserId, id)
        syncScope.launch { firestore.deleteDoc("quickNotes", id) }
    }

    suspend fun logActivity(
        novelId: String,
        chapterId: String,
        title: String,
        actionType: String,
        wordsWritten: Long,
        durationMinutes: Long
    ) {
        val act = WritingActivity(
            id = "act_${newId()}",
            userId = currentUserId,
            novelId = novelId,
            chapterId = chapterId,
            title = title,
            actionType = actionType,
            wordsWritten = wordsWritten,
            durationMinutes = durationMinutes
        )
        dao.insertActivity(act.toEntity(currentUserId))
        syncScope.launch { firestore.logActivity(act) }
    }

    suspend fun recordBackup(
        label: String,
        provider: BackupProvider,
        scope: BackupScope,
        remoteId: String,
        remoteUrl: String,
        sizeBytes: Long,
        status: String,
        errorMessage: String = ""
    ) {
        val rec = BackupRecord(
            id = "bkp_${newId()}",
            userId = currentUserId,
            label = label,
            provider = provider.name,
            scope = scope.name,
            remoteId = remoteId,
            remoteUrl = remoteUrl,
            sizeBytes = sizeBytes,
            status = status,
            errorMessage = errorMessage
        )
        dao.insertBackup(rec.toEntity(currentUserId))
        if (status == "COMPLETED") {
            val profile = dao.getProfileSync(currentUserId)?.toDomain()
            if (profile != null) {
                val updated = profile.copy(lastBackupLabel = "${provider.label}: $label")
                dao.upsertProfile(updated.toEntity(currentUserId))
                syncScope.launch { firestore.upsertProfile(updated) }
            }
        }
        syncScope.launch { firestore.logBackup(rec) }
    }

    suspend fun importManuscriptAsNovel(imported: ImportedManuscript): Novel {
        val novelId = "novel_${newId()}"
        val volId = "vol_${newId()}"
        val chapList = imported.chapters.mapIndexed { idx, (chapTitle, chapContent) ->
            Chapter(
                id = "chap_${newId()}",
                userId = currentUserId,
                novelId = novelId,
                volumeId = volId,
                title = chapTitle,
                content = chapContent,
                status = ChapterStatus.DRAFT.name,
                orderIndex = idx.toLong(),
                wordCount = countWords(chapContent).toLong(),
                targetWordCount = 2500L
            )
        }
        val vol = Volume(
            id = volId,
            userId = currentUserId,
            novelId = novelId,
            title = "Volume I",
            summary = "Imported manuscript",
            orderIndex = 0L
        )
        val novel = Novel(
            id = novelId,
            userId = currentUserId,
            title = imported.title,
            description = "Imported manuscript (${chapList.size} chapters).",
            genre = "Imported",
            status = NovelStatus.DRAFTING.name,
            coverKey = "tuo_cover",
            totalWordCount = chapList.sumOf { it.wordCount },
            chapterCount = chapList.size.toLong(),
            volumeCount = 1L
        )
        dao.upsertNovel(novel.toEntity(currentUserId))
        dao.upsertVolume(vol.toEntity(currentUserId))
        dao.upsertChapters(chapList.map { it.toEntity(currentUserId) })
        logActivity(novelId, chapList.firstOrNull()?.id ?: "", novel.title, "CREATED", novel.totalWordCount, 0L)

        syncScope.launch {
            firestore.upsertNovel(novel)
            firestore.upsertVolume(vol)
            chapList.forEach { firestore.upsertChapter(it) }
        }
        return novel
    }

    suspend fun buildSnapshotJson(scope: BackupScope, novelId: String?, volumeId: String?, chapterId: String?): String {
        val profile = dao.getProfileSync(currentUserId)?.toDomain()
        val allNovels = dao.getNovelsSync(currentUserId).map { it.toDomain() }
        val allVolumes = dao.getVolumesSync(currentUserId).map { it.toDomain() }
        val allChapters = dao.getChaptersSync(currentUserId).map { it.toDomain() }
        val allChars = dao.getCharactersSync(currentUserId).map { it.toDomain() }
        val allWorld = dao.getWorldEntriesSync(currentUserId).map { it.toDomain() }
        val allPlans = dao.getStoryPlansSync(currentUserId).map { it.toDomain() }
        val allNotes = dao.getQuickNotesSync(currentUserId).map { it.toDomain() }

        return when (scope) {
            BackupScope.FULL_LIBRARY -> ManuscriptCodec.serializeLibraryJson(
                profile, allNovels, allVolumes, allChapters, allChars, allWorld, allPlans, allNotes
            )
            BackupScope.NOVEL -> ManuscriptCodec.serializeLibraryJson(
                profile,
                allNovels.filter { it.id == novelId },
                allVolumes.filter { it.novelId == novelId },
                allChapters.filter { it.novelId == novelId },
                allChars.filter { it.novelId == novelId },
                allWorld.filter { it.novelId == novelId },
                allPlans.filter { it.novelId == novelId },
                allNotes.filter { it.linkedNovelId == novelId }
            )
            BackupScope.VOLUME -> ManuscriptCodec.serializeLibraryJson(
                profile,
                allNovels.filter { it.id == novelId },
                allVolumes.filter { it.id == volumeId },
                allChapters.filter { it.volumeId == volumeId },
                emptyList(), emptyList(), emptyList(), emptyList()
            )
            BackupScope.CHAPTER -> ManuscriptCodec.serializeLibraryJson(
                profile,
                allNovels.filter { it.id == novelId },
                emptyList(),
                allChapters.filter { it.id == chapterId },
                emptyList(), emptyList(), emptyList(), emptyList()
            )
        }
    }

    suspend fun inspectBackupForConflicts(
        sourceLabel: String,
        jsonString: String
    ): BackupRestoreConflict? {
        val payload = ManuscriptCodec.deserializeLibraryJson(jsonString, currentUserId)
        val localChapters = dao.getChaptersSync(currentUserId).associateBy { it.id }
        val newerLocal = payload.chapters.filter { incomingChap ->
            val local = localChapters[incomingChap.id]
            local != null && local.lastEditedEpochMs > incomingChap.lastEditedEpochMs && local.content != incomingChap.content
        }.map { it.title }
        return if (newerLocal.isNotEmpty()) {
            BackupRestoreConflict(sourceLabel, payload.exportedAtEpochMs, newerLocal, payload)
        } else {
            applyBackupRestore(payload, keepNewerLocal = true)
            null
        }
    }

    suspend fun applyBackupRestore(payload: LibraryBackupPayload, keepNewerLocal: Boolean) {
        val localChapters = dao.getChaptersSync(currentUserId).associateBy { it.id }
        val localNovels = dao.getNovelsSync(currentUserId).associateBy { it.id }

        payload.profile?.let { dao.upsertProfile(it.toEntity(currentUserId)) }
        payload.novels.forEach { n ->
            val local = localNovels[n.id]
            if (!keepNewerLocal || local == null || n.lastEditedEpochMs >= local.lastEditedEpochMs) {
                dao.upsertNovel(n.toEntity(currentUserId))
                syncScope.launch { firestore.upsertNovel(n) }
            }
        }
        payload.volumes.forEach { v ->
            dao.upsertVolume(v.toEntity(currentUserId))
            syncScope.launch { firestore.upsertVolume(v) }
        }
        payload.chapters.forEach { c ->
            val local = localChapters[c.id]
            if (!keepNewerLocal || local == null || c.lastEditedEpochMs >= local.lastEditedEpochMs) {
                dao.upsertChapter(c.toEntity(currentUserId))
                syncScope.launch { firestore.upsertChapter(c) }
            }
        }
        payload.characters.forEach { ch ->
            dao.upsertCharacter(ch.toEntity(currentUserId))
            syncScope.launch { firestore.upsertCharacter(ch) }
        }
        payload.worldEntries.forEach { w ->
            dao.upsertWorldEntry(w.toEntity(currentUserId))
            syncScope.launch { firestore.upsertWorldEntry(w) }
        }
        payload.storyPlans.forEach { sp ->
            dao.upsertStoryPlan(sp.toEntity(currentUserId))
            syncScope.launch { firestore.upsertStoryPlan(sp) }
        }
        payload.quickNotes.forEach { q ->
            dao.upsertQuickNote(q.toEntity(currentUserId))
            syncScope.launch { firestore.upsertQuickNote(q) }
        }
    }

    private fun newId(): String = UUID.randomUUID().toString().replace("-", "").take(12)

    private companion object {
        const val TAG = "StudioRepository"
    }
}

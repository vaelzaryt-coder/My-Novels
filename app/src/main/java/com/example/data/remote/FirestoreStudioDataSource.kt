package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.AuthorProfile
import com.example.model.BackupRecord
import com.example.model.Chapter
import com.example.model.CharacterProfile
import com.example.model.Novel
import com.example.model.QuickNote
import com.example.model.StoryPlanItem
import com.example.model.Volume
import com.example.model.WorldEntry
import com.example.model.WritingActivity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreStudioDataSource(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing cloud studio.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(userId: String): Flow<AuthorProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val docRef = userDoc(uid)
        emitAll(
            docRef.snapshots()
                .map { snap -> snap.toObject(AuthorProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, docRef.path, uid)
                    throw error
                }
        )
    }

    fun observeNovels(userId: String): Flow<List<Novel>> =
        observeSubcollection(userId, "novels", Novel::class.java)

    fun observeVolumes(userId: String): Flow<List<Volume>> =
        observeSubcollection(userId, "volumes", Volume::class.java)

    fun observeChapters(userId: String): Flow<List<Chapter>> =
        observeSubcollection(userId, "chapters", Chapter::class.java)

    fun observeCharacters(userId: String): Flow<List<CharacterProfile>> =
        observeSubcollection(userId, "characters", CharacterProfile::class.java)

    fun observeWorldEntries(userId: String): Flow<List<WorldEntry>> =
        observeSubcollection(userId, "worldEntries", WorldEntry::class.java)

    fun observeStoryPlans(userId: String): Flow<List<StoryPlanItem>> =
        observeSubcollection(userId, "storyPlans", StoryPlanItem::class.java)

    fun observeQuickNotes(userId: String): Flow<List<QuickNote>> =
        observeSubcollection(userId, "quickNotes", QuickNote::class.java)

    fun observeActivities(userId: String): Flow<List<WritingActivity>> =
        observeSubcollection(userId, "sessions", WritingActivity::class.java)

    fun observeBackups(userId: String): Flow<List<BackupRecord>> =
        observeSubcollection(userId, "backups", BackupRecord::class.java)

    private fun <T> observeSubcollection(
        userId: String,
        collectionName: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/$collectionName"
        emitAll(
            userDoc(uid).collection(collectionName)
                .snapshots()
                .map { snapshot -> snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun unwrapAndLog(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun upsertProfile(profile: AuthorProfile): Result<Unit> = safeWrite("users") { uid ->
        val ref = userDoc(uid)
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "penName" to profile.penName.take(60).ifBlank { "Author" },
                    "bio" to profile.bio.take(500),
                    "avatarPreset" to profile.avatarPreset.take(64),
                    "dailyWordGoal" to profile.dailyWordGoal.coerceIn(1L, 100_000L),
                    "weeklyWordGoal" to profile.weeklyWordGoal.coerceIn(1L, 1_000_000L),
                    "currentStreak" to profile.currentStreak.coerceIn(0L, 10_000L),
                    "todayWordCount" to profile.todayWordCount.coerceIn(0L, 1_000_000L),
                    "weeklyWordCount" to profile.weeklyWordCount.coerceIn(0L, 5_000_000L),
                    "lastBackupLabel" to profile.lastBackupLabel.take(120),
                    "backupFrequency" to profile.backupFrequency,
                    "autoBackupEnabled" to profile.autoBackupEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "penName" to profile.penName.take(60).ifBlank { "Author" },
                    "bio" to profile.bio.take(500),
                    "avatarPreset" to profile.avatarPreset.take(64),
                    "dailyWordGoal" to profile.dailyWordGoal.coerceIn(1L, 100_000L),
                    "weeklyWordGoal" to profile.weeklyWordGoal.coerceIn(1L, 1_000_000L),
                    "currentStreak" to profile.currentStreak.coerceIn(0L, 10_000L),
                    "todayWordCount" to profile.todayWordCount.coerceIn(0L, 1_000_000L),
                    "weeklyWordCount" to profile.weeklyWordCount.coerceIn(0L, 5_000_000L),
                    "lastBackupLabel" to profile.lastBackupLabel.take(120),
                    "backupFrequency" to profile.backupFrequency,
                    "autoBackupEnabled" to profile.autoBackupEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun upsertNovel(novel: Novel): Result<Unit> = safeDocWrite("novels", novel.id) { uid, ref ->
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "title" to novel.title.take(120).ifBlank { "Untitled Novel" },
                    "subtitle" to novel.subtitle.take(160),
                    "description" to novel.description.take(2000),
                    "genre" to novel.genre.take(60),
                    "status" to novel.status,
                    "collectionName" to novel.collectionName.take(80),
                    "coverKey" to novel.coverKey.take(300),
                    "tags" to novel.tags.take(12),
                    "targetWordCount" to novel.targetWordCount.coerceIn(0L, 5_000_000L),
                    "totalWordCount" to novel.totalWordCount.coerceIn(0L, 5_000_000L),
                    "chapterCount" to novel.chapterCount.coerceIn(0L, 5000L),
                    "volumeCount" to novel.volumeCount.coerceIn(0L, 500L),
                    "favorite" to novel.favorite,
                    "archived" to novel.archived,
                    "googleDocId" to novel.googleDocId.take(128),
                    "lastEditedEpochMs" to novel.lastEditedEpochMs.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to novel.title.take(120).ifBlank { "Untitled Novel" },
                    "subtitle" to novel.subtitle.take(160),
                    "description" to novel.description.take(2000),
                    "genre" to novel.genre.take(60),
                    "status" to novel.status,
                    "collectionName" to novel.collectionName.take(80),
                    "coverKey" to novel.coverKey.take(300),
                    "tags" to novel.tags.take(12),
                    "targetWordCount" to novel.targetWordCount.coerceIn(0L, 5_000_000L),
                    "totalWordCount" to novel.totalWordCount.coerceIn(0L, 5_000_000L),
                    "chapterCount" to novel.chapterCount.coerceIn(0L, 5000L),
                    "volumeCount" to novel.volumeCount.coerceIn(0L, 500L),
                    "favorite" to novel.favorite,
                    "archived" to novel.archived,
                    "googleDocId" to novel.googleDocId.take(128),
                    "lastEditedEpochMs" to novel.lastEditedEpochMs.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun upsertVolume(volume: Volume): Result<Unit> = safeDocWrite("volumes", volume.id) { uid, ref ->
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "title" to volume.title.take(120).ifBlank { "Untitled Volume" },
                    "summary" to volume.summary.take(1000),
                    "orderIndex" to volume.orderIndex.coerceIn(0L, 10000L),
                    "archived" to volume.archived,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "novelId" to volume.novelId.take(128),
                    "title" to volume.title.take(120).ifBlank { "Untitled Volume" },
                    "summary" to volume.summary.take(1000),
                    "orderIndex" to volume.orderIndex.coerceIn(0L, 10000L),
                    "archived" to volume.archived,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun upsertChapter(chapter: Chapter): Result<Unit> = safeDocWrite("chapters", chapter.id) { uid, ref ->
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "volumeId" to chapter.volumeId.take(128),
                    "title" to chapter.title.take(140).ifBlank { "Untitled Chapter" },
                    "content" to chapter.content.take(400_000),
                    "summary" to chapter.summary.take(2000),
                    "notes" to chapter.notes.take(4000),
                    "status" to chapter.status,
                    "orderIndex" to chapter.orderIndex.coerceIn(0L, 10000L),
                    "wordCount" to chapter.wordCount.coerceIn(0L, 500_000L),
                    "targetWordCount" to chapter.targetWordCount.coerceIn(0L, 500_000L),
                    "archived" to chapter.archived,
                    "googleDocId" to chapter.googleDocId.take(128),
                    "lastEditedEpochMs" to chapter.lastEditedEpochMs.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "novelId" to chapter.novelId.take(128),
                    "volumeId" to chapter.volumeId.take(128),
                    "title" to chapter.title.take(140).ifBlank { "Untitled Chapter" },
                    "content" to chapter.content.take(400_000),
                    "summary" to chapter.summary.take(2000),
                    "notes" to chapter.notes.take(4000),
                    "status" to chapter.status,
                    "orderIndex" to chapter.orderIndex.coerceIn(0L, 10000L),
                    "wordCount" to chapter.wordCount.coerceIn(0L, 500_000L),
                    "targetWordCount" to chapter.targetWordCount.coerceIn(0L, 500_000L),
                    "archived" to chapter.archived,
                    "googleDocId" to chapter.googleDocId.take(128),
                    "lastEditedEpochMs" to chapter.lastEditedEpochMs.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun upsertCharacter(char: CharacterProfile): Result<Unit> =
        safeDocWrite("characters", char.id) { uid, ref ->
            val snap = ref.get().await()
            val mutableFields = mapOf(
                "novelId" to char.novelId.take(128),
                "name" to char.name.take(100).ifBlank { "Unnamed Character" },
                "role" to char.role.take(80),
                "appearance" to char.appearance.take(1500),
                "personality" to char.personality.take(1500),
                "background" to char.background.take(2500),
                "motivations" to char.motivations.take(1500),
                "relationships" to char.relationships.take(1500),
                "abilities" to char.abilities.take(1500),
                "characterArc" to char.characterArc.take(1500),
                "importantEvents" to char.importantEvents.take(1500),
                "personalNotes" to char.personalNotes.take(2000),
                "portraitUri" to char.portraitUri.take(500),
                "linkedChapterIds" to char.linkedChapterIds.take(50),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                ref.update(mutableFields).await()
            } else {
                ref.set(
                    mutableFields + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun upsertWorldEntry(entry: WorldEntry): Result<Unit> =
        safeDocWrite("worldEntries", entry.id) { uid, ref ->
            val snap = ref.get().await()
            val mutableFields = mapOf(
                "novelId" to entry.novelId.take(128),
                "category" to entry.category,
                "title" to entry.title.take(120).ifBlank { "Untitled Entry" },
                "summary" to entry.summary.take(600),
                "details" to entry.details.take(5000),
                "linkedEntityRefs" to entry.linkedEntityRefs.take(50),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                ref.update(mutableFields).await()
            } else {
                ref.set(
                    mutableFields + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun upsertStoryPlan(plan: StoryPlanItem): Result<Unit> =
        safeDocWrite("storyPlans", plan.id) { uid, ref ->
            val snap = ref.get().await()
            val mutableFields = mapOf(
                "novelId" to plan.novelId.take(128),
                "kind" to plan.kind,
                "title" to plan.title.take(140).ifBlank { "Untitled Beat" },
                "description" to plan.description.take(4000),
                "chronologyOrder" to plan.chronologyOrder.coerceIn(0L, 100_000L),
                "eraOrTimestamp" to plan.eraOrTimestamp.take(100),
                "statusLabel" to plan.statusLabel.take(60),
                "linkedChapterId" to plan.linkedChapterId.take(128),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                ref.update(mutableFields).await()
            } else {
                ref.set(
                    mutableFields + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun upsertQuickNote(note: QuickNote): Result<Unit> =
        safeDocWrite("quickNotes", note.id) { uid, ref ->
            val snap = ref.get().await()
            val mutableFields = mapOf(
                "title" to note.title.take(140).ifBlank { "Quick Note" },
                "body" to note.body.take(8000),
                "inbox" to note.inbox,
                "linkedNovelId" to note.linkedNovelId.take(128),
                "linkedChapterId" to note.linkedChapterId.take(128),
                "linkedTargetLabel" to note.linkedTargetLabel.take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                ref.update(mutableFields).await()
            } else {
                ref.set(
                    mutableFields + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun logActivity(activity: WritingActivity): Result<Unit> =
        safeDocWrite("sessions", activity.id) { uid, ref ->
            ref.set(
                mapOf(
                    "userId" to uid,
                    "novelId" to activity.novelId.take(128),
                    "chapterId" to activity.chapterId.take(128),
                    "title" to activity.title.take(140).ifBlank { "Studio Activity" },
                    "actionType" to activity.actionType,
                    "wordsWritten" to activity.wordsWritten.coerceIn(0L, 500_000L),
                    "durationMinutes" to activity.durationMinutes.coerceIn(0L, 1440L),
                    "createdAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
        }

    suspend fun logBackup(record: BackupRecord): Result<Unit> =
        safeDocWrite("backups", record.id) { uid, ref ->
            ref.set(
                mapOf(
                    "userId" to uid,
                    "label" to record.label.take(140).ifBlank { "Backup" },
                    "provider" to record.provider,
                    "scope" to record.scope,
                    "remoteId" to record.remoteId.take(256),
                    "remoteUrl" to record.remoteUrl.take(512),
                    "sizeBytes" to record.sizeBytes.coerceIn(0L, 1_000_000_000L),
                    "status" to record.status,
                    "errorMessage" to record.errorMessage.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteDoc(collectionName: String, docId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/$collectionName/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank())
            val ref = userDoc(uid).collection(collectionName).document(docId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun safeWrite(
        pathHint: String,
        block: suspend (uid: String) -> Unit
    ): Result<Unit> {
        var path = pathHint
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            block(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun safeDocWrite(
        collectionName: String,
        docId: String,
        block: suspend (uid: String, ref: com.google.firebase.firestore.DocumentReference) -> Unit
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/$collectionName/$docId"
        return try {
            val uid = requireUserId()
            val sanitizedId = docId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
                .ifBlank { "doc_${System.currentTimeMillis()}" }
            val ref = userDoc(uid).collection(collectionName).document(sanitizedId)
            path = ref.path
            block(uid, ref)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}

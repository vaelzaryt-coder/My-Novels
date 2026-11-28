package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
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

@Entity(tableName = "author_profiles")
data class AuthorProfileEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val penName: String,
    val bio: String,
    val avatarPreset: String,
    val dailyWordGoal: Long,
    val weeklyWordGoal: Long,
    val currentStreak: Long,
    val todayWordCount: Long,
    val weeklyWordCount: Long,
    val lastBackupLabel: String,
    val backupFrequency: String,
    val autoBackupEnabled: Boolean,
    val updatedEpochMs: Long
) {
    fun toDomain() = AuthorProfile(
        id = id,
        userId = userId,
        penName = penName,
        bio = bio,
        avatarPreset = avatarPreset,
        dailyWordGoal = dailyWordGoal,
        weeklyWordGoal = weeklyWordGoal,
        currentStreak = currentStreak,
        todayWordCount = todayWordCount,
        weeklyWordCount = weeklyWordCount,
        lastBackupLabel = lastBackupLabel,
        backupFrequency = backupFrequency,
        autoBackupEnabled = autoBackupEnabled
    )
}

fun AuthorProfile.toEntity(userId: String) = AuthorProfileEntity(
    id = id.ifBlank { userId },
    userId = userId,
    penName = penName,
    bio = bio,
    avatarPreset = avatarPreset,
    dailyWordGoal = dailyWordGoal,
    weeklyWordGoal = weeklyWordGoal,
    currentStreak = currentStreak,
    todayWordCount = todayWordCount,
    weeklyWordCount = weeklyWordCount,
    lastBackupLabel = lastBackupLabel,
    backupFrequency = backupFrequency,
    autoBackupEnabled = autoBackupEnabled,
    updatedEpochMs = System.currentTimeMillis()
)

@Entity(tableName = "novels")
data class NovelEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val genre: String,
    val status: String,
    val collectionName: String,
    val coverKey: String,
    val tagsJoined: String,
    val targetWordCount: Long,
    val totalWordCount: Long,
    val chapterCount: Long,
    val volumeCount: Long,
    val favorite: Boolean,
    val archived: Boolean,
    val googleDocId: String,
    val lastEditedEpochMs: Long
) {
    fun toDomain() = Novel(
        id = id,
        userId = userId,
        title = title,
        subtitle = subtitle,
        description = description,
        genre = genre,
        status = status,
        collectionName = collectionName,
        coverKey = coverKey,
        tags = tagsJoined.split("||").filter { it.isNotBlank() },
        targetWordCount = targetWordCount,
        totalWordCount = totalWordCount,
        chapterCount = chapterCount,
        volumeCount = volumeCount,
        favorite = favorite,
        archived = archived,
        googleDocId = googleDocId,
        lastEditedEpochMs = lastEditedEpochMs
    )
}

fun Novel.toEntity(userId: String) = NovelEntity(
    id = id,
    userId = userId,
    title = title,
    subtitle = subtitle,
    description = description,
    genre = genre,
    status = status,
    collectionName = collectionName,
    coverKey = coverKey,
    tagsJoined = tags.joinToString("||"),
    targetWordCount = targetWordCount,
    totalWordCount = totalWordCount,
    chapterCount = chapterCount,
    volumeCount = volumeCount,
    favorite = favorite,
    archived = archived,
    googleDocId = googleDocId,
    lastEditedEpochMs = lastEditedEpochMs
)

@Entity(tableName = "volumes")
data class VolumeEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val novelId: String,
    val title: String,
    val summary: String,
    val orderIndex: Long,
    val archived: Boolean
) {
    fun toDomain() = Volume(
        id = id,
        userId = userId,
        novelId = novelId,
        title = title,
        summary = summary,
        orderIndex = orderIndex,
        archived = archived
    )
}

fun Volume.toEntity(userId: String) = VolumeEntity(
    id = id,
    userId = userId,
    novelId = novelId,
    title = title,
    summary = summary,
    orderIndex = orderIndex,
    archived = archived
)

@Entity(tableName = "chapters")
data class ChapterEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val novelId: String,
    val volumeId: String,
    val title: String,
    val content: String,
    val summary: String,
    val notes: String,
    val status: String,
    val orderIndex: Long,
    val wordCount: Long,
    val targetWordCount: Long,
    val archived: Boolean,
    val googleDocId: String,
    val lastEditedEpochMs: Long
) {
    fun toDomain() = Chapter(
        id = id,
        userId = userId,
        novelId = novelId,
        volumeId = volumeId,
        title = title,
        content = content,
        summary = summary,
        notes = notes,
        status = status,
        orderIndex = orderIndex,
        wordCount = wordCount,
        targetWordCount = targetWordCount,
        archived = archived,
        googleDocId = googleDocId,
        lastEditedEpochMs = lastEditedEpochMs
    )
}

fun Chapter.toEntity(userId: String) = ChapterEntity(
    id = id,
    userId = userId,
    novelId = novelId,
    volumeId = volumeId,
    title = title,
    content = content,
    summary = summary,
    notes = notes,
    status = status,
    orderIndex = orderIndex,
    wordCount = wordCount,
    targetWordCount = targetWordCount,
    archived = archived,
    googleDocId = googleDocId,
    lastEditedEpochMs = lastEditedEpochMs
)

@Entity(tableName = "characters")
data class CharacterEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val novelId: String,
    val name: String,
    val role: String,
    val appearance: String,
    val personality: String,
    val background: String,
    val motivations: String,
    val relationships: String,
    val abilities: String,
    val characterArc: String,
    val importantEvents: String,
    val personalNotes: String,
    val portraitUri: String,
    val linkedChapterIdsJoined: String
) {
    fun toDomain() = CharacterProfile(
        id = id,
        userId = userId,
        novelId = novelId,
        name = name,
        role = role,
        appearance = appearance,
        personality = personality,
        background = background,
        motivations = motivations,
        relationships = relationships,
        abilities = abilities,
        characterArc = characterArc,
        importantEvents = importantEvents,
        personalNotes = personalNotes,
        portraitUri = portraitUri,
        linkedChapterIds = linkedChapterIdsJoined.split("||").filter { it.isNotBlank() }
    )
}

fun CharacterProfile.toEntity(userId: String) = CharacterEntity(
    id = id,
    userId = userId,
    novelId = novelId,
    name = name,
    role = role,
    appearance = appearance,
    personality = personality,
    background = background,
    motivations = motivations,
    relationships = relationships,
    abilities = abilities,
    characterArc = characterArc,
    importantEvents = importantEvents,
    personalNotes = personalNotes,
    portraitUri = portraitUri,
    linkedChapterIdsJoined = linkedChapterIds.joinToString("||")
)

@Entity(tableName = "world_entries")
data class WorldEntryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val novelId: String,
    val category: String,
    val title: String,
    val summary: String,
    val details: String,
    val linkedEntityRefsJoined: String
) {
    fun toDomain() = WorldEntry(
        id = id,
        userId = userId,
        novelId = novelId,
        category = category,
        title = title,
        summary = summary,
        details = details,
        linkedEntityRefs = linkedEntityRefsJoined.split("||").filter { it.isNotBlank() }
    )
}

fun WorldEntry.toEntity(userId: String) = WorldEntryEntity(
    id = id,
    userId = userId,
    novelId = novelId,
    category = category,
    title = title,
    summary = summary,
    details = details,
    linkedEntityRefsJoined = linkedEntityRefs.joinToString("||")
)

@Entity(tableName = "story_plans")
data class StoryPlanEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val novelId: String,
    val kind: String,
    val title: String,
    val description: String,
    val chronologyOrder: Long,
    val eraOrTimestamp: String,
    val statusLabel: String,
    val linkedChapterId: String
) {
    fun toDomain() = StoryPlanItem(
        id = id,
        userId = userId,
        novelId = novelId,
        kind = kind,
        title = title,
        description = description,
        chronologyOrder = chronologyOrder,
        eraOrTimestamp = eraOrTimestamp,
        statusLabel = statusLabel,
        linkedChapterId = linkedChapterId
    )
}

fun StoryPlanItem.toEntity(userId: String) = StoryPlanEntity(
    id = id,
    userId = userId,
    novelId = novelId,
    kind = kind,
    title = title,
    description = description,
    chronologyOrder = chronologyOrder,
    eraOrTimestamp = eraOrTimestamp,
    statusLabel = statusLabel,
    linkedChapterId = linkedChapterId
)

@Entity(tableName = "quick_notes")
data class QuickNoteEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val body: String,
    val inbox: Boolean,
    val linkedNovelId: String,
    val linkedChapterId: String,
    val linkedTargetLabel: String
) {
    fun toDomain() = QuickNote(
        id = id,
        userId = userId,
        title = title,
        body = body,
        inbox = inbox,
        linkedNovelId = linkedNovelId,
        linkedChapterId = linkedChapterId,
        linkedTargetLabel = linkedTargetLabel
    )
}

fun QuickNote.toEntity(userId: String) = QuickNoteEntity(
    id = id,
    userId = userId,
    title = title,
    body = body,
    inbox = inbox,
    linkedNovelId = linkedNovelId,
    linkedChapterId = linkedChapterId,
    linkedTargetLabel = linkedTargetLabel
)

@Entity(tableName = "writing_activities")
data class WritingActivityEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val novelId: String,
    val chapterId: String,
    val title: String,
    val actionType: String,
    val wordsWritten: Long,
    val durationMinutes: Long,
    val createdEpochMs: Long
) {
    fun toDomain() = WritingActivity(
        id = id,
        userId = userId,
        novelId = novelId,
        chapterId = chapterId,
        title = title,
        actionType = actionType,
        wordsWritten = wordsWritten,
        durationMinutes = durationMinutes
    )
}

fun WritingActivity.toEntity(userId: String, createdEpochMs: Long = System.currentTimeMillis()) =
    WritingActivityEntity(
        id = id,
        userId = userId,
        novelId = novelId,
        chapterId = chapterId,
        title = title,
        actionType = actionType,
        wordsWritten = wordsWritten,
        durationMinutes = durationMinutes,
        createdEpochMs = createdEpochMs
    )

@Entity(tableName = "backup_records")
data class BackupRecordEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val label: String,
    val provider: String,
    val scope: String,
    val remoteId: String,
    val remoteUrl: String,
    val sizeBytes: Long,
    val status: String,
    val errorMessage: String,
    val createdEpochMs: Long
) {
    fun toDomain() = BackupRecord(
        id = id,
        userId = userId,
        label = label,
        provider = provider,
        scope = scope,
        remoteId = remoteId,
        remoteUrl = remoteUrl,
        sizeBytes = sizeBytes,
        status = status,
        errorMessage = errorMessage
    )
}

fun BackupRecord.toEntity(userId: String, createdEpochMs: Long = System.currentTimeMillis()) =
    BackupRecordEntity(
        id = id,
        userId = userId,
        label = label,
        provider = provider,
        scope = scope,
        remoteId = remoteId,
        remoteUrl = remoteUrl,
        sizeBytes = sizeBytes,
        status = status,
        errorMessage = errorMessage,
        createdEpochMs = createdEpochMs
    )

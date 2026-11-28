package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StudioDao {
    @Query("SELECT * FROM author_profiles WHERE userId = :userId LIMIT 1")
    fun observeProfile(userId: String): Flow<AuthorProfileEntity?>

    @Query("SELECT * FROM author_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getProfileSync(userId: String): AuthorProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: AuthorProfileEntity)

    @Query("SELECT * FROM novels WHERE userId = :userId ORDER BY lastEditedEpochMs DESC")
    fun observeNovels(userId: String): Flow<List<NovelEntity>>

    @Query("SELECT * FROM novels WHERE userId = :userId")
    suspend fun getNovelsSync(userId: String): List<NovelEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNovel(novel: NovelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNovels(novels: List<NovelEntity>)

    @Query("DELETE FROM novels WHERE userId = :userId AND id = :novelId")
    suspend fun deleteNovel(userId: String, novelId: String)

    @Query("SELECT * FROM volumes WHERE userId = :userId ORDER BY orderIndex ASC")
    fun observeVolumes(userId: String): Flow<List<VolumeEntity>>

    @Query("SELECT * FROM volumes WHERE userId = :userId")
    suspend fun getVolumesSync(userId: String): List<VolumeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVolume(volume: VolumeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVolumes(volumes: List<VolumeEntity>)

    @Query("DELETE FROM volumes WHERE userId = :userId AND id = :volumeId")
    suspend fun deleteVolume(userId: String, volumeId: String)

    @Query("SELECT * FROM chapters WHERE userId = :userId ORDER BY orderIndex ASC")
    fun observeChapters(userId: String): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters WHERE userId = :userId")
    suspend fun getChaptersSync(userId: String): List<ChapterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapter(chapter: ChapterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapters(chapters: List<ChapterEntity>)

    @Query("DELETE FROM chapters WHERE userId = :userId AND id = :chapterId")
    suspend fun deleteChapter(userId: String, chapterId: String)

    @Query("SELECT * FROM characters WHERE userId = :userId ORDER BY name ASC")
    fun observeCharacters(userId: String): Flow<List<CharacterEntity>>

    @Query("SELECT * FROM characters WHERE userId = :userId")
    suspend fun getCharactersSync(userId: String): List<CharacterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCharacter(character: CharacterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCharacters(characters: List<CharacterEntity>)

    @Query("DELETE FROM characters WHERE userId = :userId AND id = :characterId")
    suspend fun deleteCharacter(userId: String, characterId: String)

    @Query("SELECT * FROM world_entries WHERE userId = :userId ORDER BY title ASC")
    fun observeWorldEntries(userId: String): Flow<List<WorldEntryEntity>>

    @Query("SELECT * FROM world_entries WHERE userId = :userId")
    suspend fun getWorldEntriesSync(userId: String): List<WorldEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorldEntry(entry: WorldEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorldEntries(entries: List<WorldEntryEntity>)

    @Query("DELETE FROM world_entries WHERE userId = :userId AND id = :entryId")
    suspend fun deleteWorldEntry(userId: String, entryId: String)

    @Query("SELECT * FROM story_plans WHERE userId = :userId ORDER BY chronologyOrder ASC")
    fun observeStoryPlans(userId: String): Flow<List<StoryPlanEntity>>

    @Query("SELECT * FROM story_plans WHERE userId = :userId")
    suspend fun getStoryPlansSync(userId: String): List<StoryPlanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStoryPlan(plan: StoryPlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStoryPlans(plans: List<StoryPlanEntity>)

    @Query("DELETE FROM story_plans WHERE userId = :userId AND id = :planId")
    suspend fun deleteStoryPlan(userId: String, planId: String)

    @Query("SELECT * FROM quick_notes WHERE userId = :userId ORDER BY inbox DESC, title ASC")
    fun observeQuickNotes(userId: String): Flow<List<QuickNoteEntity>>

    @Query("SELECT * FROM quick_notes WHERE userId = :userId")
    suspend fun getQuickNotesSync(userId: String): List<QuickNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuickNote(note: QuickNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuickNotes(notes: List<QuickNoteEntity>)

    @Query("DELETE FROM quick_notes WHERE userId = :userId AND id = :noteId")
    suspend fun deleteQuickNote(userId: String, noteId: String)

    @Query("SELECT * FROM writing_activities WHERE userId = :userId ORDER BY createdEpochMs DESC LIMIT 40")
    fun observeActivities(userId: String): Flow<List<WritingActivityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: WritingActivityEntity)

    @Query("SELECT * FROM backup_records WHERE userId = :userId ORDER BY createdEpochMs DESC LIMIT 30")
    fun observeBackups(userId: String): Flow<List<BackupRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBackup(backup: BackupRecordEntity)
}

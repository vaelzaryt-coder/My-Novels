package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class NovelStatus(val label: String) {
    PLANNING("Planning"),
    DRAFTING("Drafting"),
    REVISING("Revising"),
    COMPLETED("Completed"),
    PUBLISHED("Published");

    companion object {
        fun fromRaw(raw: String?): NovelStatus =
            entries.firstOrNull { it.name == raw } ?: PLANNING
    }
}

enum class ChapterStatus(val label: String) {
    OUTLINE("Outline"),
    DRAFT("Draft"),
    REVISED("Revised"),
    FINAL("Final");

    companion object {
        fun fromRaw(raw: String?): ChapterStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class WorldCategory(val label: String) {
    LOCATIONS("Locations"),
    KINGDOMS("Kingdoms & Nations"),
    FACTIONS("Organizations & Factions"),
    MAGIC_SYSTEMS("Magic Systems"),
    SPECIES("Species & Races"),
    HISTORY("History & Lore"),
    RELIGIONS("Religions & Cultures"),
    ARTIFACTS("Items & Artifacts"),
    TERMINOLOGY("Terminology");

    companion object {
        fun fromRaw(raw: String?): WorldCategory =
            entries.firstOrNull { it.name == raw } ?: LOCATIONS
    }
}

enum class StoryPlanKind(val label: String) {
    OUTLINE("Story Outline"),
    TIMELINE_EVENT("Plot Timeline"),
    SCENE_CARD("Scene Board"),
    ARC("Character & Story Arcs"),
    SUBPLOT("Subplots"),
    RESEARCH("Research & Bible");

    companion object {
        fun fromRaw(raw: String?): StoryPlanKind =
            entries.firstOrNull { it.name == raw } ?: OUTLINE
    }
}

enum class BackupFrequency(val label: String) {
    MANUAL("Manual Only"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    AFTER_SESSION("After Writing Session"),
    AFTER_EDITS("After 5 Chapter Saves");

    companion object {
        fun fromRaw(raw: String?): BackupFrequency =
            entries.firstOrNull { it.name == raw } ?: MANUAL
    }
}

enum class BackupProvider(val label: String) {
    CLOUD_STUDIO("Cloud Studio Sync"),
    GOOGLE_DRIVE("Google Drive"),
    GOOGLE_DOCS("Google Docs"),
    LOCAL_FILE("Local Device File");

    companion object {
        fun fromRaw(raw: String?): BackupProvider =
            entries.firstOrNull { it.name == raw } ?: LOCAL_FILE
    }
}

enum class BackupScope(val label: String) {
    FULL_LIBRARY("Entire Library"),
    NOVEL("Single Novel"),
    VOLUME("Selected Volume"),
    CHAPTER("Single Chapter");

    companion object {
        fun fromRaw(raw: String?): BackupScope =
            entries.firstOrNull { it.name == raw } ?: FULL_LIBRARY
    }
}

enum class EditorFontChoice(val label: String) {
    LORA_SERIF("Lora Serif"),
    PLAYFAIR_SERIF("Playfair Display"),
    SANS_CLEAN("Plus Jakarta Sans"),
    MONO_TYPEWRITER("JetBrains Mono")
}

enum class EditorThemeMode(val label: String) {
    MIDNIGHT_OBSIDIAN("Midnight Ink"),
    PARCHMENT_LIGHT("Warm Parchment")
}

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    TXT("Plain Text (.txt)", "txt", "text/plain"),
    MARKDOWN("Markdown (.md)", "md", "text/markdown"),
    HTML("Rich Web Manuscript (.html)", "html", "text/html"),
    DOCX("Word Document (.docx)", "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    PDF("Print-Ready PDF (.pdf)", "pdf", "application/pdf"),
    EPUB("E-Book (.epub)", "epub", "application/epub+zip")
}

@Keep
@IgnoreExtraProperties
data class AuthorProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val penName: String = "Vaelen Noctis",
    val bio: String = "Chronicler of fractured kingdoms and fallen oaths.",
    val avatarPreset: String = "tuo_author",
    val dailyWordGoal: Long = 1500L,
    val weeklyWordGoal: Long = 10000L,
    val currentStreak: Long = 7L,
    val todayWordCount: Long = 840L,
    val weeklyWordCount: Long = 6420L,
    val lastBackupLabel: String = "Local & Cloud Ready",
    val backupFrequency: String = BackupFrequency.DAILY.name,
    val autoBackupEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Novel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val description: String = "",
    val genre: String = "Dark Fantasy",
    val status: String = NovelStatus.DRAFTING.name,
    val collectionName: String = "Main Series",
    val coverKey: String = "tuo_cover",
    val tags: List<String> = emptyList(),
    val targetWordCount: Long = 90000L,
    val totalWordCount: Long = 0L,
    val chapterCount: Long = 0L,
    val volumeCount: Long = 0L,
    val favorite: Boolean = false,
    val archived: Boolean = false,
    val googleDocId: String = "",
    val lastEditedEpochMs: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Volume(
    @DocumentId val id: String = "",
    val userId: String = "",
    val novelId: String = "",
    val title: String = "",
    val summary: String = "",
    val orderIndex: Long = 0L,
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Chapter(
    @DocumentId val id: String = "",
    val userId: String = "",
    val novelId: String = "",
    val volumeId: String = "",
    val title: String = "",
    val content: String = "",
    val summary: String = "",
    val notes: String = "",
    val status: String = ChapterStatus.DRAFT.name,
    val orderIndex: Long = 0L,
    val wordCount: Long = 0L,
    val targetWordCount: Long = 2500L,
    val archived: Boolean = false,
    val googleDocId: String = "",
    val lastEditedEpochMs: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CharacterProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val novelId: String = "",
    val name: String = "",
    val role: String = "",
    val appearance: String = "",
    val personality: String = "",
    val background: String = "",
    val motivations: String = "",
    val relationships: String = "",
    val abilities: String = "",
    val characterArc: String = "",
    val importantEvents: String = "",
    val personalNotes: String = "",
    val portraitUri: String = "",
    val linkedChapterIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorldEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val novelId: String = "",
    val category: String = WorldCategory.LOCATIONS.name,
    val title: String = "",
    val summary: String = "",
    val details: String = "",
    val linkedEntityRefs: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoryPlanItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val novelId: String = "",
    val kind: String = StoryPlanKind.OUTLINE.name,
    val title: String = "",
    val description: String = "",
    val chronologyOrder: Long = 0L,
    val eraOrTimestamp: String = "",
    val statusLabel: String = "Planned",
    val linkedChapterId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuickNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val inbox: Boolean = true,
    val linkedNovelId: String = "",
    val linkedChapterId: String = "",
    val linkedTargetLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WritingActivity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val novelId: String = "",
    val chapterId: String = "",
    val title: String = "",
    val actionType: String = "EDITED",
    val wordsWritten: Long = 0L,
    val durationMinutes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BackupRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val provider: String = BackupProvider.CLOUD_STUDIO.name,
    val scope: String = BackupScope.FULL_LIBRARY.name,
    val remoteId: String = "",
    val remoteUrl: String = "",
    val sizeBytes: Long = 0L,
    val status: String = "COMPLETED",
    val errorMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class EditorPreferences(
    val fontChoice: EditorFontChoice = EditorFontChoice.LORA_SERIF,
    val fontSizeSp: Float = 17f,
    val lineSpacingMultiplier: Float = 1.65f,
    val pageWidthFraction: Float = 1.0f,
    val editorTheme: EditorThemeMode = EditorThemeMode.MIDNIGHT_OBSIDIAN,
    val typewriterMode: Boolean = false,
    val focusModeDefault: Boolean = false,
    val autosaveIntervalSeconds: Int = 5,
    val ambientSoundEnabled: Boolean = false,
    val showParagraphIndent: Boolean = true,
    val driveFolderId: String = "",
    val driveFolderName: String = "My Novel Backups",
    val driveConnectedEmail: String = "",
    val backupAfterEditsThreshold: Int = 5,
    val recentSearches: List<String> = emptyList(),
    val darkAppTheme: Boolean = true
)

data class ExportOptions(
    val format: ExportFormat = ExportFormat.DOCX,
    val scope: BackupScope = BackupScope.NOVEL,
    val includeTitlePage: Boolean = true,
    val includeAuthorInfo: Boolean = true,
    val includeTableOfContents: Boolean = true,
    val includeChapterNotes: Boolean = false,
    val includeOutlines: Boolean = false,
    val preserveFormatting: Boolean = true,
    val combineChaptersInGoogleDoc: Boolean = true
)

data class SearchHit(
    val id: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val snippet: String,
    val novelId: String = "",
    val chapterId: String = ""
)

fun countWords(text: String): Int {
    if (text.isBlank()) return 0
    return text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
}

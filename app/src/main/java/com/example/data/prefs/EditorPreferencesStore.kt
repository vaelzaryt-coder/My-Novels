package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.EditorFontChoice
import com.example.model.EditorPreferences
import com.example.model.EditorThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "studio_preferences")

class EditorPreferencesStore(private val context: Context) {
    private object Keys {
        val FONT_CHOICE = stringPreferencesKey("font_choice")
        val FONT_SIZE = floatPreferencesKey("font_size")
        val LINE_SPACING = floatPreferencesKey("line_spacing")
        val PAGE_WIDTH = floatPreferencesKey("page_width")
        val EDITOR_THEME = stringPreferencesKey("editor_theme")
        val TYPEWRITER = booleanPreferencesKey("typewriter_mode")
        val FOCUS_DEFAULT = booleanPreferencesKey("focus_default")
        val AUTOSAVE_SECONDS = intPreferencesKey("autosave_seconds")
        val AMBIENT_SOUND = booleanPreferencesKey("ambient_sound")
        val PARAGRAPH_INDENT = booleanPreferencesKey("paragraph_indent")
        val DRIVE_FOLDER_ID = stringPreferencesKey("drive_folder_id")
        val DRIVE_FOLDER_NAME = stringPreferencesKey("drive_folder_name")
        val DRIVE_EMAIL = stringPreferencesKey("drive_email")
        val BACKUP_EDITS_THRESHOLD = intPreferencesKey("backup_edits_threshold")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val DARK_APP_THEME = booleanPreferencesKey("dark_app_theme")
    }

    val preferencesFlow: Flow<EditorPreferences> = context.studioPrefsDataStore.data.map { prefs ->
        EditorPreferences(
            fontChoice = EditorFontChoice.entries.firstOrNull { it.name == prefs[Keys.FONT_CHOICE] }
                ?: EditorFontChoice.LORA_SERIF,
            fontSizeSp = prefs[Keys.FONT_SIZE] ?: 17f,
            lineSpacingMultiplier = prefs[Keys.LINE_SPACING] ?: 1.65f,
            pageWidthFraction = prefs[Keys.PAGE_WIDTH] ?: 1.0f,
            editorTheme = EditorThemeMode.entries.firstOrNull { it.name == prefs[Keys.EDITOR_THEME] }
                ?: EditorThemeMode.MIDNIGHT_OBSIDIAN,
            typewriterMode = prefs[Keys.TYPEWRITER] ?: false,
            focusModeDefault = prefs[Keys.FOCUS_DEFAULT] ?: false,
            autosaveIntervalSeconds = prefs[Keys.AUTOSAVE_SECONDS] ?: 5,
            ambientSoundEnabled = prefs[Keys.AMBIENT_SOUND] ?: false,
            showParagraphIndent = prefs[Keys.PARAGRAPH_INDENT] ?: true,
            driveFolderId = prefs[Keys.DRIVE_FOLDER_ID] ?: "",
            driveFolderName = prefs[Keys.DRIVE_FOLDER_NAME] ?: "My Novel Backups",
            driveConnectedEmail = prefs[Keys.DRIVE_EMAIL] ?: "",
            backupAfterEditsThreshold = prefs[Keys.BACKUP_EDITS_THRESHOLD] ?: 5,
            recentSearches = (prefs[Keys.RECENT_SEARCHES] ?: "")
                .split("||")
                .filter { it.isNotBlank() },
            darkAppTheme = prefs[Keys.DARK_APP_THEME] ?: true
        )
    }

    suspend fun update(transform: (EditorPreferences) -> EditorPreferences) {
        context.studioPrefsDataStore.edit { prefs ->
            val current = EditorPreferences(
                fontChoice = EditorFontChoice.entries.firstOrNull { it.name == prefs[Keys.FONT_CHOICE] }
                    ?: EditorFontChoice.LORA_SERIF,
                fontSizeSp = prefs[Keys.FONT_SIZE] ?: 17f,
                lineSpacingMultiplier = prefs[Keys.LINE_SPACING] ?: 1.65f,
                pageWidthFraction = prefs[Keys.PAGE_WIDTH] ?: 1.0f,
                editorTheme = EditorThemeMode.entries.firstOrNull { it.name == prefs[Keys.EDITOR_THEME] }
                    ?: EditorThemeMode.MIDNIGHT_OBSIDIAN,
                typewriterMode = prefs[Keys.TYPEWRITER] ?: false,
                focusModeDefault = prefs[Keys.FOCUS_DEFAULT] ?: false,
                autosaveIntervalSeconds = prefs[Keys.AUTOSAVE_SECONDS] ?: 5,
                ambientSoundEnabled = prefs[Keys.AMBIENT_SOUND] ?: false,
                showParagraphIndent = prefs[Keys.PARAGRAPH_INDENT] ?: true,
                driveFolderId = prefs[Keys.DRIVE_FOLDER_ID] ?: "",
                driveFolderName = prefs[Keys.DRIVE_FOLDER_NAME] ?: "My Novel Backups",
                driveConnectedEmail = prefs[Keys.DRIVE_EMAIL] ?: "",
                backupAfterEditsThreshold = prefs[Keys.BACKUP_EDITS_THRESHOLD] ?: 5,
                recentSearches = (prefs[Keys.RECENT_SEARCHES] ?: "")
                    .split("||")
                    .filter { it.isNotBlank() },
                darkAppTheme = prefs[Keys.DARK_APP_THEME] ?: true
            )
            val next = transform(current)
            prefs[Keys.FONT_CHOICE] = next.fontChoice.name
            prefs[Keys.FONT_SIZE] = next.fontSizeSp
            prefs[Keys.LINE_SPACING] = next.lineSpacingMultiplier
            prefs[Keys.PAGE_WIDTH] = next.pageWidthFraction
            prefs[Keys.EDITOR_THEME] = next.editorTheme.name
            prefs[Keys.TYPEWRITER] = next.typewriterMode
            prefs[Keys.FOCUS_DEFAULT] = next.focusModeDefault
            prefs[Keys.AUTOSAVE_SECONDS] = next.autosaveIntervalSeconds
            prefs[Keys.AMBIENT_SOUND] = next.ambientSoundEnabled
            prefs[Keys.PARAGRAPH_INDENT] = next.showParagraphIndent
            prefs[Keys.DRIVE_FOLDER_ID] = next.driveFolderId
            prefs[Keys.DRIVE_FOLDER_NAME] = next.driveFolderName
            prefs[Keys.DRIVE_EMAIL] = next.driveConnectedEmail
            prefs[Keys.BACKUP_EDITS_THRESHOLD] = next.backupAfterEditsThreshold
            prefs[Keys.RECENT_SEARCHES] = next.recentSearches.distinct().take(10).joinToString("||")
            prefs[Keys.DARK_APP_THEME] = next.darkAppTheme
        }
    }
}

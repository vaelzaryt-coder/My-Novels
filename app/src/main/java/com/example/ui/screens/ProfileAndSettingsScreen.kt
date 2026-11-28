package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AuthorProfile
import com.example.model.EditorFontChoice
import com.example.model.EditorPreferences
import com.example.model.EditorThemeMode
import com.example.ui.components.AuthorAvatarImage
import com.example.ui.components.StudioCard
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.DisplaySerifFont
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoyalGlow
import com.example.ui.theme.RoyalSapphire
import com.example.ui.theme.SoftSilver
import com.example.ui.theme.WarmParchment
import com.example.ui.viewmodel.StudioUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileAndSettingsScreen(
    state: StudioUiState,
    onSaveProfile: (AuthorProfile) -> Unit,
    onUpdatePreferences: ((EditorPreferences) -> EditorPreferences) -> Unit,
    onSignOut: () -> Unit
) {
    var penName by remember(state.profile.penName) { mutableStateOf(state.profile.penName) }
    var bio by remember(state.profile.bio) { mutableStateOf(state.profile.bio) }
    var dailyGoal by remember(state.profile.dailyWordGoal) { mutableStateOf(state.profile.dailyWordGoal.toString()) }
    var weeklyGoal by remember(state.profile.weeklyWordGoal) { mutableStateOf(state.profile.weeklyWordGoal.toString()) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onSaveProfile(state.profile.copy(avatarPreset = uri.toString()))
        }
    }

    val totalWords = remember(state.novels) { state.novels.sumOf { it.totalWordCount } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ObsidianVoid, MidnightNavy, ObsidianVoid))),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                "Author Profile & Settings",
                style = MaterialTheme.typography.headlineLarge.copy(fontFamily = DisplaySerifFont),
                color = WarmParchment
            )
        }

        // Author Identity Card
        item {
            StudioCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    AuthorAvatarImage(
                        avatarPreset = state.profile.avatarPreset,
                        penName = state.profile.penName,
                        size = 72.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.profile.penName, style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplaySerifFont), color = WarmParchment)
                        Text(
                            "$totalWords total words · ${state.novels.size} novels · ${state.chapters.size} chapters",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalGlow
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Change Avatar")
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = penName,
                    onValueChange = { penName = it },
                    label = { Text("Pen Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Author Bio") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dailyGoal,
                        onValueChange = { dailyGoal = it.filter { c -> c.isDigit() } },
                        label = { Text("Daily Goal") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weeklyGoal,
                        onValueChange = { weeklyGoal = it.filter { c -> c.isDigit() } },
                        label = { Text("Weekly Goal") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onSaveProfile(
                            state.profile.copy(
                                penName = penName.ifBlank { state.profile.penName },
                                bio = bio,
                                dailyWordGoal = dailyGoal.toLongOrNull() ?: state.profile.dailyWordGoal,
                                weeklyWordGoal = weeklyGoal.toLongOrNull() ?: state.profile.weeklyWordGoal
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalSapphire),
                    modifier = Modifier.fillMaxWidth().testTag("save_profile_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Save Author Profile")
                }
            }
        }

        // Studio & Editor Defaults
        item {
            StudioCard(modifier = Modifier.fillMaxWidth()) {
                Text("Studio Appearance & Editor Defaults", style = MaterialTheme.typography.titleMedium, color = WarmParchment)
                Spacer(Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Dark Fantasy Studio Theme", color = WarmParchment)
                    Switch(
                        checked = state.preferences.darkAppTheme,
                        onCheckedChange = { dark -> onUpdatePreferences { it.copy(darkAppTheme = dark) } }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Open Editor in Focus Mode", color = WarmParchment)
                    Switch(
                        checked = state.preferences.focusModeDefault,
                        onCheckedChange = { focus -> onUpdatePreferences { it.copy(focusModeDefault = focus) } }
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text("Default Manuscript Font", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EditorFontChoice.entries.forEach { f ->
                        FilterChip(
                            selected = state.preferences.fontChoice == f,
                            onClick = { onUpdatePreferences { it.copy(fontChoice = f) } },
                            label = { Text(f.label) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("Default Editor Paper", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EditorThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.preferences.editorTheme == mode,
                            onClick = { onUpdatePreferences { it.copy(editorTheme = mode) } },
                            label = { Text(mode.label) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("Auto-Save Interval", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(2, 5, 10, 15).forEach { sec ->
                        FilterChip(
                            selected = state.preferences.autosaveIntervalSeconds == sec,
                            onClick = { onUpdatePreferences { it.copy(autosaveIntervalSeconds = sec) } },
                            label = { Text("${sec}s") }
                        )
                    }
                }
            }
        }

        // Data Summary & Sign Out
        item {
            StudioCard(modifier = Modifier.fillMaxWidth()) {
                Text("Storage, Privacy & Account", style = MaterialTheme.typography.titleMedium, color = WarmParchment)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Manuscripts are saved locally in encrypted-at-rest Android storage (Room) and synced privately to your authenticated Firebase workspace.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftSilver
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Characters: ${state.characters.size} · World Lore: ${state.worldEntries.size} · Plans: ${state.storyPlans.size} · Notes: ${state.quickNotes.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalGlow
                )
                Spacer(Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CrimsonEmber)
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out", color = CrimsonEmber)
                }
            }
        }
    }
}

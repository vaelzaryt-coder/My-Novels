package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Novel
import com.example.model.NovelStatus
import com.example.ui.components.AuthorAvatarImage
import com.example.ui.components.NovelCoverImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.AbyssalSlate
import com.example.ui.theme.BlackOrchid
import com.example.ui.theme.BorderMidnight
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.DisplaySerifFont
import com.example.ui.theme.ElevatedIndigo
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MutedViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OrchidMist
import com.example.ui.theme.RoyalGlow
import com.example.ui.theme.RoyalSapphire
import com.example.ui.theme.SoftSilver
import com.example.ui.theme.WarmParchment
import com.example.ui.viewmodel.StudioUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    state: StudioUiState,
    driveConnected: Boolean,
    onContinueWriting: (novelId: String, chapterId: String) -> Unit,
    onOpenNovel: (String) -> Unit,
    onCreateNovelClick: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQuickNote: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenWorkspace: () -> Unit,
    onImportManuscript: () -> Unit,
    onUpdateGoals: (daily: Long, weekly: Long) -> Unit
) {
    val activeNovels = remember(state.novels) {
        state.novels.filter { !it.archived }.sortedByDescending { it.lastEditedEpochMs }
    }
    val primaryNovel = activeNovels.firstOrNull()
    val latestChapter = remember(primaryNovel, state.chapters) {
        if (primaryNovel == null) null
        else state.chapters
            .filter { it.novelId == primaryNovel.id && !it.archived }
            .maxByOrNull { it.lastEditedEpochMs }
    }

    var showGoalsDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(ObsidianVoid, MidnightNavy, ObsidianVoid)
                )
            ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Compact Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    AuthorAvatarImage(
                        avatarPreset = state.profile.avatarPreset,
                        penName = state.profile.penName,
                        size = 44.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "MY NOVEL STUDIO",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalGlow
                        )
                        Text(
                            text = "Welcome back, ${state.profile.penName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmParchment,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("dashboard_search_button")
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Global Search", tint = WarmParchment)
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("dashboard_settings_button")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = WarmParchment)
                    }
                }
            }
        }

        // 2. Hero Continue Writing Card (TUO Featured)
        item {
            if (primaryNovel != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, BorderMidnight, RoundedCornerShape(22.dp))
                        .clickable { onOpenNovel(primaryNovel.id) }
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_banner),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        ObsidianVoid.copy(alpha = 0.94f),
                                        MidnightNavy.copy(alpha = 0.84f),
                                        BlackOrchid.copy(alpha = 0.72f)
                                    )
                                )
                            )
                    )
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NovelCoverImage(
                                coverKey = primaryNovel.coverKey,
                                title = primaryNovel.title,
                                modifier = Modifier
                                    .width(86.dp)
                                    .height(120.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                StatusPill(
                                    label = NovelStatus.fromRaw(primaryNovel.status).label,
                                    containerColor = CrimsonEmber.copy(alpha = 0.25f),
                                    borderColor = CrimsonEmber.copy(alpha = 0.6f)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = primaryNovel.title,
                                    style = MaterialTheme.typography.headlineLarge.copy(fontFamily = DisplaySerifFont),
                                    color = WarmParchment,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (primaryNovel.subtitle.isNotBlank()) {
                                    Text(
                                        text = primaryNovel.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OrchidMist,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "${primaryNovel.totalWordCount} words · ${primaryNovel.chapterCount} chapters · ${primaryNovel.volumeCount} volumes",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SoftSilver
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        val progress = (primaryNovel.totalWordCount.toFloat() / primaryNovel.targetWordCount.coerceAtLeast(1L))
                            .coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { progress },
                            color = RoyalSapphire,
                            trackColor = ElevatedIndigo,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val chapId = latestChapter?.id
                                        ?: state.chapters.firstOrNull { it.novelId == primaryNovel.id }?.id.orEmpty()
                                    if (chapId.isNotBlank()) {
                                        onContinueWriting(primaryNovel.id, chapId)
                                    } else {
                                        onOpenNovel(primaryNovel.id)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalSapphire),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("continue_writing_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = latestChapter?.let { "Continue: ${it.title.substringBefore(":")}" }
                                        ?: "Continue Writing",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = onCreateNovelClick,
                                border = BorderStroke(1.dp, MutedViolet.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("create_new_novel_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = OrchidMist)
                                Spacer(Modifier.width(4.dp))
                                Text("New Novel", color = WarmParchment)
                            }
                        }
                    }
                }
            } else {
                Button(
                    onClick = onCreateNovelClick,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalSapphire),
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("create_new_novel_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Create Your First Novel")
                }
            }
        }

        // 3. Quick Actions Strip
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item { QuickActionChip("Quick Note", Icons.Rounded.NoteAdd, onOpenQuickNote) }
                item { QuickActionChip("Story Bible", Icons.Rounded.AutoAwesome, onOpenWorkspace) }
                item { QuickActionChip("Import File", Icons.Rounded.FileUpload, onImportManuscript) }
                item { QuickActionChip("Cloud Backup", Icons.Rounded.Backup, onOpenBackup) }
            }
        }

        // 4. Writing Progress & Goals + Streak Panel
        item {
            val dailyPct = (state.profile.todayWordCount.toFloat() / state.profile.dailyWordGoal.coerceAtLeast(1L))
                .coerceIn(0f, 1f)
            val weeklyPct = (state.profile.weeklyWordCount.toFloat() / state.profile.weeklyWordGoal.coerceAtLeast(1L))
                .coerceIn(0f, 1f)

            StudioCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.TrackChanges, contentDescription = null, tint = RoyalGlow)
                        Spacer(Modifier.width(8.dp))
                        Text("Writing Progress & Goals", style = MaterialTheme.typography.titleMedium, color = WarmParchment)
                    }
                    TextButton(
                        onClick = { showGoalsDialog = true },
                        modifier = Modifier.testTag("edit_goals_button")
                    ) {
                        Text("Edit Targets", color = RoyalGlow)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        label = "Daily Words",
                        value = "${state.profile.todayWordCount} / ${state.profile.dailyWordGoal}",
                        progress = dailyPct,
                        accent = RoyalSapphire,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Weekly Words",
                        value = "${state.profile.weeklyWordCount} / ${state.profile.weeklyWordGoal}",
                        progress = weeklyPct,
                        accent = MutedViolet,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MidnightNavy)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = CrimsonEmber)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${state.profile.currentStreak}-Day Writing Streak",
                            style = MaterialTheme.typography.titleSmall,
                            color = WarmParchment
                        )
                    }
                    Text(
                        "${state.chapters.size} chapters · ${state.characters.size} characters",
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftSilver
                    )
                }
            }
        }

        // 5. Recently Opened Novels
        item {
            SectionHeader(
                title = "Your Manuscripts",
                subtitle = if (activeNovels.size == 1) "Featured manuscript & quick statistics" else "${activeNovels.size} active novels",
                actionLabel = "Create Novel",
                onAction = onCreateNovelClick
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                activeNovels.take(4).forEach { novel ->
                    DashboardNovelCard(
                        novel = novel,
                        onClick = { onOpenNovel(novel.id) }
                    )
                }
            }
        }

        // 6. Backup Status Card
        item {
            StudioCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = if (driveConnected) EmeraldVerified else BorderMidnight,
                onClick = onOpenBackup
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = if (driveConnected) EmeraldVerified else RoyalGlow
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (driveConnected) "Google Drive & Cloud Sync Active" else "Local & Studio Cloud Ready",
                                style = MaterialTheme.typography.titleSmall,
                                color = WarmParchment
                            )
                            Text(
                                text = state.profile.lastBackupLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftSilver
                            )
                        }
                    }
                    Text("Manage", style = MaterialTheme.typography.labelLarge, color = RoyalGlow)
                }
            }
        }

        // 7. Recent Activity Feed
        item {
            SectionHeader(
                title = "Recent Activity",
                subtitle = "Latest chapters edited, created, and exported"
            )
            Spacer(Modifier.height(8.dp))
            StudioCard(modifier = Modifier.fillMaxWidth()) {
                if (state.activities.isEmpty()) {
                    Text("Start writing to log your studio activity.", color = SoftSilver)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.activities.take(6).forEach { act ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        Icons.Rounded.EditNote,
                                        contentDescription = null,
                                        tint = MutedViolet,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            act.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = WarmParchment,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${act.actionType} · ${act.wordsWritten} words",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SoftSilver
                                        )
                                    }
                                }
                                if (act.durationMinutes > 0) {
                                    StatusPill("${act.durationMinutes}m")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGoalsDialog) {
        var dailyInput by remember { mutableStateOf(state.profile.dailyWordGoal.toString()) }
        var weeklyInput by remember { mutableStateOf(state.profile.weeklyWordGoal.toString()) }
        AlertDialog(
            onDismissRequest = { showGoalsDialog = false },
            containerColor = AbyssalSlate,
            title = { Text("Writing Targets", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = dailyInput,
                        onValueChange = { dailyInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Daily Word Target") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = weeklyInput,
                        onValueChange = { weeklyInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Weekly Word Target") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateGoals(
                        dailyInput.toLongOrNull() ?: state.profile.dailyWordGoal,
                        weeklyInput.toLongOrNull() ?: state.profile.weeklyWordGoal
                    )
                    showGoalsDialog = false
                }) { Text("Save Targets") }
            },
            dismissButton = {
                TextButton(onClick = { showGoalsDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun QuickActionChip(label: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ElevatedIndigo,
        border = BorderStroke(1.dp, BorderMidnight),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = RoyalGlow, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = WarmParchment)
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    progress: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MidnightNavy)
            .border(1.dp, BorderMidnight.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = SoftSilver)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, color = WarmParchment)
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = accent,
            trackColor = ElevatedIndigo,
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(50))
        )
    }
}

@Composable
private fun DashboardNovelCard(novel: Novel, onClick: () -> Unit) {
    val dateStr = remember(novel.lastEditedEpochMs) {
        SimpleDateFormat("MMM d", Locale.US).format(Date(novel.lastEditedEpochMs))
    }
    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NovelCoverImage(
                coverKey = novel.coverKey,
                title = novel.title,
                modifier = Modifier
                    .width(66.dp)
                    .height(94.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        novel.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplaySerifFont),
                        color = WarmParchment,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    StatusPill(NovelStatus.fromRaw(novel.status).label)
                }
                if (novel.description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        novel.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftSilver,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "${novel.genre} · ${novel.totalWordCount} words · ${novel.chapterCount} ch",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalGlow
                    )
                    Text("Edited $dateStr", style = MaterialTheme.typography.labelSmall, color = SoftSilver)
                }
            }
        }
    }
}

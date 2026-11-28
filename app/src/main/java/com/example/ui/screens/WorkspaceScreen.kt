package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.CharacterProfile
import com.example.model.Novel
import com.example.model.QuickNote
import com.example.model.StoryPlanItem
import com.example.model.StoryPlanKind
import com.example.model.WorldCategory
import com.example.model.WorldEntry
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.AbyssalSlate
import com.example.ui.theme.BlackOrchid
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.DisplaySerifFont
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OrchidMist
import com.example.ui.theme.RoyalGlow
import com.example.ui.theme.RoyalSapphire
import com.example.ui.theme.SoftSilver
import com.example.ui.theme.WarmParchment

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkspaceScreen(
    novels: List<Novel>,
    characters: List<CharacterProfile>,
    worldEntries: List<WorldEntry>,
    storyPlans: List<StoryPlanItem>,
    quickNotes: List<QuickNote>,
    initialTab: Int = 0,
    onSaveCharacter: (CharacterProfile) -> Unit,
    onDeleteCharacter: (String) -> Unit,
    onSaveWorldEntry: (WorldEntry) -> Unit,
    onDeleteWorldEntry: (String) -> Unit,
    onSaveStoryPlan: (StoryPlanItem) -> Unit,
    onDeleteStoryPlan: (String) -> Unit,
    onSaveQuickNote: (QuickNote) -> Unit,
    onDeleteQuickNote: (String) -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var selectedNovelFilter by remember { mutableStateOf("All") }
    var selectedWorldCat by remember { mutableStateOf("All") }
    var selectedPlanKind by remember { mutableStateOf("All") }
    var showInboxOnly by remember { mutableStateOf(false) }

    var editingCharacter by remember { mutableStateOf<CharacterProfile?>(null) }
    var editingWorld by remember { mutableStateOf<WorldEntry?>(null) }
    var editingPlan by remember { mutableStateOf<StoryPlanItem?>(null) }
    var editingNote by remember { mutableStateOf<QuickNote?>(null) }

    val defaultNovelId = remember(novels, selectedNovelFilter) {
        if (selectedNovelFilter != "All") selectedNovelFilter else novels.firstOrNull()?.id.orEmpty()
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (selectedTab) {
                        0 -> editingCharacter = CharacterProfile(novelId = defaultNovelId)
                        1 -> editingWorld = WorldEntry(novelId = defaultNovelId)
                        2 -> editingPlan = StoryPlanItem(
                            novelId = defaultNovelId,
                            chronologyOrder = storyPlans.size.toLong() + 1L
                        )
                        else -> editingNote = QuickNote(inbox = true, linkedNovelId = defaultNovelId)
                    }
                },
                containerColor = RoyalSapphire,
                contentColor = WarmParchment,
                modifier = Modifier.testTag("workspace_fab_add")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create Workspace Entry")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(ObsidianVoid, MidnightNavy, ObsidianVoid)))
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                "Writing Workspace",
                style = MaterialTheme.typography.headlineLarge.copy(fontFamily = DisplaySerifFont),
                color = WarmParchment
            )
            Text(
                "Story Bible, Characters, Worldbuilding, Planning & Quick Notes",
                style = MaterialTheme.typography.bodySmall,
                color = SoftSilver
            )

            Spacer(Modifier.height(10.dp))
            if (novels.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedNovelFilter == "All",
                        onClick = { selectedNovelFilter = "All" },
                        label = { Text("All Novels") }
                    )
                    novels.filter { !it.archived }.forEach { n ->
                        FilterChip(
                            selected = selectedNovelFilter == n.id,
                            onClick = { selectedNovelFilter = n.id },
                            label = { Text(n.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            TabRow(selectedTabIndex = selectedTab, containerColor = AbyssalSlate, contentColor = WarmParchment) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Characters") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("World") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Planning") })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Notes") })
            }

            Spacer(Modifier.height(12.dp))

            when (selectedTab) {
                0 -> {
                    val list = characters.filter { selectedNovelFilter == "All" || it.novelId == selectedNovelFilter }
                    if (list.isEmpty()) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.People,
                            title = "No Characters Yet",
                            message = "Build deep character bibles with appearance, motivations, abilities, relationships, and arcs.",
                            actionLabel = "Add Character",
                            onAction = { editingCharacter = CharacterProfile(novelId = defaultNovelId) }
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 84.dp)) {
                            items(list, key = { it.id }) { char ->
                                StudioCard(modifier = Modifier.fillMaxWidth(), onClick = { editingCharacter = char }) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(50.dp)
                                                .clip(CircleShape)
                                                .background(BlackOrchid)
                                                .border(1.dp, RoyalSapphire, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (char.portraitUri.isNotBlank()) {
                                                AsyncImage(
                                                    model = char.portraitUri,
                                                    contentDescription = char.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Text(
                                                    char.name.take(1).uppercase(),
                                                    style = MaterialTheme.typography.titleLarge,
                                                    color = OrchidMist
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(char.name, style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplaySerifFont), color = WarmParchment)
                                            if (char.role.isNotBlank()) {
                                                Text(char.role, style = MaterialTheme.typography.labelSmall, color = RoyalGlow)
                                            }
                                            Text(
                                                char.motivations.ifBlank { char.personality.ifBlank { char.background } },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SoftSilver,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(onClick = { onDeleteCharacter(char.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete Character", tint = CrimsonEmber)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = selectedWorldCat == "All", onClick = { selectedWorldCat = "All" }, label = { Text("All Lore") })
                            WorldCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = selectedWorldCat == cat.name,
                                    onClick = { selectedWorldCat = cat.name },
                                    label = { Text(cat.label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        val list = worldEntries.filter {
                            (selectedNovelFilter == "All" || it.novelId == selectedNovelFilter) &&
                                (selectedWorldCat == "All" || it.category == selectedWorldCat)
                        }
                        if (list.isEmpty()) {
                            EmptyStatePanel(
                                icon = Icons.Rounded.Public,
                                title = "No Worldbuilding Entries",
                                message = "Document kingdoms, magic laws, factions, artifacts, and lore.",
                                actionLabel = "Add Lore Entry",
                                onAction = { editingWorld = WorldEntry(novelId = defaultNovelId) }
                            )
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 84.dp)) {
                                items(list, key = { it.id }) { entry ->
                                    StudioCard(modifier = Modifier.fillMaxWidth(), onClick = { editingWorld = entry }) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                StatusPill(WorldCategory.fromRaw(entry.category).label)
                                                Spacer(Modifier.height(6.dp))
                                                Text(entry.title, style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplaySerifFont), color = WarmParchment)
                                                Text(entry.summary.ifBlank { entry.details }, style = MaterialTheme.typography.bodySmall, color = SoftSilver, maxLines = 3)
                                            }
                                            IconButton(onClick = { onDeleteWorldEntry(entry.id) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete Lore Entry", tint = CrimsonEmber)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = selectedPlanKind == "All", onClick = { selectedPlanKind = "All" }, label = { Text("All") })
                            StoryPlanKind.entries.forEach { kind ->
                                FilterChip(
                                    selected = selectedPlanKind == kind.name,
                                    onClick = { selectedPlanKind = kind.name },
                                    label = { Text(kind.label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        val list = storyPlans.filter {
                            (selectedNovelFilter == "All" || it.novelId == selectedNovelFilter) &&
                                (selectedPlanKind == "All" || it.kind == selectedPlanKind)
                        }.sortedBy { it.chronologyOrder }
                        if (list.isEmpty()) {
                            EmptyStatePanel(
                                icon = Icons.Rounded.Timeline,
                                title = "No Story Plans Yet",
                                message = "Map your outline, timeline events, scene cards, character arcs, subplots, and research.",
                                actionLabel = "Add Plan Card",
                                onAction = { editingPlan = StoryPlanItem(novelId = defaultNovelId) }
                            )
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 84.dp)) {
                                items(list, key = { it.id }) { item ->
                                    StudioCard(modifier = Modifier.fillMaxWidth(), onClick = { editingPlan = item }) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    StatusPill(StoryPlanKind.fromRaw(item.kind).label)
                                                    if (item.eraOrTimestamp.isNotBlank()) StatusPill(item.eraOrTimestamp)
                                                }
                                                Spacer(Modifier.height(6.dp))
                                                Text(item.title, style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplaySerifFont), color = WarmParchment)
                                                Text(item.description, style = MaterialTheme.typography.bodySmall, color = SoftSilver, maxLines = 3)
                                            }
                                            IconButton(onClick = { onDeleteStoryPlan(item.id) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete Plan Item", tint = CrimsonEmber)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = !showInboxOnly, onClick = { showInboxOnly = false }, label = { Text("All Notes") })
                            FilterChip(selected = showInboxOnly, onClick = { showInboxOnly = true }, label = { Text("Quick Inbox") })
                        }
                        Spacer(Modifier.height(10.dp))
                        val list = quickNotes.filter {
                            (!showInboxOnly || it.inbox) &&
                                (selectedNovelFilter == "All" || it.linkedNovelId == selectedNovelFilter || it.linkedNovelId.isBlank())
                        }
                        if (list.isEmpty()) {
                            EmptyStatePanel(
                                icon = Icons.Rounded.NoteAlt,
                                title = "No Quick Notes",
                                message = "Capture stray dialogue, lore sparks, or revision reminders anytime.",
                                actionLabel = "Capture Note",
                                onAction = { editingNote = QuickNote(inbox = true, linkedNovelId = defaultNovelId) }
                            )
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 84.dp)) {
                                items(list, key = { it.id }) { note ->
                                    StudioCard(modifier = Modifier.fillMaxWidth(), onClick = { editingNote = note }) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                StatusPill(if (note.inbox) "Inbox" else note.linkedTargetLabel.ifBlank { "Linked Note" })
                                                Spacer(Modifier.height(6.dp))
                                                Text(note.title, style = MaterialTheme.typography.titleMedium, color = WarmParchment)
                                                Text(note.body, style = MaterialTheme.typography.bodySmall, color = SoftSilver, maxLines = 4)
                                            }
                                            Row {
                                                IconButton(onClick = { editingNote = note }) {
                                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit Note", tint = RoyalGlow)
                                                }
                                                IconButton(onClick = { onDeleteQuickNote(note.id) }) {
                                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete Note", tint = CrimsonEmber)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingCharacter?.let { char ->
        CharacterEditorDialog(
            initial = char,
            onDismiss = { editingCharacter = null },
            onSave = { updated -> onSaveCharacter(updated); editingCharacter = null }
        )
    }
    editingWorld?.let { entry ->
        WorldEditorDialog(
            initial = entry,
            onDismiss = { editingWorld = null },
            onSave = { updated -> onSaveWorldEntry(updated); editingWorld = null }
        )
    }
    editingPlan?.let { item ->
        StoryPlanEditorDialog(
            initial = item,
            onDismiss = { editingPlan = null },
            onSave = { updated -> onSaveStoryPlan(updated); editingPlan = null }
        )
    }
    editingNote?.let { note ->
        QuickNoteEditorDialog(
            initial = note,
            novels = novels,
            onDismiss = { editingNote = null },
            onSave = { updated -> onSaveQuickNote(updated); editingNote = null }
        )
    }
}

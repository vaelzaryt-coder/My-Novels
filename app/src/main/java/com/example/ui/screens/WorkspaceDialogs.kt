package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.CharacterProfile
import com.example.model.Novel
import com.example.model.QuickNote
import com.example.model.StoryPlanItem
import com.example.model.StoryPlanKind
import com.example.model.WorldCategory
import com.example.model.WorldEntry
import com.example.ui.theme.AbyssalSlate
import com.example.ui.theme.SoftSilver
import com.example.ui.theme.WarmParchment

@Composable
fun CharacterEditorDialog(
    initial: CharacterProfile,
    onDismiss: () -> Unit,
    onSave: (CharacterProfile) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var role by remember { mutableStateOf(initial.role) }
    var appearance by remember { mutableStateOf(initial.appearance) }
    var personality by remember { mutableStateOf(initial.personality) }
    var background by remember { mutableStateOf(initial.background) }
    var motivations by remember { mutableStateOf(initial.motivations) }
    var relationships by remember { mutableStateOf(initial.relationships) }
    var abilities by remember { mutableStateOf(initial.abilities) }
    var arc by remember { mutableStateOf(initial.characterArc) }
    var events by remember { mutableStateOf(initial.importantEvents) }
    var notes by remember { mutableStateOf(initial.personalNotes) }
    var portraitUri by remember { mutableStateOf(initial.portraitUri) }

    val portraitPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) portraitUri = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AbyssalSlate,
        title = { Text(if (initial.id.isBlank()) "Create Character" else "Edit Character Bible") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { portraitPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (portraitUri.isBlank()) "Choose Character Portrait" else "Portrait Selected (Tap to Change)")
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Role / Archetype") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = appearance, onValueChange = { appearance = it }, label = { Text("Appearance") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = personality, onValueChange = { personality = it }, label = { Text("Personality") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = background, onValueChange = { background = it }, label = { Text("Background") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = motivations, onValueChange = { motivations = it }, label = { Text("Motivations & Goals") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = relationships, onValueChange = { relationships = it }, label = { Text("Relationships") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = abilities, onValueChange = { abilities = it }, label = { Text("Abilities & Weaknesses") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = arc, onValueChange = { arc = it }, label = { Text("Character Arc") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = events, onValueChange = { events = it }, label = { Text("Important Events") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Personal Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    initial.copy(
                        name = name.ifBlank { "Unnamed Character" },
                        role = role,
                        appearance = appearance,
                        personality = personality,
                        background = background,
                        motivations = motivations,
                        relationships = relationships,
                        abilities = abilities,
                        characterArc = arc,
                        importantEvents = events,
                        personalNotes = notes,
                        portraitUri = portraitUri
                    )
                )
            }) { Text("Save Character") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorldEditorDialog(
    initial: WorldEntry,
    onDismiss: () -> Unit,
    onSave: (WorldEntry) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var category by remember { mutableStateOf(initial.category) }
    var summary by remember { mutableStateOf(initial.summary) }
    var details by remember { mutableStateOf(initial.details) }
    var linkedRefs by remember { mutableStateOf(initial.linkedEntityRefs.joinToString(", ")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AbyssalSlate,
        title = { Text(if (initial.id.isBlank()) "Create Lore Entry" else "Edit Worldbuilding") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Entry Title") }, modifier = Modifier.fillMaxWidth())
                Text("Category", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WorldCategory.entries.forEach { cat ->
                        FilterChip(selected = category == cat.name, onClick = { category = cat.name }, label = { Text(cat.label) })
                    }
                }
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Summary") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Canon Details & Rules") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = linkedRefs, onValueChange = { linkedRefs = it }, label = { Text("Linked Entities (comma separated)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    initial.copy(
                        title = title.ifBlank { "Untitled Lore" },
                        category = category,
                        summary = summary,
                        details = details,
                        linkedEntityRefs = linkedRefs.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    )
                )
            }) { Text("Save Lore") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoryPlanEditorDialog(
    initial: StoryPlanItem,
    onDismiss: () -> Unit,
    onSave: (StoryPlanItem) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var kind by remember { mutableStateOf(initial.kind) }
    var era by remember { mutableStateOf(initial.eraOrTimestamp) }
    var orderText by remember { mutableStateOf(initial.chronologyOrder.toString()) }
    var statusLabel by remember { mutableStateOf(initial.statusLabel) }
    var description by remember { mutableStateOf(initial.description) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AbyssalSlate,
        title = { Text(if (initial.id.isBlank()) "Create Story Plan Item" else "Edit Story Plan") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                Text("Planning Board Type", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StoryPlanKind.entries.forEach { k ->
                        FilterChip(selected = kind == k.name, onClick = { kind = k.name }, label = { Text(k.label) })
                    }
                }
                OutlinedTextField(value = era, onValueChange = { era = it }, label = { Text("Timeline Timestamp / Act") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = orderText, onValueChange = { orderText = it.filter { c -> c.isDigit() } }, label = { Text("Chronological Order #") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = statusLabel, onValueChange = { statusLabel = it }, label = { Text("Status") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Plot Beats / Notes") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    initial.copy(
                        title = title.ifBlank { "Plot Beat" },
                        kind = kind,
                        eraOrTimestamp = era,
                        chronologyOrder = orderText.toLongOrNull() ?: initial.chronologyOrder,
                        statusLabel = statusLabel,
                        description = description
                    )
                )
            }) { Text("Save Plan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickNoteEditorDialog(
    initial: QuickNote,
    novels: List<Novel>,
    onDismiss: () -> Unit,
    onSave: (QuickNote) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var body by remember { mutableStateOf(initial.body) }
    var inbox by remember { mutableStateOf(initial.inbox) }
    var linkedNovelId by remember { mutableStateOf(initial.linkedNovelId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AbyssalSlate,
        title = { Text(if (initial.id.isBlank()) "Quick Capture Note" else "Edit Note") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Idea, quote, or reminder...") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Keep in Unsorted Inbox", color = WarmParchment)
                    Switch(checked = inbox, onCheckedChange = { inbox = it })
                }
                if (novels.isNotEmpty()) {
                    Text("Assign to Novel", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        novels.forEach { n ->
                            FilterChip(
                                selected = linkedNovelId == n.id,
                                onClick = { linkedNovelId = n.id; inbox = false },
                                label = { Text(n.title) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val targetTitle = novels.firstOrNull { it.id == linkedNovelId }?.title.orEmpty()
                onSave(
                    initial.copy(
                        title = title.ifBlank { "Quick Note" },
                        body = body,
                        inbox = inbox,
                        linkedNovelId = linkedNovelId,
                        linkedTargetLabel = targetTitle.ifBlank { "Inbox" }
                    )
                )
            }) { Text("Save Note") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

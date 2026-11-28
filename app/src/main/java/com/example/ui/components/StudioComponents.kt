package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BackupRestoreConflict
import com.example.model.BackupScope
import com.example.model.Chapter
import com.example.model.ExportFormat
import com.example.model.ExportOptions
import com.example.model.Novel
import com.example.model.Volume
import com.example.ui.theme.AbyssalSlate
import com.example.ui.theme.BlackOrchid
import com.example.ui.theme.BorderMidnight
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.DisplaySerifFont
import com.example.ui.theme.ElevatedIndigo
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MutedViolet
import com.example.ui.theme.RoyalSapphire
import com.example.ui.theme.SoftSilver
import com.example.ui.theme.WarmParchment

@Composable
fun StudioCard(
    modifier: Modifier = Modifier,
    accentBorder: Color = BorderMidnight,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val baseModifier = modifier
        .clip(shape)
        .background(
            Brush.verticalGradient(
                colors = listOf(ElevatedIndigo.copy(alpha = 0.85f), AbyssalSlate.copy(alpha = 0.95f))
            )
        )
        .border(BorderStroke(1.dp, accentBorder.copy(alpha = 0.7f)), shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Column(
        modifier = baseModifier.padding(16.dp),
        content = content
    )
}

@Composable
fun NovelCoverImage(
    coverKey: String,
    title: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MidnightNavy)
            .border(1.dp, BorderMidnight, RoundedCornerShape(12.dp))
    ) {
        if (coverKey.startsWith("content://") || coverKey.startsWith("file://") || coverKey.startsWith("http")) {
            AsyncImage(
                model = coverKey,
                contentDescription = "Cover art for $title",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_tuo_cover),
                contentDescription = "Cover art for $title",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0x8805070D))
                    )
                )
        )
    }
}

@Composable
fun AuthorAvatarImage(
    avatarPreset: String,
    penName: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(1.5.dp, RoyalSapphire, CircleShape)
            .background(BlackOrchid)
    ) {
        if (avatarPreset.startsWith("content://") || avatarPreset.startsWith("file://")) {
            AsyncImage(
                model = avatarPreset,
                contentDescription = "Avatar for $penName",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_author_avatar),
                contentDescription = "Avatar for $penName",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    containerColor: Color = RoyalSapphire.copy(alpha = 0.22f),
    contentColor: Color = WarmParchment,
    borderColor: Color = RoyalSapphire.copy(alpha = 0.5f)
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = DisplaySerifFont),
                color = WarmParchment
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftSilver
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = MutedViolet.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(BlackOrchid),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = WarmParchment)
            Spacer(Modifier.height(4.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = SoftSilver)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalSapphire)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateNovelDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, subtitle: String, genre: String, description: String, targetWords: Long, template: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("Dark Fantasy") }
    var description by remember { mutableStateOf("") }
    var targetWordsText by remember { mutableStateOf("85000") }
    var template by remember { mutableStateOf("Blank Manuscript") }

    val templates = listOf("Blank Manuscript", "Three-Act Epic", "Mystery / Thriller")
    val genres = listOf("Dark Fantasy", "High Fantasy", "Sci-Fi", "Gothic", "Thriller", "Literary")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AbyssalSlate,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Book, contentDescription = null, tint = RoyalSapphire)
                Spacer(Modifier.width(8.dp))
                Text("Create New Novel", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Novel Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_novel_title_input")
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Subtitle (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Genre", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    genres.forEach { g ->
                        FilterChip(
                            selected = genre == g,
                            onClick = { genre = g },
                            label = { Text(g) }
                        )
                    }
                }
                Text("Starting Template", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    templates.forEach { t ->
                        FilterChip(
                            selected = template == t,
                            onClick = { template = t },
                            label = { Text(t) }
                        )
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Synopsis / Premise") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetWordsText,
                    onValueChange = { targetWordsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Target Word Count") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = targetWordsText.toLongOrNull() ?: 85000L
                    onCreate(title, subtitle, genre, description, target, template)
                },
                modifier = Modifier.testTag("confirm_create_novel_button")
            ) {
                Text("Create Novel")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun RestoreConflictDialog(
    conflict: BackupRestoreConflict,
    onKeepNewerLocal: () -> Unit,
    onOverwriteFromBackup: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AbyssalSlate,
        title = {
            Text("Manuscript Conflict Detected", color = CrimsonEmber, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "The backup '${conflict.sourceLabel}' is older than your local edits for:",
                    color = WarmParchment
                )
                conflict.newerLocalChapters.take(5).forEach { title ->
                    Text("• $title", color = SoftSilver, style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    "Local manuscripts are never overwritten silently. Choose how to proceed:",
                    color = SoftSilver,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            Button(onClick = onKeepNewerLocal) {
                Text("Preserve Newer Local")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                TextButton(onClick = onOverwriteFromBackup) {
                    Text("Use Backup", color = CrimsonEmber)
                }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExportManuscriptDialog(
    novel: Novel,
    volumes: List<Volume>,
    chapters: List<Chapter>,
    driveConnected: Boolean,
    onDismiss: () -> Unit,
    onExportDevice: (ExportOptions, List<Chapter>) -> Unit,
    onShareFile: (ExportOptions, List<Chapter>) -> Unit,
    onExportGoogleDocs: (ExportOptions, List<Chapter>, Boolean) -> Unit
) {
    var format by remember { mutableStateOf(ExportFormat.DOCX) }
    var scope by remember { mutableStateOf(BackupScope.NOVEL) }
    var selectedVolumeId by remember { mutableStateOf(volumes.firstOrNull()?.id.orEmpty()) }
    var selectedChapterIds by remember { mutableStateOf(chapters.map { it.id }.toSet()) }
    var includeTitlePage by remember { mutableStateOf(true) }
    var includeAuthorInfo by remember { mutableStateOf(true) }
    var includeToc by remember { mutableStateOf(true) }
    var includeNotes by remember { mutableStateOf(false) }
    var includeOutlines by remember { mutableStateOf(false) }
    var preserveFormatting by remember { mutableStateOf(true) }
    var combineGoogleDoc by remember { mutableStateOf(true) }

    val filteredChapters = remember(scope, selectedVolumeId, selectedChapterIds, chapters) {
        when (scope) {
            BackupScope.NOVEL, BackupScope.FULL_LIBRARY -> chapters
            BackupScope.VOLUME -> chapters.filter { it.volumeId == selectedVolumeId }
            BackupScope.CHAPTER -> chapters.filter { it.id in selectedChapterIds }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AbyssalSlate,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Export Manuscript", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close export dialog")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Format", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExportFormat.entries.forEach { fmt ->
                        FilterChip(
                            selected = format == fmt,
                            onClick = { format = fmt },
                            label = { Text(fmt.extension.uppercase()) }
                        )
                    }
                }

                Text("Scope", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        BackupScope.NOVEL to "Entire Novel",
                        BackupScope.VOLUME to "Volume",
                        BackupScope.CHAPTER to "Selected Chapters"
                    ).forEach { (s, label) ->
                        FilterChip(selected = scope == s, onClick = { scope = s }, label = { Text(label) })
                    }
                }

                if (scope == BackupScope.VOLUME && volumes.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        volumes.forEach { v ->
                            FilterChip(
                                selected = selectedVolumeId == v.id,
                                onClick = { selectedVolumeId = v.id },
                                label = { Text(v.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }

                if (scope == BackupScope.CHAPTER) {
                    chapters.forEach { ch ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedChapterIds = if (ch.id in selectedChapterIds) {
                                        selectedChapterIds - ch.id
                                    } else {
                                        selectedChapterIds + ch.id
                                    }
                                }
                        ) {
                            Checkbox(
                                checked = ch.id in selectedChapterIds,
                                onCheckedChange = { checked ->
                                    selectedChapterIds = if (checked) selectedChapterIds + ch.id else selectedChapterIds - ch.id
                                }
                            )
                            Text(ch.title, style = MaterialTheme.typography.bodySmall, color = WarmParchment)
                        }
                    }
                }

                Text(
                    "Manuscript Options (${filteredChapters.size} chapters · ${filteredChapters.sumOf { it.wordCount }} words)",
                    style = MaterialTheme.typography.labelMedium,
                    color = SoftSilver
                )
                OptionCheckRow("Include Title Page", includeTitlePage) { includeTitlePage = it }
                OptionCheckRow("Include Author Bio", includeAuthorInfo) { includeAuthorInfo = it }
                OptionCheckRow("Generate Table of Contents", includeToc) { includeToc = it }
                OptionCheckRow("Include Chapter Notes", includeNotes) { includeNotes = it }
                OptionCheckRow("Include Summaries / Outlines", includeOutlines) { includeOutlines = it }
                OptionCheckRow("Preserve Formatting Markup", preserveFormatting) { preserveFormatting = it }
                OptionCheckRow("Combine into One Google Doc", combineGoogleDoc) { combineGoogleDoc = it }
            }
        },
        confirmButton = {
            val opts = ExportOptions(
                format = format,
                scope = scope,
                includeTitlePage = includeTitlePage,
                includeAuthorInfo = includeAuthorInfo,
                includeTableOfContents = includeToc,
                includeChapterNotes = includeNotes,
                includeOutlines = includeOutlines,
                preserveFormatting = preserveFormatting,
                combineChaptersInGoogleDoc = combineGoogleDoc
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onShareFile(opts, filteredChapters) },
                        enabled = filteredChapters.isNotEmpty()
                    ) {
                        Text("Share")
                    }
                    Button(
                        onClick = { onExportDevice(opts, filteredChapters) },
                        enabled = filteredChapters.isNotEmpty()
                    ) {
                        Text("Save ${format.extension.uppercase()}")
                    }
                }
                if (driveConnected) {
                    OutlinedButton(
                        onClick = { onExportGoogleDocs(opts, filteredChapters, novel.googleDocId.isNotBlank()) },
                        enabled = filteredChapters.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (novel.googleDocId.isNotBlank()) "Update Google Doc" else "Export to Google Docs")
                    }
                }
            }
        }
    )
}

@Composable
private fun OptionCheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.bodySmall, color = WarmParchment)
    }
}

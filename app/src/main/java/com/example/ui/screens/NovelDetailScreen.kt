package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Chapter
import com.example.model.ChapterStatus
import com.example.model.ExportOptions
import com.example.model.Novel
import com.example.model.NovelStatus
import com.example.model.Volume
import com.example.model.countWords
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ExportManuscriptDialog
import com.example.ui.components.NovelCoverImage
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.AbyssalSlate
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.DisplaySerifFont
import com.example.ui.theme.ElevatedIndigo
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OrchidMist
import com.example.ui.theme.RoyalGlow
import com.example.ui.theme.RoyalSapphire
import com.example.ui.theme.SoftSilver
import com.example.ui.theme.WarmParchment

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NovelDetailScreen(
    novel: Novel?,
    volumes: List<Volume>,
    chapters: List<Chapter>,
    driveConnected: Boolean,
    onBack: () -> Unit,
    onOpenEditor: (novelId: String, chapterId: String) -> Unit,
    onSaveNovel: (Novel) -> Unit,
    onCreateChapter: (novelId: String, volumeId: String, title: String) -> Unit,
    onSaveChapterMeta: (Chapter) -> Unit,
    onDuplicateChapter: (Chapter) -> Unit,
    onReorderChapters: (novelId: String, orderedIds: List<String>) -> Unit,
    onMoveChapterToVolume: (Chapter, String) -> Unit,
    onDeleteChapter: (Chapter) -> Unit,
    onSaveVolume: (Volume) -> Unit,
    onDeleteVolume: (Volume) -> Unit,
    onExportToUri: (Uri, ExportOptions, List<Chapter>) -> Unit,
    onShareExport: (ExportOptions, List<Chapter>) -> Unit,
    onExportGoogleDocs: (ExportOptions, List<Chapter>, Boolean) -> Unit
) {
    if (novel == null) {
        EmptyStatePanel(
            icon = Icons.Rounded.MenuBook,
            title = "Novel Not Found",
            message = "This manuscript may have been deleted or moved.",
            actionLabel = "Back to Library",
            onAction = onBack
        )
        return
    }

    val context = LocalContext.current
    val novelVolumes = remember(volumes, novel.id) {
        volumes.filter { it.novelId == novel.id }.sortedBy { it.orderIndex }
    }
    val novelChapters = remember(chapters, novel.id) {
        chapters.filter { it.novelId == novel.id && !it.archived }.sortedBy { it.orderIndex }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditNovelDialog by remember { mutableStateOf(false) }
    var showNewChapterDialog by remember { mutableStateOf(false) }
    var editingVolume by remember { mutableStateOf<Volume?>(null) }
    var editingChapterMeta by remember { mutableStateOf<Chapter?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<Pair<ExportOptions, List<Chapter>>?>(null) }

    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onSaveNovel(novel.copy(coverKey = uri.toString()))
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val task = pendingExport
        pendingExport = null
        if (uri != null && task != null) {
            onExportToUri(uri, task.first, task.second)
        }
    }

    Scaffold(
        containerColor = ObsidianVoid,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MidnightNavy),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("novel_detail_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = WarmParchment)
                    }
                },
                title = {
                    Text(
                        novel.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplaySerifFont),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    IconButton(onClick = { showEditNovelDialog = true }, modifier = Modifier.testTag("edit_novel_button")) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Novel Details", tint = WarmParchment)
                    }
                    IconButton(onClick = { showExportDialog = true }, modifier = Modifier.testTag("novel_export_button")) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = "Export Manuscript", tint = RoyalGlow)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(ObsidianVoid, MidnightNavy, ObsidianVoid)))
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Cover Banner & Overview
            item {
                StudioCard(modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box {
                            NovelCoverImage(
                                coverKey = novel.coverKey,
                                title = novel.title,
                                modifier = Modifier.width(102.dp).height(148.dp)
                            )
                            IconButton(
                                onClick = {
                                    coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ObsidianVoid.copy(alpha = 0.85f))
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = "Change Cover Image", tint = WarmParchment, modifier = Modifier.size(16.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(NovelStatus.fromRaw(novel.status).label)
                                StatusPill(novel.genre)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                novel.title,
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = DisplaySerifFont),
                                color = WarmParchment
                            )
                            if (novel.subtitle.isNotBlank()) {
                                Text(novel.subtitle, style = MaterialTheme.typography.bodySmall, color = OrchidMist)
                            }
                            val liveNovelWordCount = remember(novelChapters) {
                                novelChapters.sumOf { countWords(it.content).toLong() }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "$liveNovelWordCount / ${novel.targetWordCount} words · ${novelChapters.size} chapters · ${novelVolumes.size} volumes",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGlow
                            )
                            Spacer(Modifier.height(8.dp))
                            val pct = (liveNovelWordCount.toFloat() / novel.targetWordCount.coerceAtLeast(1L)).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { pct },
                                color = RoyalSapphire,
                                trackColor = ElevatedIndigo,
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50))
                            )
                        }
                    }

                    if (novel.description.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(novel.description, style = MaterialTheme.typography.bodyMedium, color = SoftSilver)
                    }

                    if (novel.tags.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            novel.tags.forEach { tag -> StatusPill("#$tag") }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val targetChap = novelChapters.maxByOrNull { it.lastEditedEpochMs } ?: novelChapters.firstOrNull()
                                if (targetChap != null) {
                                    onOpenEditor(novel.id, targetChap.id)
                                } else {
                                    showNewChapterDialog = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalSapphire),
                            modifier = Modifier.weight(1f).height(46.dp).testTag("detail_write_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (novelChapters.isNotEmpty()) "Open Editor" else "Start Chapter I")
                        }
                        OutlinedButton(
                            onClick = { showNewChapterDialog = true },
                            border = BorderStroke(1.dp, RoyalSapphire.copy(alpha = 0.6f)),
                            modifier = Modifier.height(46.dp).testTag("add_chapter_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Chapter")
                        }
                    }
                }
            }

            // Tabs: Chapters | Volumes | Table of Contents
            item {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = AbyssalSlate,
                    contentColor = WarmParchment
                ) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Chapters (${novelChapters.size})") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Volumes (${novelVolumes.size})") })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Contents") })
                }
            }

            when (selectedTab) {
                0 -> {
                    if (novelChapters.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Rounded.MenuBook,
                                title = "No Chapters Yet",
                                message = "Create your first chapter to start drafting inside the editor.",
                                actionLabel = "Create Chapter",
                                onAction = { showNewChapterDialog = true }
                            )
                        }
                    } else {
                        itemsIndexed(novelChapters, key = { _, ch -> ch.id }) { index, chapter ->
                            val volTitle = novelVolumes.firstOrNull { it.id == chapter.volumeId }?.title ?: "Unassigned"
                            ChapterRowCard(
                                chapter = chapter,
                                volumeLabel = volTitle,
                                canMoveUp = index > 0,
                                canMoveDown = index < novelChapters.lastIndex,
                                onOpen = { onOpenEditor(novel.id, chapter.id) },
                                onMoveUp = {
                                    val mutable = novelChapters.map { it.id }.toMutableList()
                                    val tmp = mutable[index - 1]
                                    mutable[index - 1] = mutable[index]
                                    mutable[index] = tmp
                                    onReorderChapters(novel.id, mutable)
                                },
                                onMoveDown = {
                                    val mutable = novelChapters.map { it.id }.toMutableList()
                                    val tmp = mutable[index + 1]
                                    mutable[index + 1] = mutable[index]
                                    mutable[index] = tmp
                                    onReorderChapters(novel.id, mutable)
                                },
                                onEditMeta = { editingChapterMeta = chapter },
                                onDuplicate = { onDuplicateChapter(chapter) },
                                onDelete = { onDeleteChapter(chapter) }
                            )
                        }
                    }
                }

                1 -> {
                    item {
                        OutlinedButton(
                            onClick = {
                                editingVolume = Volume(
                                    novelId = novel.id,
                                    title = "Volume ${novelVolumes.size + 1}",
                                    orderIndex = novelVolumes.size.toLong()
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("create_volume_button")
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Create New Volume")
                        }
                    }
                    itemsIndexed(novelVolumes, key = { _, v -> v.id }) { _, vol ->
                        val volChaps = novelChapters.filter { it.volumeId == vol.id }
                        StudioCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(vol.title, style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplaySerifFont), color = WarmParchment)
                                    if (vol.summary.isNotBlank()) {
                                        Text(vol.summary, style = MaterialTheme.typography.bodySmall, color = SoftSilver)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    val volWordCount = volChaps.sumOf { countWords(it.content).toLong() }
                                    Text(
                                        "${volChaps.size} chapters · $volWordCount words",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoyalGlow
                                    )
                                }
                                IconButton(onClick = { editingVolume = vol }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit Volume", tint = WarmParchment)
                                }
                                IconButton(onClick = { onDeleteVolume(vol) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove Volume", tint = CrimsonEmber)
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        StudioCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Table of Contents", style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplaySerifFont), color = WarmParchment)
                            Spacer(Modifier.height(8.dp))
                            var lastVol = ""
                            novelChapters.forEachIndexed { idx, ch ->
                                if (ch.volumeId.isNotBlank() && ch.volumeId != lastVol) {
                                    lastVol = ch.volumeId
                                    val volName = novelVolumes.firstOrNull { it.id == ch.volumeId }?.title.orEmpty()
                                    if (volName.isNotBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(volName.uppercase(), style = MaterialTheme.typography.labelMedium, color = OrchidMist)
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenEditor(novel.id, ch.id) }
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val liveTocWords = countWords(ch.content)
                                    Text("${idx + 1}. ${ch.title}", style = MaterialTheme.typography.bodyMedium, color = WarmParchment)
                                    Text("$liveTocWords w", style = MaterialTheme.typography.labelSmall, color = RoyalGlow)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewChapterDialog) {
        var chapTitle by remember { mutableStateOf("Chapter ${novelChapters.size + 1}") }
        var selectedVolId by remember { mutableStateOf(novelVolumes.firstOrNull()?.id.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showNewChapterDialog = false },
            containerColor = AbyssalSlate,
            title = { Text("New Chapter") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = chapTitle,
                        onValueChange = { chapTitle = it },
                        label = { Text("Chapter Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (novelVolumes.isNotEmpty()) {
                        Text("Assign to Volume", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            novelVolumes.forEach { v ->
                                FilterChip(
                                    selected = selectedVolId == v.id,
                                    onClick = { selectedVolId = v.id },
                                    label = { Text(v.title) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateChapter(novel.id, selectedVolId, chapTitle)
                    showNewChapterDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewChapterDialog = false }) { Text("Cancel") } }
        )
    }

    editingVolume?.let { vol ->
        var vTitle by remember(vol) { mutableStateOf(vol.title) }
        var vSummary by remember(vol) { mutableStateOf(vol.summary) }
        AlertDialog(
            onDismissRequest = { editingVolume = null },
            containerColor = AbyssalSlate,
            title = { Text(if (vol.id.isBlank()) "Create Volume" else "Edit Volume") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = vTitle, onValueChange = { vTitle = it }, label = { Text("Volume Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = vSummary, onValueChange = { vSummary = it }, label = { Text("Volume Arc / Summary") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveVolume(vol.copy(title = vTitle.ifBlank { "Untitled Volume" }, summary = vSummary))
                    editingVolume = null
                }) { Text("Save Volume") }
            },
            dismissButton = { TextButton(onClick = { editingVolume = null }) { Text("Cancel") } }
        )
    }

    editingChapterMeta?.let { ch ->
        var cTitle by remember(ch) { mutableStateOf(ch.title) }
        var cSummary by remember(ch) { mutableStateOf(ch.summary) }
        var cNotes by remember(ch) { mutableStateOf(ch.notes) }
        var cStatus by remember(ch) { mutableStateOf(ch.status) }
        var cVolId by remember(ch) { mutableStateOf(ch.volumeId) }
        var cTarget by remember(ch) { mutableStateOf(ch.targetWordCount.toString()) }
        AlertDialog(
            onDismissRequest = { editingChapterMeta = null },
            containerColor = AbyssalSlate,
            title = { Text("Chapter Details") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = cTitle, onValueChange = { cTitle = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cSummary, onValueChange = { cSummary = it }, label = { Text("Synopsis") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cNotes, onValueChange = { cNotes = it }, label = { Text("Writer Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cTarget, onValueChange = { cTarget = it.filter { d -> d.isDigit() } }, label = { Text("Target Words") }, modifier = Modifier.fillMaxWidth())
                    Text("Status", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ChapterStatus.entries.forEach { st ->
                            FilterChip(selected = cStatus == st.name, onClick = { cStatus = st.name }, label = { Text(st.label) })
                        }
                    }
                    if (novelVolumes.isNotEmpty()) {
                        Text("Volume", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            novelVolumes.forEach { v ->
                                FilterChip(selected = cVolId == v.id, onClick = { cVolId = v.id }, label = { Text(v.title) })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val updated = ch.copy(
                        title = cTitle.ifBlank { ch.title },
                        summary = cSummary,
                        notes = cNotes,
                        status = cStatus,
                        targetWordCount = cTarget.toLongOrNull() ?: ch.targetWordCount
                    )
                    onSaveChapterMeta(updated)
                    if (cVolId != ch.volumeId) {
                        onMoveChapterToVolume(updated, cVolId)
                    }
                    editingChapterMeta = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingChapterMeta = null }) { Text("Cancel") } }
        )
    }

    if (showEditNovelDialog) {
        var nTitle by remember { mutableStateOf(novel.title) }
        var nSub by remember { mutableStateOf(novel.subtitle) }
        var nGenre by remember { mutableStateOf(novel.genre) }
        var nDesc by remember { mutableStateOf(novel.description) }
        var nCol by remember { mutableStateOf(novel.collectionName) }
        var nStatus by remember { mutableStateOf(novel.status) }
        var nTarget by remember { mutableStateOf(novel.targetWordCount.toString()) }
        var nTags by remember { mutableStateOf(novel.tags.joinToString(", ")) }
        AlertDialog(
            onDismissRequest = { showEditNovelDialog = false },
            containerColor = AbyssalSlate,
            title = { Text("Edit Novel Metadata") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = nTitle, onValueChange = { nTitle = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nSub, onValueChange = { nSub = it }, label = { Text("Subtitle") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nGenre, onValueChange = { nGenre = it }, label = { Text("Genre") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nCol, onValueChange = { nCol = it }, label = { Text("Series / Collection") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nDesc, onValueChange = { nDesc = it }, label = { Text("Description") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nTarget, onValueChange = { nTarget = it.filter { c -> c.isDigit() } }, label = { Text("Target Words") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nTags, onValueChange = { nTags = it }, label = { Text("Tags (comma separated)") }, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NovelStatus.entries.forEach { st ->
                            FilterChip(selected = nStatus == st.name, onClick = { nStatus = st.name }, label = { Text(st.label) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveNovel(
                        novel.copy(
                            title = nTitle.ifBlank { novel.title },
                            subtitle = nSub,
                            genre = nGenre,
                            collectionName = nCol,
                            description = nDesc,
                            status = nStatus,
                            targetWordCount = nTarget.toLongOrNull() ?: novel.targetWordCount,
                            tags = nTags.split(",").map { it.trim() }.filter { it.isNotBlank() }
                        )
                    )
                    showEditNovelDialog = false
                }) { Text("Save Novel") }
            },
            dismissButton = { TextButton(onClick = { showEditNovelDialog = false }) { Text("Cancel") } }
        )
    }

    if (showExportDialog) {
        ExportManuscriptDialog(
            novel = novel,
            volumes = novelVolumes,
            chapters = novelChapters,
            driveConnected = driveConnected,
            onDismiss = { showExportDialog = false },
            onExportDevice = { opts, selectedChapters ->
                showExportDialog = false
                pendingExport = opts to selectedChapters
                val safeName = novel.title.replace(Regex("[^a-zA-Z0-9]+"), "_").ifBlank { "manuscript" }
                exportLauncher.launch("$safeName.${opts.format.extension}")
            },
            onShareFile = { opts, selectedChapters ->
                showExportDialog = false
                onShareExport(opts, selectedChapters)
            },
            onExportGoogleDocs = { opts, selectedChapters, updateExisting ->
                showExportDialog = false
                onExportGoogleDocs(opts, selectedChapters, updateExisting)
            }
        )
    }
}

@Composable
private fun ChapterRowCard(
    chapter: Chapter,
    volumeLabel: String,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpen: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEditMeta: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    val liveWordCount = remember(chapter.content) { countWords(chapter.content) }
    val chapterProgress = (liveWordCount.toFloat() / chapter.targetWordCount.coerceAtLeast(1L)).coerceIn(0f, 1f)

    StudioCard(modifier = Modifier.fillMaxWidth(), onClick = onOpen) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(ChapterStatus.fromRaw(chapter.status).label)
                    Text(volumeLabel, style = MaterialTheme.typography.labelSmall, color = OrchidMist)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    chapter.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplaySerifFont),
                    color = WarmParchment
                )
                if (chapter.summary.isNotBlank()) {
                    Text(
                        chapter.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftSilver,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "$liveWordCount / ${chapter.targetWordCount} words · ${chapter.content.length} chars",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalGlow,
                    modifier = Modifier.testTag("chapter_word_count_${chapter.id}")
                )
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { chapterProgress },
                    color = RoyalSapphire,
                    trackColor = ElevatedIndigo,
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50))
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (canMoveUp) {
                    IconButton(onClick = onMoveUp) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Chapter Up", tint = SoftSilver)
                    }
                }
                if (canMoveDown) {
                    IconButton(onClick = onMoveDown) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Chapter Down", tint = SoftSilver)
                    }
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Chapter Options", tint = SoftSilver)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Edit Details & Volume") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = { menuOpen = false; onEditMeta() }
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate Chapter") },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                            onClick = { menuOpen = false; onDuplicate() }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Chapter", color = CrimsonEmber) },
                            leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = CrimsonEmber) },
                            onClick = { menuOpen = false; onDelete() }
                        )
                    }
                }
            }
        }
    }
}

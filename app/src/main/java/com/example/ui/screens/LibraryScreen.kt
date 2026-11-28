package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Novel
import com.example.model.NovelStatus
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.NovelCoverImage
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.DisplaySerifFont
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoyalGlow
import com.example.ui.theme.RoyalSapphire
import com.example.ui.theme.SoftSilver
import com.example.ui.theme.WarmParchment

private enum class LibrarySort(val label: String) {
    LAST_EDITED("Last Edited"),
    TITLE("Title A–Z"),
    WORD_COUNT("Word Count"),
    CREATED("Collection")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    novels: List<Novel>,
    onOpenNovel: (String) -> Unit,
    onCreateNovel: () -> Unit,
    onImportManuscript: () -> Unit,
    onToggleFavorite: (Novel) -> Unit,
    onToggleArchive: (Novel) -> Unit,
    onDuplicateNovel: (Novel) -> Unit,
    onDeleteNovel: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var isGridView by remember { mutableStateOf(false) }
    var sortBy by remember { mutableStateOf(LibrarySort.LAST_EDITED) }
    var statusFilter by remember { mutableStateOf<String>("All") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showArchived by remember { mutableStateOf(false) }
    var selectedCollection by remember { mutableStateOf("All") }

    val collections = remember(novels) {
        listOf("All") + novels.mapNotNull { it.collectionName.takeIf { c -> c.isNotBlank() } }.distinct()
    }

    val filtered = remember(novels, query, sortBy, statusFilter, favoritesOnly, showArchived, selectedCollection) {
        novels.filter { n ->
            val matchesArchive = if (showArchived) n.archived else !n.archived
            val matchesQuery = query.isBlank() ||
                n.title.contains(query, ignoreCase = true) ||
                n.description.contains(query, ignoreCase = true) ||
                n.genre.contains(query, ignoreCase = true)
            val matchesStatus = statusFilter == "All" || n.status == statusFilter
            val matchesFav = !favoritesOnly || n.favorite
            val matchesCollection = selectedCollection == "All" || n.collectionName == selectedCollection
            matchesArchive && matchesQuery && matchesStatus && matchesFav && matchesCollection
        }.let { list ->
            when (sortBy) {
                LibrarySort.LAST_EDITED -> list.sortedByDescending { it.lastEditedEpochMs }
                LibrarySort.TITLE -> list.sortedBy { it.title.lowercase() }
                LibrarySort.WORD_COUNT -> list.sortedByDescending { it.totalWordCount }
                LibrarySort.CREATED -> list.sortedBy { it.collectionName }
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateNovel,
                containerColor = RoyalSapphire,
                contentColor = WarmParchment,
                modifier = Modifier.testTag("library_fab_create")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create New Novel")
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Novel Library",
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = DisplaySerifFont),
                        color = WarmParchment
                    )
                    Text(
                        "${filtered.size} ${if (showArchived) "archived" else "active"} manuscripts",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftSilver
                    )
                }
                Row {
                    OutlinedButton(onClick = onImportManuscript) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import")
                    }
                    IconButton(onClick = { isGridView = !isGridView }) {
                        Icon(
                            if (isGridView) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                            contentDescription = "Toggle grid or list view",
                            tint = WarmParchment
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search novels by title, genre, or premise...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("library_search_input")
            )

            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = favoritesOnly,
                    onClick = { favoritesOnly = !favoritesOnly },
                    label = { Text("Favorites") }
                )
                FilterChip(
                    selected = showArchived,
                    onClick = { showArchived = !showArchived },
                    label = { Text("Archived") }
                )
                LibrarySort.entries.forEach { s ->
                    FilterChip(
                        selected = sortBy == s,
                        onClick = { sortBy = s },
                        label = { Text(s.label) }
                    )
                }
            }

            if (collections.size > 2) {
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    collections.forEach { col ->
                        FilterChip(
                            selected = selectedCollection == col,
                            onClick = { selectedCollection = col },
                            label = { Text(col) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = statusFilter == "All", onClick = { statusFilter = "All" }, label = { Text("All Status") })
                NovelStatus.entries.forEach { st ->
                    FilterChip(
                        selected = statusFilter == st.name,
                        onClick = { statusFilter = st.name },
                        label = { Text(st.label) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            if (filtered.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Rounded.Book,
                    title = "No matching novels",
                    message = "Adjust your filters, create a fresh novel from a template, or import an existing manuscript.",
                    actionLabel = "Create New Novel",
                    onAction = onCreateNovel
                )
            } else if (isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(filtered, key = { it.id }) { novel ->
                        LibraryGridItem(
                            novel = novel,
                            onClick = { onOpenNovel(novel.id) },
                            onToggleFavorite = { onToggleFavorite(novel) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(filtered, key = { it.id }) { novel ->
                        LibraryListItem(
                            novel = novel,
                            onOpen = { onOpenNovel(novel.id) },
                            onToggleFavorite = { onToggleFavorite(novel) },
                            onDuplicate = { onDuplicateNovel(novel) },
                            onToggleArchive = { onToggleArchive(novel) },
                            onDelete = { onDeleteNovel(novel.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryGridItem(
    novel: Novel,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    StudioCard(onClick = onClick) {
        NovelCoverImage(
            coverKey = novel.coverKey,
            title = novel.title,
            modifier = Modifier
                .fillMaxWidth()
                .height(165.dp)
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                novel.title,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplaySerifFont),
                color = WarmParchment,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onToggleFavorite, modifier = Modifier.size(32.dp)) {
                Icon(
                    if (novel.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite novel",
                    tint = if (novel.favorite) CrimsonEmber else SoftSilver,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            "${novel.totalWordCount} words · ${novel.chapterCount} ch",
            style = MaterialTheme.typography.labelSmall,
            color = RoyalGlow
        )
    }
}

@Composable
private fun LibraryListItem(
    novel: Novel,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDuplicate: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    StudioCard(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NovelCoverImage(
                coverKey = novel.coverKey,
                title = novel.title,
                modifier = Modifier.width(68.dp).height(98.dp)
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
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            if (novel.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite novel",
                            tint = if (novel.favorite) CrimsonEmber else SoftSilver
                        )
                    }
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Novel actions", tint = SoftSilver)
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("Duplicate") },
                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                onClick = { menuExpanded = false; onDuplicate() }
                            )
                            DropdownMenuItem(
                                text = { Text(if (novel.archived) "Restore" else "Archive") },
                                leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                                onClick = { menuExpanded = false; onToggleArchive() }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete", color = CrimsonEmber) },
                                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = CrimsonEmber) },
                                onClick = { menuExpanded = false; onDelete() }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(NovelStatus.fromRaw(novel.status).label)
                    StatusPill(novel.genre)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    novel.description.ifBlank { "No synopsis added yet." },
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftSilver,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "${novel.totalWordCount} / ${novel.targetWordCount} words · ${novel.chapterCount} chapters · ${novel.volumeCount} volumes",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalGlow
                )
            }
        }
    }
}

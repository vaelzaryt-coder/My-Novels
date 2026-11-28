package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.SearchHit
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.DisplaySerifFont
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoyalGlow
import com.example.ui.theme.SoftSilver
import com.example.ui.theme.WarmParchment

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    recentSearches: List<String>,
    onBack: () -> Unit,
    onExecuteSearch: (query: String, category: String) -> List<SearchHit>,
    onRecordQuery: (String) -> Unit,
    onNavigateHit: (SearchHit) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    val categories = listOf("All", "Novels", "Chapters", "Characters", "World", "Notes")
    val hits = remember(query, category) { onExecuteSearch(query, category) }

    Scaffold(
        containerColor = ObsidianVoid,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MidnightNavy),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = WarmParchment)
                    }
                },
                title = {
                    Text("Global Studio Search", style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplaySerifFont))
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(ObsidianVoid, MidnightNavy, ObsidianVoid)))
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search across novels, chapters, characters, lore, and notes...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("global_search_input")
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }

            if (query.isBlank() && recentSearches.isNotEmpty()) {
                Text("Recent Searches", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    recentSearches.forEach { prev ->
                        FilterChip(
                            selected = false,
                            onClick = { query = prev },
                            label = { Text(prev) }
                        )
                    }
                }
            }

            if (query.isNotBlank() && hits.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Rounded.Search,
                    title = "No Matches Found",
                    message = "Try another keyword or switch category filters."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(hits, key = { "${it.category}_${it.id}" }) { hit ->
                        StudioCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                onRecordQuery(query)
                                onNavigateHit(hit)
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    hit.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplaySerifFont),
                                    color = WarmParchment,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(hit.category)
                            }
                            Text(hit.subtitle, style = MaterialTheme.typography.labelSmall, color = RoyalGlow)
                            if (hit.snippet.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    hit.snippet,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftSilver,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

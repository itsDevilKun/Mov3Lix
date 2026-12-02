package com.mov3lix.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.mov3lix.app.AppContainer
import com.mov3lix.app.ui.components.EmptyStateView
import com.mov3lix.app.ui.components.MediaPosterCard
import com.mov3lix.sdk.CatalogItem
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    container: AppContainer,
    onOpenDetails: (providerId: String, mediaId: String) -> Unit
) {
    val activeProviders by container.extensionManager.activeProviders.collectAsState()
    val keyboard = LocalSoftwareKeyboardController.current

    var query by remember { mutableStateOf("") }
    var selectedProviderId by remember { mutableStateOf<String?>(null) }
    var isSearching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<CatalogItem>>(emptyList()) }

    LaunchedEffect(query, selectedProviderId, activeProviders) {
        val trimmed = query.trim()
        if (trimmed.isEmpty() || activeProviders.isEmpty()) {
            results = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        delay(280)
        isSearching = true
        val targets = if (selectedProviderId != null) {
            activeProviders.filter { it.id == selectedProviderId }
        } else {
            activeProviders
        }
        results = coroutineScope {
            targets.map { provider ->
                async {
                    runCatching { provider.search(trimmed, page = 1) }.getOrDefault(emptyList())
                }
            }.awaitAll().flatten()
        }
        isSearching = false
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Search", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search movies, series across extensions...") },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            if (activeProviders.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedProviderId == null,
                            onClick = { selectedProviderId = null },
                            label = { Text("All") }
                        )
                    }
                    items(activeProviders, key = { it.id }) { provider ->
                        FilterChip(
                            selected = selectedProviderId == provider.id,
                            onClick = { selectedProviderId = provider.id },
                            label = { Text(provider.name) }
                        )
                    }
                }
            }

            when {
                activeProviders.isEmpty() -> {
                    EmptyStateView(
                        icon = Icons.Rounded.Search,
                        title = "No Extensions Enabled",
                        subtitle = "Enable at least one extension in the Extensions tab to search catalogs."
                    )
                }
                query.isBlank() -> {
                    EmptyStateView(
                        icon = Icons.Rounded.Search,
                        title = "Search Across Providers",
                        subtitle = "Type a title, genre, or keyword to query ${activeProviders.size} active extension(s)."
                    )
                }
                isSearching -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                results.isEmpty() -> {
                    EmptyStateView(
                        icon = Icons.Rounded.Search,
                        title = "No Results",
                        subtitle = "Nothing matched \"$query\"."
                    )
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 112.dp),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(results, key = { "${it.providerId}_${it.id}" }) { item ->
                            MediaPosterCard(
                                item = item,
                                onClick = { onOpenDetails(item.providerId, item.id) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

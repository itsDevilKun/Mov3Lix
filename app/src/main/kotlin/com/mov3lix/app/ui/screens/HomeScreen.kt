package com.mov3lix.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mov3lix.app.AppContainer
import com.mov3lix.app.ui.components.ContinueWatchingCard
import com.mov3lix.app.ui.components.EmptyStateView
import com.mov3lix.app.ui.components.MediaPosterCard
import com.mov3lix.sdk.HomeSection
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

private data class ProviderSections(
    val providerName: String,
    val sections: List<HomeSection>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    container: AppContainer,
    onOpenDetails: (providerId: String, mediaId: String) -> Unit,
    onOpenExtensions: () -> Unit
) {
    val activeProviders by container.extensionManager.activeProviders.collectAsState()
    val history by container.database.watchHistoryDao().observeAll().collectAsState(initial = emptyList())

    var selectedProviderId by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var sectionsList by remember { mutableStateOf<List<ProviderSections>>(emptyList()) }
    var refreshTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(activeProviders, selectedProviderId, refreshTick) {
        if (activeProviders.isEmpty()) {
            sectionsList = emptyList()
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        errorMessage = null
        val targets = if (selectedProviderId != null) {
            activeProviders.filter { it.id == selectedProviderId }
        } else {
            activeProviders
        }
        val effectiveTargets = targets.ifEmpty { activeProviders }
        val loaded = coroutineScope {
            effectiveTargets.map { provider ->
                async {
                    runCatching {
                        ProviderSections(
                            providerName = provider.name,
                            sections = provider.getHomeSections(page = 1)
                        )
                    }.getOrElse { err ->
                        errorMessage = err.message
                        ProviderSections(provider.name, emptyList())
                    }
                }
            }.awaitAll()
        }
        sectionsList = loaded.filter { it.sections.isNotEmpty() }
        isLoading = false
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Mov3Lix",
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = { refreshTick++ }) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh catalogs"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (activeProviders.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Extension,
                title = "No Active Extensions",
                subtitle = "Enable a built-in extension, sideload a plugin APK, or add an extension repository to start streaming.",
                actionLabel = "Open Extensions",
                onAction = onOpenExtensions,
                modifier = Modifier.padding(innerPadding)
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (activeProviders.size > 1) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedProviderId == null,
                                onClick = { selectedProviderId = null },
                                label = { Text("All Providers") }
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
            }

            if (history.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        Text(
                            text = "Continue Watching",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(history.take(10), key = { it.key }) { entry ->
                                ContinueWatchingCard(
                                    entry = entry,
                                    onClick = { onOpenDetails(entry.providerId, entry.mediaId) }
                                )
                            }
                        }
                    }
                }
            }

            if (isLoading && sectionsList.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            errorMessage?.let { err ->
                item {
                    Text(
                        text = "Provider notice: $err",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            sectionsList.forEach { group ->
                group.sections.forEach { section ->
                    item(key = "${group.providerName}_${section.id}") {
                        Column(modifier = Modifier.padding(top = 16.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = section.title,
                                    style = MaterialTheme.typography.titleLarge
                                )
                                if (activeProviders.size > 1) {
                                    Text(
                                        text = group.providerName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(section.items, key = { "${it.providerId}_${it.id}" }) { item ->
                                    MediaPosterCard(
                                        item = item,
                                        onClick = { onOpenDetails(item.providerId, item.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.mov3lix.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.mov3lix.app.AppContainer
import com.mov3lix.app.ui.components.ContinueWatchingCard
import com.mov3lix.app.ui.components.EmptyStateView
import com.mov3lix.app.ui.components.MediaPosterCard
import com.mov3lix.app.ui.theme.liquidGlass
import com.mov3lix.sdk.CatalogItem
import com.mov3lix.sdk.HomeSection
import com.mov3lix.sdk.MediaType
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.util.Locale

private data class ProviderSections(
    val providerName: String,
    val sections: List<HomeSection>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    container: AppContainer,
    onOpenDetails: (providerId: String, mediaId: String) -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val activeProviders by container.extensionManager.activeProviders.collectAsState()
    val history by container.database.watchHistoryDao().observeAll().collectAsState(initial = emptyList())

    var selectedProviderId by remember { mutableStateOf<String?>(null) }
    var selectedTypeFilter by remember { mutableStateOf<MediaType?>(null) }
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

    val filteredGroups = remember(sectionsList, selectedTypeFilter) {
        if (selectedTypeFilter == null) {
            sectionsList
        } else {
            sectionsList.mapNotNull { group ->
                val secs = group.sections.mapNotNull { sec ->
                    val items = sec.items.filter { it.type == selectedTypeFilter }
                    if (items.isEmpty()) null else sec.copy(items = items)
                }
                if (secs.isEmpty()) null else group.copy(sections = secs)
            }
        }
    }

    val featuredItem = remember(filteredGroups) {
        filteredGroups.firstOrNull()?.sections?.firstOrNull()?.items?.firstOrNull()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Mov3Lix",
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                actions = {
                    IconButton(onClick = { refreshTick++ }) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh catalogs"
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings"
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
                subtitle = "Enable a built-in extension, sideload a .cs3 / .apk plugin, or add an extension repository to start streaming.",
                actionLabel = "Open Extensions",
                onAction = onOpenExtensions,
                modifier = Modifier.padding(innerPadding)
            )
            return@Scaffold
        }

        PullToRefreshBox(
            isRefreshing = isLoading && sectionsList.isNotEmpty(),
            onRefresh = { refreshTick++ },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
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

                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedTypeFilter == null,
                                onClick = { selectedTypeFilter = null },
                                label = { Text("All") }
                            )
                        }
                        listOf(
                            MediaType.MOVIE to "Movies",
                            MediaType.SERIES to "Series",
                            MediaType.ANIME to "Anime"
                        ).forEach { (type, label) ->
                            item {
                                FilterChip(
                                    selected = selectedTypeFilter == type,
                                    onClick = {
                                        selectedTypeFilter = if (selectedTypeFilter == type) null else type
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }

                featuredItem?.let { hero ->
                    item(key = "hero_${hero.providerId}_${hero.id}") {
                        FeaturedHeroBanner(
                            item = hero,
                            onClick = { onOpenDetails(hero.providerId, hero.id) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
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

                filteredGroups.forEach { group ->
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
}

@Composable
private fun FeaturedHeroBanner(
    item: CatalogItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .liquidGlass(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
    ) {
        val image = item.backdropUrl ?: item.posterUrl
        if (!image.isNullOrBlank()) {
            AsyncImage(
                model = image,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.85f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
                ) {
                    Text(
                        text = item.type.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                item.year?.let {
                    Text(
                        text = "$it",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                item.rating?.let { r ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = Color(0xFFFFCA28),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", r),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Button(
                    onClick = onClick,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Watch")
                }
            }
        }
    }
}

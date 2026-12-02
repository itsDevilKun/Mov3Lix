package com.mov3lix.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.mov3lix.app.AppContainer
import com.mov3lix.app.PendingPlayback
import com.mov3lix.app.data.local.WatchHistoryEntity
import com.mov3lix.app.data.local.WatchlistEntity
import com.mov3lix.app.ui.components.MediaPosterCard
import com.mov3lix.app.ui.components.formatDurationMs
import com.mov3lix.sdk.Episode
import com.mov3lix.sdk.MediaDetails
import com.mov3lix.sdk.MediaType
import com.mov3lix.sdk.VideoSource
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailsScreen(
    container: AppContainer,
    providerId: String,
    mediaId: String,
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onOpenDetails: (providerId: String, mediaId: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val entityKey = "$providerId::$mediaId"

    val isBookmarked by container.database.watchlistDao()
        .observeIsInWatchlist(entityKey)
        .collectAsState(initial = false)

    var details by remember { mutableStateOf<MediaDetails?>(null) }
    var historyEntry by remember { mutableStateOf<WatchHistoryEntity?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectedSeason by remember { mutableIntStateOf(1) }
    var reverseEpisodes by remember { mutableStateOf(false) }

    var isFetchingSources by remember { mutableStateOf(false) }
    var sourceSheetSources by remember { mutableStateOf<List<VideoSource>?>(null) }
    var pendingEpisode by remember { mutableStateOf<Episode?>(null) }

    LaunchedEffect(providerId, mediaId) {
        isLoading = true
        errorMessage = null
        historyEntry = container.database.watchHistoryDao().getByKey(entityKey)
        val provider = container.extensionManager.getProvider(providerId)
        if (provider == null) {
            errorMessage = "Extension \"$providerId\" is disabled or missing."
            isLoading = false
            return@LaunchedEffect
        }
        runCatching { provider.getDetails(mediaId) }
            .onSuccess { loaded ->
                details = loaded
                val firstSeason = loaded.episodes.minOfOrNull { it.season } ?: 1
                selectedSeason = historyEntry?.season ?: firstSeason
            }
            .onFailure { err ->
                errorMessage = err.message ?: "Failed to load details"
            }
        isLoading = false
    }

    fun launchPlayer(
        currentDetails: MediaDetails,
        episode: Episode?,
        sources: List<VideoSource>,
        sourceIndex: Int
    ) {
        val resumeMs = if (historyEntry != null && historyEntry?.episodeId == episode?.id) {
            historyEntry?.positionMs ?: 0L
        } else {
            0L
        }
        val epQueue = currentDetails.episodes
        val epIndex = if (episode != null) epQueue.indexOfFirst { it.id == episode.id } else -1
        container.pendingPlayback = PendingPlayback(
            providerId = providerId,
            mediaId = mediaId,
            title = currentDetails.title,
            posterUrl = currentDetails.posterUrl,
            backdropUrl = currentDetails.backdropUrl,
            mediaType = currentDetails.type.name,
            episodeId = episode?.id,
            episodeTitle = episode?.title,
            season = episode?.season,
            episodeNumber = episode?.episodeNumber,
            sources = sources,
            initialSourceIndex = sourceIndex,
            startPositionMs = resumeMs,
            episodeQueue = epQueue,
            currentEpisodeIndex = epIndex
        )
        sourceSheetSources = null
        onPlay()
    }

    fun requestPlay(currentDetails: MediaDetails, episode: Episode?) {
        val provider = container.extensionManager.getProvider(providerId) ?: return
        scope.launch {
            isFetchingSources = true
            runCatching { provider.getSources(mediaId, episode?.id) }
                .onSuccess { sources ->
                    when {
                        sources.isEmpty() -> {
                            snackbarHostState.showSnackbar("No playable streams returned by provider.")
                        }
                        sources.size == 1 -> {
                            launchPlayer(currentDetails, episode, sources, 0)
                        }
                        else -> {
                            pendingEpisode = episode
                            sourceSheetSources = sources
                        }
                    }
                }
                .onFailure { err ->
                    snackbarHostState.showSnackbar("Stream error: ${err.message}")
                }
            isFetchingSources = false
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = details?.title ?: "",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    details?.let { current ->
                        IconButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, current.title)
                                    putExtra(Intent.EXTRA_TEXT, "${current.title}\n$mediaId")
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share"))
                            }
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                )
            )
        }
    ) { innerPadding ->
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            errorMessage != null || details == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = errorMessage ?: "Unable to load media details.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            else -> {
                val item = details!!
                val seasons = item.episodes.map { it.season }.distinct().sorted()
                val visibleEpisodes = item.episodes
                    .filter { it.season == selectedSeason }
                    .let { if (reverseEpisodes) it.reversed() else it }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    // Hero backdrop & header
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp)
                        ) {
                            val bannerUrl = item.backdropUrl ?: item.posterUrl
                            if (!bannerUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = bannerUrl,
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
                                                MaterialTheme.colorScheme.surface
                                            )
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(16.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                if (!item.posterUrl.isNullOrBlank()) {
                                    Card(
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .width(96.dp)
                                            .height(144.dp)
                                    ) {
                                        AsyncImage(
                                            model = item.posterUrl,
                                            contentDescription = item.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.headlineMedium
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        item.year?.let {
                                            Text(
                                                text = "$it",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        item.runtimeMinutes?.let {
                                            Text(
                                                text = "${it}m",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        item.rating?.let { r ->
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Star,
                                                    contentDescription = null,
                                                    tint = Color(0xFFFFCA28),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text(
                                                    text = String.format(Locale.US, "%.1f", r),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Play + Watchlist action bar
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val targetEpisode = if (item.type == MediaType.SERIES || item.episodes.isNotEmpty()) {
                                val matchingHistoryEp = historyEntry?.episodeId?.let { epId ->
                                    item.episodes.firstOrNull { it.id == epId }
                                }
                                matchingHistoryEp ?: item.episodes.firstOrNull()
                            } else {
                                null
                            }

                            val playLabel = when {
                                isFetchingSources -> "Loading Streams..."
                                historyEntry != null && historyEntry!!.positionMs > 5000L -> {
                                    if (targetEpisode != null) {
                                        "Resume S${targetEpisode.season}E${targetEpisode.episodeNumber}"
                                    } else {
                                        "Resume (${formatDurationMs(historyEntry!!.positionMs)})"
                                    }
                                }
                                targetEpisode != null -> "Play S${targetEpisode.season}E${targetEpisode.episodeNumber}"
                                else -> "Play"
                            }

                            Button(
                                onClick = { requestPlay(item, targetEpisode) },
                                enabled = !isFetchingSources,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(playLabel)
                            }

                            FilledTonalIconButton(
                                onClick = {
                                    scope.launch {
                                        if (isBookmarked) {
                                            container.database.watchlistDao().deleteByKey(entityKey)
                                        } else {
                                            container.database.watchlistDao().upsert(
                                                WatchlistEntity(
                                                    key = entityKey,
                                                    providerId = providerId,
                                                    mediaId = mediaId,
                                                    title = item.title,
                                                    posterUrl = item.posterUrl,
                                                    backdropUrl = item.backdropUrl,
                                                    mediaType = item.type.name,
                                                    year = item.year,
                                                    rating = item.rating
                                                )
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) {
                                        Icons.Rounded.Bookmark
                                    } else {
                                        Icons.Rounded.BookmarkBorder
                                    },
                                    contentDescription = if (isBookmarked) {
                                        "Remove from watchlist"
                                    } else {
                                        "Add to watchlist"
                                    }
                                )
                            }
                        }
                    }

                    // Genres & overview
                    item {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            if (item.genres.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    item.genres.forEach { genre ->
                                        AssistChip(
                                            onClick = {},
                                            label = { Text(genre) }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            if (item.overview.isNotBlank()) {
                                Text(
                                    text = item.overview,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (item.cast.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Cast: ${item.cast.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Episodes section
                    if (item.episodes.isNotEmpty()) {
                        item {
                            Column(modifier = Modifier.padding(top = 12.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Episodes (${visibleEpisodes.size})",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    IconButton(onClick = { reverseEpisodes = !reverseEpisodes }) {
                                        Icon(
                                            imageVector = Icons.Rounded.SwapVert,
                                            contentDescription = "Reverse episode order"
                                        )
                                    }
                                }
                                if (seasons.size > 1) {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(seasons) { seasonNum ->
                                            FilterChip(
                                                selected = selectedSeason == seasonNum,
                                                onClick = { selectedSeason = seasonNum },
                                                label = { Text("Season $seasonNum") }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        items(visibleEpisodes, key = { it.id }) { ep ->
                            ElevatedCard(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.elevatedCardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { requestPlay(item, ep) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "E${ep.episodeNumber}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ep.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        ep.overview?.let {
                                            Text(
                                                text = it,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        ep.runtimeMinutes?.let { mins ->
                                            Text(
                                                text = "${mins}m",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Play episode",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // Recommendations
                    if (item.recommendations.isNotEmpty()) {
                        item {
                            Column(modifier = Modifier.padding(top = 16.dp)) {
                                Text(
                                    text = "More Like This",
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(item.recommendations, key = { "${it.providerId}_${it.id}" }) { rec ->
                                        MediaPosterCard(
                                            item = rec,
                                            onClick = { onOpenDetails(rec.providerId, rec.id) }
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

    val sheetSources = sourceSheetSources
    if (sheetSources != null && details != null) {
        ModalBottomSheet(onDismissRequest = { sourceSheetSources = null }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = "Select Stream Source",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                sheetSources.forEachIndexed { idx, source ->
                    ListItem(
                        headlineContent = { Text(source.name) },
                        supportingContent = {
                            Text("${source.quality} • ${source.format.name}")
                        },
                        trailingContent = {
                            Row {
                                IconButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("Stream URL", source.url))
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Stream URL copied")
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy URL")
                                }
                                IconButton(
                                    onClick = {
                                        runCatching {
                                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                                setDataAndType(Uri.parse(source.url), "video/*")
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Open in External Player"))
                                        }.onFailure {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("No external player app found")
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = "External Player")
                                }
                            }
                        },
                        modifier = Modifier.clickable {
                            launchPlayer(details!!, pendingEpisode, sheetSources, idx)
                        }
                    )
                }
            }
        }
    }
}

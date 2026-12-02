package com.mov3lix.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import com.mov3lix.app.AppContainer
import com.mov3lix.app.data.local.ExtensionRepoEntity
import com.mov3lix.app.data.local.WatchHistoryEntity
import com.mov3lix.app.data.local.WatchlistEntity
import com.mov3lix.app.data.settings.AppThemeStyle
import com.mov3lix.app.data.settings.ThemeMode
import com.mov3lix.app.ui.theme.liquidGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class Mov3LixBackup(
    val version: Int = 1,
    val repos: List<BackupRepo> = emptyList(),
    val watchlist: List<BackupWatchlist> = emptyList(),
    val history: List<BackupHistory> = emptyList()
)

@Serializable
private data class BackupRepo(val url: String, val name: String, val description: String = "")

@Serializable
private data class BackupWatchlist(
    val key: String,
    val providerId: String,
    val mediaId: String,
    val title: String,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val mediaType: String = "MOVIE",
    val year: Int? = null,
    val rating: Double? = null
)

@Serializable
private data class BackupHistory(
    val key: String,
    val providerId: String,
    val mediaId: String,
    val episodeId: String? = null,
    val episodeTitle: String? = null,
    val season: Int? = null,
    val episodeNumber: Int? = null,
    val title: String,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val mediaType: String = "MOVIE",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalCoilApi::class)
@Composable
fun SettingsScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val settings by container.settingsRepository.settings.collectAsState()
    val json = remember {
        Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            isLenient = true
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val repos = container.database.extensionDao().getAllRepos().map {
                        BackupRepo(it.url, it.name, it.description)
                    }
                    val watchlist = container.database.watchlistDao().observeAll().first().map {
                        BackupWatchlist(
                            it.key, it.providerId, it.mediaId, it.title,
                            it.posterUrl, it.backdropUrl, it.mediaType, it.year, it.rating
                        )
                    }
                    val history = container.database.watchHistoryDao().observeAll().first().map {
                        BackupHistory(
                            it.key, it.providerId, it.mediaId, it.episodeId,
                            it.episodeTitle, it.season, it.episodeNumber, it.title,
                            it.posterUrl, it.backdropUrl, it.mediaType, it.positionMs, it.durationMs
                        )
                    }
                    val payload = json.encodeToString(Mov3LixBackup(1, repos, watchlist, history))
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(payload.toByteArray())
                        }
                    }
                }.onSuccess {
                    snackbarHostState.showSnackbar("Backup exported successfully")
                }.onFailure { err ->
                    snackbarHostState.showSnackbar("Export failed: ${err.message}")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val raw = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("Cannot read backup file")
                    }
                    val backup = json.decodeFromString<Mov3LixBackup>(raw)
                    backup.repos.forEach {
                        container.database.extensionDao().upsertRepo(
                            ExtensionRepoEntity(it.url, it.name, it.description)
                        )
                    }
                    backup.watchlist.forEach {
                        container.database.watchlistDao().upsert(
                            WatchlistEntity(
                                it.key, it.providerId, it.mediaId, it.title,
                                it.posterUrl, it.backdropUrl, it.mediaType, it.year, it.rating
                            )
                        )
                    }
                    backup.history.forEach {
                        container.database.watchHistoryDao().upsert(
                            WatchHistoryEntity(
                                it.key, it.providerId, it.mediaId, it.episodeId,
                                it.episodeTitle, it.season, it.episodeNumber, it.title,
                                it.posterUrl, it.backdropUrl, it.mediaType, it.positionMs, it.durationMs
                            )
                        )
                    }
                    container.extensionManager.refreshAllRepositories()
                    backup
                }.onSuccess { backup ->
                    snackbarHostState.showSnackbar(
                        "Restored ${backup.repos.size} repo(s), ${backup.watchlist.size} watchlist, ${backup.history.size} history"
                    )
                }.onFailure { err ->
                    snackbarHostState.showSnackbar("Import failed: ${err.message}")
                }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SectionHeader("Appearance & Themes")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Color Mode", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { container.settingsRepository.setThemeMode(mode) },
                                label = { Text(mode.displayName) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Apple Liquid Glass Effects", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Frosted translucent cards, bars & specular borders",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.glassEffectsEnabled,
                            onCheckedChange = { container.settingsRepository.setGlassEffectsEnabled(it) }
                        )
                    }

                    Text("Theme Preset", style = MaterialTheme.typography.titleMedium)
                    AppThemeStyle.entries.forEach { style ->
                        val selected = settings.themeStyle == style
                        val swatchColor = when (style) {
                            AppThemeStyle.LIQUID_GLASS -> Color(0xFF7DD3FC)
                            AppThemeStyle.MATERIAL_YOU -> MaterialTheme.colorScheme.primary
                            AppThemeStyle.OLED_MIDNIGHT -> Color(0xFFC084FC)
                            AppThemeStyle.CRIMSON_CINEMA -> Color(0xFFE50914)
                            AppThemeStyle.OCEANIC_FROST -> Color(0xFF38BDF8)
                            AppThemeStyle.SUNSET_AMBER -> Color(0xFFF59E0B)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    else Color.Transparent
                                )
                                .border(
                                    width = if (selected) 1.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { container.settingsRepository.setThemeStyle(style) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(style.displayName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    style.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader("Video Player")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Play Next Episode", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Automatically advance when an episode finishes",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.autoPlayNextEpisode,
                            onCheckedChange = { container.settingsRepository.setAutoPlayNextEpisode(it) }
                        )
                    }

                    Text("Skip / Double-Tap Interval", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15, 30).forEach { sec ->
                            FilterChip(
                                selected = settings.seekIncrementSeconds == sec,
                                onClick = { container.settingsRepository.setSeekIncrementSeconds(sec) },
                                label = { Text("${sec}s") }
                            )
                        }
                    }

                    Text("Default Playback Speed", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                            FilterChip(
                                selected = settings.defaultPlaybackSpeed == spd,
                                onClick = { container.settingsRepository.setDefaultPlaybackSpeed(spd) },
                                label = { Text("${spd}x") }
                            )
                        }
                    }

                    Text("Default Aspect Ratio", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "Fit", 1 to "Zoom", 2 to "Fill").forEach { (mode, label) ->
                            FilterChip(
                                selected = settings.defaultResizeMode == mode,
                                onClick = { container.settingsRepository.setDefaultResizeMode(mode) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader("Backup & Storage")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { exportLauncher.launch("mov3lix-backup.json") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export")
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import")
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                container.database.watchHistoryDao().clearAll()
                                snackbarHostState.showSnackbar("Watch history cleared")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Clear Watch History")
                    }

                    OutlinedButton(
                        onClick = {
                            context.imageLoader.memoryCache?.clear()
                            context.imageLoader.diskCache?.clear()
                            scope.launch {
                                snackbarHostState.showSnackbar("Image cache cleared")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Clear Image Cache")
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
    )
}

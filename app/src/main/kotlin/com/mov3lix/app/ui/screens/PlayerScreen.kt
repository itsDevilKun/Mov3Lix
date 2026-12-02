package com.mov3lix.app.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.ViewGroup
import android.view.WindowManager
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.mov3lix.app.AppContainer
import com.mov3lix.app.data.local.WatchHistoryEntity
import com.mov3lix.app.ui.components.formatDurationMs
import com.mov3lix.sdk.StreamFormat
import com.mov3lix.sdk.VideoSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val playback = container.pendingPlayback
    if (playback == null || playback.sources.isEmpty()) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val context = LocalContext.current
    val activity = context as? Activity

    var selectedSourceIndex by remember { mutableIntStateOf(playback.initialSourceIndex) }
    val currentSource = playback.sources.getOrElse(selectedSourceIndex) { playback.sources.first() }

    var showControls by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var currentPosMs by remember { mutableLongStateOf(playback.startPositionMs) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var isLandscapeLocked by remember { mutableStateOf(true) }

    var showSourceDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var currentTracks by remember { mutableStateOf(Tracks.EMPTY) }

    val httpDataSourceFactory = remember {
        DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true)
    }

    val exoPlayer = remember {
        val mediaSourceFactory = DefaultMediaSourceFactory(context)
            .setDataSourceFactory(httpDataSourceFactory)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()
    }

    fun saveWatchProgress(pos: Long, dur: Long) {
        if (pos <= 0L) return
        val key = "${playback.providerId}::${playback.mediaId}"
        CoroutineScope(Dispatchers.IO).launch {
            container.database.watchHistoryDao().upsert(
                WatchHistoryEntity(
                    key = key,
                    providerId = playback.providerId,
                    mediaId = playback.mediaId,
                    episodeId = playback.episodeId,
                    episodeTitle = playback.episodeTitle,
                    season = playback.season,
                    episodeNumber = playback.episodeNumber,
                    title = playback.title,
                    posterUrl = playback.posterUrl,
                    backdropUrl = playback.backdropUrl,
                    mediaType = playback.mediaType,
                    positionMs = pos,
                    durationMs = dur
                )
            )
        }
    }

    fun loadSource(source: VideoSource, seekToMs: Long) {
        if (source.headers.isNotEmpty()) {
            httpDataSourceFactory.setDefaultRequestProperties(source.headers)
        } else {
            httpDataSourceFactory.setDefaultRequestProperties(emptyMap())
        }

        val subtitles = source.subtitles.map { sub ->
            MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                .setMimeType(sub.mimeType)
                .setLanguage(sub.language)
                .setLabel(sub.label)
                .build()
        }

        val itemBuilder = MediaItem.Builder()
            .setUri(source.url)
            .setSubtitleConfigurations(subtitles)

        when (source.format) {
            StreamFormat.HLS -> itemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
            StreamFormat.DASH -> itemBuilder.setMimeType(MimeTypes.APPLICATION_MPD)
            StreamFormat.MP4 -> itemBuilder.setMimeType(MimeTypes.VIDEO_MP4)
            StreamFormat.MKV -> itemBuilder.setMimeType(MimeTypes.VIDEO_MATROSKA)
            StreamFormat.AUTO -> Unit
        }

        exoPlayer.setMediaItem(itemBuilder.build())
        exoPlayer.prepare()
        if (seekToMs > 0L) {
            exoPlayer.seekTo(seekToMs)
        }
        exoPlayer.playWhenReady = true
    }

    // Immersive fullscreen & orientation handling
    DisposableEffect(isLandscapeLocked) {
        activity?.let { act ->
            act.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val insetsController = WindowCompat.getInsetsController(act.window, act.window.decorView)
            insetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
            act.requestedOrientation = if (isLandscapeLocked) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        onDispose {}
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (exoPlayer.duration > 0L) {
                    durationMs = exoPlayer.duration
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                currentTracks = tracks
            }
        }
        exoPlayer.addListener(listener)
        loadSource(currentSource, playback.startPositionMs)

        onDispose {
            saveWatchProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            activity?.let { act ->
                act.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                WindowCompat.getInsetsController(act.window, act.window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    // Periodic progress & auto-hide controls
    LaunchedEffect(exoPlayer) {
        var tickCount = 0
        while (true) {
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            if (exoPlayer.duration > 0L) {
                durationMs = exoPlayer.duration
            }
            if (tickCount % 5 == 0 && isPlaying) {
                saveWatchProgress(currentPosMs, durationMs)
            }
            tickCount++
            delay(1000L)
        }
    }

    LaunchedEffect(showControls, isPlaying) {
        if (showControls && isPlaying) {
            delay(4000L)
            showControls = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                showControls = !showControls
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { playerView ->
                playerView.resizeMode = resizeMode
            },
            modifier = Modifier.fillMaxSize()
        )

        if (isBuffering) {
            CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Top bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = playback.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitle = if (playback.season != null && playback.episodeNumber != null) {
                            "S${playback.season} E${playback.episodeNumber}${playback.episodeTitle?.let { " • $it" } ?: ""}"
                        } else {
                            "${currentSource.name} • ${currentSource.quality}"
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { showSourceDialog = true }) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Sources", tint = Color.White)
                    }
                    IconButton(onClick = { showQualityDialog = true }) {
                        Icon(Icons.Rounded.Hd, contentDescription = "Quality", tint = Color.White)
                    }
                    IconButton(onClick = { showSubtitleDialog = true }) {
                        Icon(Icons.Rounded.ClosedCaption, contentDescription = "Subtitles", tint = Color.White)
                    }
                    IconButton(onClick = { showSpeedDialog = true }) {
                        Icon(Icons.Rounded.Speed, contentDescription = "Speed", tint = Color.White)
                    }
                    IconButton(
                        onClick = {
                            resizeMode = when (resizeMode) {
                                AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.AspectRatio, contentDescription = "Aspect ratio", tint = Color.White)
                    }
                    IconButton(onClick = { isLandscapeLocked = !isLandscapeLocked }) {
                        Icon(Icons.Rounded.ScreenRotation, contentDescription = "Rotate", tint = Color.White)
                    }
                }

                // Center playback controls
                Row(
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    IconButton(
                        onClick = {
                            exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                        },
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay10,
                            contentDescription = "Rewind 10s",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.size(68.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            val target = exoPlayer.currentPosition + 10_000L
                            exoPlayer.seekTo(if (durationMs > 0L) target.coerceAtMost(durationMs) else target)
                        },
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forward10,
                            contentDescription = "Forward 10s",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                // Bottom seek bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDurationMs(currentPosMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                        Text(
                            text = formatDurationMs(durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                    Slider(
                        value = if (durationMs > 0L) currentPosMs.toFloat() else 0f,
                        onValueChange = { newValue ->
                            currentPosMs = newValue.toLong()
                            exoPlayer.seekTo(currentPosMs)
                        },
                        valueRange = 0f..(durationMs.coerceAtLeast(1L).toFloat())
                    )
                }
            }
        }
    }

    if (showSourceDialog) {
        AlertDialog(
            onDismissRequest = { showSourceDialog = false },
            title = { Text("Switch Stream Source") },
            text = {
                Column {
                    playback.sources.forEachIndexed { idx, src ->
                        ListItem(
                            headlineContent = { Text(src.name) },
                            supportingContent = { Text("${src.quality} • ${src.format.name}") },
                            modifier = Modifier.clickable {
                                val savedPos = exoPlayer.currentPosition
                                selectedSourceIndex = idx
                                loadSource(src, savedPos)
                                showSourceDialog = false
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSourceDialog = false }) { Text("Close") }
            }
        )
    }

    if (showSpeedDialog) {
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Playback Speed") },
            text = {
                Column {
                    speeds.forEach { spd ->
                        ListItem(
                            headlineContent = { Text("${spd}x") },
                            supportingContent = if (playbackSpeed == spd) {
                                { Text("Selected") }
                            } else null,
                            modifier = Modifier.clickable {
                                playbackSpeed = spd
                                exoPlayer.playbackParameters = PlaybackParameters(spd)
                                showSpeedDialog = false
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) { Text("Close") }
            }
        )
    }

    if (showQualityDialog) {
        val videoGroups = currentTracks.groups.filter { it.type == C.TRACK_TYPE_VIDEO }
        AlertDialog(
            onDismissRequest = { showQualityDialog = false },
            title = { Text("Video Quality") },
            text = {
                Column {
                    ListItem(
                        headlineContent = { Text("Auto (Adaptive)") },
                        modifier = Modifier.clickable {
                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                .buildUpon()
                                .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                                .build()
                            showQualityDialog = false
                        }
                    )
                    videoGroups.forEach { group ->
                        for (i in 0 until group.length) {
                            val format = group.getTrackFormat(i)
                            if (format.height > 0) {
                                ListItem(
                                    headlineContent = { Text("${format.height}p") },
                                    supportingContent = {
                                        Text(
                                            if (group.isTrackSelected(i)) "Active"
                                            else "${format.bitrate / 1000} kbps"
                                        )
                                    },
                                    modifier = Modifier.clickable {
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .setOverrideForType(
                                                TrackSelectionOverride(group.mediaTrackGroup, listOf(i))
                                            )
                                            .build()
                                        showQualityDialog = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQualityDialog = false }) { Text("Close") }
            }
        )
    }

    if (showSubtitleDialog) {
        val textGroups = currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
        AlertDialog(
            onDismissRequest = { showSubtitleDialog = false },
            title = { Text("Subtitles") },
            text = {
                Column {
                    ListItem(
                        headlineContent = { Text("Off") },
                        modifier = Modifier.clickable {
                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                .buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                .build()
                            showSubtitleDialog = false
                        }
                    )
                    if (textGroups.isEmpty()) {
                        Text(
                            text = "No subtitle tracks available for this stream.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    } else {
                        textGroups.forEach { group ->
                            for (i in 0 until group.length) {
                                val format = group.getTrackFormat(i)
                                val label = format.label ?: format.language ?: "Track ${i + 1}"
                                ListItem(
                                    headlineContent = { Text(label) },
                                    supportingContent = if (group.isTrackSelected(i)) {
                                        { Text("Active") }
                                    } else null,
                                    modifier = Modifier.clickable {
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                            .setOverrideForType(
                                                TrackSelectionOverride(group.mediaTrackGroup, listOf(i))
                                            )
                                            .build()
                                        showSubtitleDialog = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSubtitleDialog = false }) { Text("Close") }
            }
        )
    }
}

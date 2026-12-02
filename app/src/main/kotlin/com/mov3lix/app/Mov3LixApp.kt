package com.mov3lix.app

import android.app.Application
import com.lagradost.api.setContext
import com.mov3lix.app.data.extensions.ExtensionManager
import com.mov3lix.app.data.local.AppDatabase
import com.mov3lix.app.data.network.OkHttpHelper
import com.mov3lix.app.data.settings.SettingsRepository
import com.mov3lix.sdk.Episode
import com.mov3lix.sdk.VideoSource
import java.lang.ref.WeakReference

class AppContainer(app: Application) {
    val database: AppDatabase = AppDatabase.getInstance(app)
    val httpHelper: OkHttpHelper = OkHttpHelper()
    val settingsRepository: SettingsRepository = SettingsRepository(app)
    val extensionManager: ExtensionManager = ExtensionManager(
        context = app,
        dao = database.extensionDao(),
        httpHelper = httpHelper
    )

    // In-memory playback handoff so complex VideoSource headers & subtitle lists
    // transfer cleanly to PlayerScreen without URL-encoding huge JSON blobs.
    var pendingPlayback: PendingPlayback? = null
}

data class PendingPlayback(
    val providerId: String,
    val mediaId: String,
    val title: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val mediaType: String,
    val episodeId: String?,
    val episodeTitle: String?,
    val season: Int?,
    val episodeNumber: Int?,
    val sources: List<VideoSource>,
    val initialSourceIndex: Int = 0,
    val startPositionMs: Long = 0L,
    val episodeQueue: List<Episode> = emptyList(),
    val currentEpisodeIndex: Int = -1
)

class Mov3LixApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        setContext(WeakReference(this))
        container = AppContainer(this)
        container.extensionManager.initialize()
    }
}

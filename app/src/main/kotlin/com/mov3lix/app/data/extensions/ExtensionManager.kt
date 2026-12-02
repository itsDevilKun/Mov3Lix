package com.mov3lix.app.data.extensions

import android.content.Context
import android.net.Uri
import com.mov3lix.app.data.local.ExtensionDao
import com.mov3lix.app.data.local.ExtensionRepoEntity
import com.mov3lix.app.data.local.InstalledExtensionEntity
import com.mov3lix.app.data.network.OkHttpHelper
import com.mov3lix.sdk.ExtensionRepositoryIndex
import com.mov3lix.sdk.Mov3LixProvider
import com.mov3lix.sdk.RemotePluginEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

class ExtensionManager(
    private val context: Context,
    private val dao: ExtensionDao,
    private val httpHelper: OkHttpHelper
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val loader = ExtensionLoader(context, httpHelper)
    private val prefs = context.getSharedPreferences("mov3lix_prefs", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val loadedPlugins = mutableMapOf<String, LoadedPlugin>()

    val installedExtensions: StateFlow<List<InstalledExtensionEntity>> = dao.observeInstalled()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val repositories: StateFlow<List<ExtensionRepoEntity>> = dao.observeRepos()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    private val _activeProviders = MutableStateFlow<List<Mov3LixProvider>>(emptyList())
    val activeProviders: StateFlow<List<Mov3LixProvider>> = _activeProviders.asStateFlow()

    private val _availableRemotePlugins =
        MutableStateFlow<Map<String, List<RemotePluginEntry>>>(emptyMap())
    val availableRemotePlugins: StateFlow<Map<String, List<RemotePluginEntry>>> =
        _availableRemotePlugins.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun initialize() {
        scope.launch {
            seedBuiltInStarterIfNeeded()
            reloadAllEnabledExtensions()
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private suspend fun seedBuiltInStarterIfNeeded() {
        val alreadySeeded = prefs.getBoolean("starter_seeded", false)
        if (!alreadySeeded) {
            dao.upsertExtension(
                InstalledExtensionEntity(
                    id = BuiltInOpenCinemaProvider.PLUGIN_ID,
                    name = "Open Cinema (Starter)",
                    version = "1.0.0",
                    versionCode = 1,
                    description = "Built-in Creative Commons open movies & anthology showcase.",
                    author = "Mov3Lix",
                    iconUrl = null,
                    pluginClass = BuiltInDemoPlugin::class.java.name,
                    language = "en",
                    localPath = "builtin://open-cinema",
                    sourceRepoUrl = null,
                    isBuiltIn = true,
                    enabled = true
                )
            )
            prefs.edit().putBoolean("starter_seeded", true).apply()
        }
    }

    suspend fun reloadAllEnabledExtensions() = withContext(Dispatchers.IO) {
        loadedPlugins.values.forEach { runCatching { it.plugin.unload() } }
        loadedPlugins.clear()

        val all = dao.getAllInstalled()
        for (ext in all) {
            if (!ext.enabled) continue
            if (ext.isBuiltIn) {
                val loaded = loader.loadBuiltIn(ext.id, BuiltInDemoPlugin())
                loadedPlugins[ext.id] = loaded
            } else {
                val file = File(ext.localPath)
                loader.loadFromFile(ext.id, file, ext.pluginClass)
                    .onSuccess { loaded ->
                        loadedPlugins[ext.id] = loaded
                    }
                    .onFailure { err ->
                        _statusMessage.value = "Failed loading ${ext.name}: ${err.message}"
                    }
            }
        }
        _activeProviders.value = loadedPlugins.values.flatMap { it.providers }
    }

    fun getProvider(providerId: String): Mov3LixProvider? {
        return _activeProviders.value.firstOrNull { it.id == providerId }
    }

    fun toggleExtension(id: String, enabled: Boolean) {
        scope.launch {
            dao.setEnabled(id, enabled)
            reloadAllEnabledExtensions()
        }
    }

    fun uninstallExtension(id: String) {
        scope.launch {
            val entity = dao.getInstalledById(id)
            dao.deleteExtension(id)
            if (entity != null && !entity.isBuiltIn) {
                val extDir = File(context.filesDir, "extensions/$id")
                extDir.walkBottomUp().forEach { f ->
                    f.setWritable(true)
                    f.delete()
                }
            }
            reloadAllEnabledExtensions()
            _statusMessage.value = "Removed ${entity?.name ?: id}"
        }
    }

    fun installFromLocalUri(uri: Uri) {
        scope.launch {
            _isBusy.value = true
            try {
                val tempFile = File(context.cacheDir, "pending_plugin_${System.currentTimeMillis()}.apk")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tempFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: error("Cannot read selected file")

                val manifest = loader.readManifestFromArchive(tempFile)
                    ?: error("Archive is missing assets/manifest.json (not a valid Mov3Lix plugin)")

                val destDir = File(context.filesDir, "extensions/${manifest.id}").apply { mkdirs() }
                val destFile = File(destDir, "plugin.apk")
                if (destFile.exists()) {
                    destFile.setWritable(true)
                    destFile.delete()
                }
                tempFile.copyTo(destFile, overwrite = true)
                tempFile.delete()
                destFile.setReadOnly()

                dao.upsertExtension(
                    InstalledExtensionEntity(
                        id = manifest.id,
                        name = manifest.name,
                        version = manifest.version,
                        versionCode = manifest.versionCode,
                        description = manifest.description,
                        author = manifest.author,
                        iconUrl = manifest.iconUrl,
                        pluginClass = manifest.pluginClass,
                        language = manifest.language,
                        localPath = destFile.absolutePath,
                        sourceRepoUrl = null,
                        isBuiltIn = false,
                        enabled = true
                    )
                )
                reloadAllEnabledExtensions()
                _statusMessage.value = "Installed ${manifest.name} v${manifest.version}"
            } catch (e: Exception) {
                _statusMessage.value = "Sideload failed: ${e.message}"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun addRepository(rawUrl: String) {
        val url = rawUrl.trim()
        if (url.isEmpty()) return
        scope.launch {
            _isBusy.value = true
            try {
                fetchAndStoreRepo(url)
                _statusMessage.value = "Repository added"
            } catch (e: Exception) {
                _statusMessage.value = "Failed to add repository: ${e.message}"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun refreshAllRepositories() {
        scope.launch {
            _isBusy.value = true
            try {
                val repos = dao.getAllRepos()
                repos.forEach { repo ->
                    runCatching { fetchAndStoreRepo(repo.url) }
                }
                _statusMessage.value = "Refreshed ${repos.size} repository(s)"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun removeRepository(url: String) {
        scope.launch {
            dao.deleteRepo(url)
            val updated = _availableRemotePlugins.value.toMutableMap()
            updated.remove(url)
            _availableRemotePlugins.value = updated
        }
    }

    fun installRemotePlugin(repoUrl: String, entry: RemotePluginEntry) {
        scope.launch {
            _isBusy.value = true
            try {
                val destDir = File(context.filesDir, "extensions/${entry.id}").apply { mkdirs() }
                val destFile = File(destDir, "plugin.apk")
                httpHelper.downloadFile(entry.downloadUrl, destFile).getOrThrow()

                val embedded = loader.readManifestFromArchive(destFile)
                val pluginClass = embedded?.pluginClass ?: entry.pluginClass
                destFile.setReadOnly()

                dao.upsertExtension(
                    InstalledExtensionEntity(
                        id = entry.id,
                        name = entry.name,
                        version = entry.version,
                        versionCode = entry.versionCode,
                        description = entry.description,
                        author = entry.author,
                        iconUrl = entry.iconUrl,
                        pluginClass = pluginClass,
                        language = entry.language,
                        localPath = destFile.absolutePath,
                        sourceRepoUrl = repoUrl,
                        isBuiltIn = false,
                        enabled = true
                    )
                )
                reloadAllEnabledExtensions()
                _statusMessage.value = "Installed ${entry.name} v${entry.version}"
            } catch (e: Exception) {
                _statusMessage.value = "Install failed: ${e.message}"
            } finally {
                _isBusy.value = false
            }
        }
    }

    private suspend fun fetchAndStoreRepo(url: String) {
        val response = httpHelper.get(url)
        if (!response.isSuccessful) {
            error("HTTP ${response.statusCode} fetching $url")
        }
        val index = json.decodeFromString<ExtensionRepositoryIndex>(response.body)
        dao.upsertRepo(
            ExtensionRepoEntity(
                url = url,
                name = index.name,
                description = index.description,
                lastSyncedAt = System.currentTimeMillis()
            )
        )
        val map = _availableRemotePlugins.value.toMutableMap()
        map[url] = index.plugins
        _availableRemotePlugins.value = map
    }
}

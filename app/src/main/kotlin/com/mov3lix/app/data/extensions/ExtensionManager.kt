package com.mov3lix.app.data.extensions

import android.content.Context
import android.net.Uri
import com.lagradost.cloudstream3.plugins.Repository
import com.lagradost.cloudstream3.plugins.RepositoryManager
import com.lagradost.cloudstream3.ui.settings.extensions.RepositoryData
import com.mov3lix.app.data.local.ExtensionDao
import com.mov3lix.app.data.local.ExtensionRepoEntity
import com.mov3lix.app.data.local.InstalledExtensionEntity
import com.mov3lix.app.data.network.OkHttpHelper
import com.mov3lix.sdk.ExtensionRepositoryIndex
import com.mov3lix.sdk.MediaType
import com.mov3lix.sdk.Mov3LixProvider
import com.mov3lix.sdk.PluginFormat
import com.mov3lix.sdk.RemotePluginEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import java.io.File
import java.net.URI
import java.security.MessageDigest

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

    private val repoSyncSemaphore = Semaphore(5)

    init {
        RepositoryManager.hostBridge = object : RepositoryManager.HostBridge {
            override fun getRepositories(): Array<RepositoryData> {
                val list = runBlocking(Dispatchers.IO) { dao.getAllRepos() }
                return list.map { repo ->
                    RepositoryData(name = repo.name, url = repo.url)
                }.toTypedArray()
            }

            override suspend fun addRepository(repository: RepositoryData, parsedRepo: Repository?) {
                val resolvedName = repository.name.takeIf { it.isNotBlank() && it != "No name" }
                    ?: parsedRepo?.name?.takeIf { it.isNotBlank() }
                    ?: repository.url
                dao.upsertRepo(
                    ExtensionRepoEntity(
                        url = repository.url,
                        name = resolvedName,
                        description = parsedRepo?.description.orEmpty(),
                        lastSyncedAt = System.currentTimeMillis()
                    )
                )
                scope.launch {
                    repoSyncSemaphore.withPermit {
                        if (parsedRepo != null && parsedRepo.pluginLists.isNotEmpty()) {
                            runCatching {
                                fetchCloudStreamPluginLists(repository.url, parsedRepo.pluginLists)
                            }
                        } else {
                            runCatching { fetchAndStoreRepo(repository.url) }
                        }
                    }
                }
            }
        }
    }

    fun initialize() {
        scope.launch {
            seedBuiltInStarterIfNeeded()
            reloadAllEnabledExtensions()
            // Sync saved repositories in background with bounded concurrency
            val savedRepos = dao.getAllRepos()
            savedRepos.map { repo ->
                async {
                    repoSyncSemaphore.withPermit {
                        runCatching { fetchAndStoreRepo(repo.url) }
                    }
                }
            }.awaitAll()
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
                    pluginFormat = PluginFormat.MOV3LIX.name,
                    isBuiltIn = true,
                    enabled = true
                )
            )
            prefs.edit().putBoolean("starter_seeded", true).apply()
        }
    }

    suspend fun reloadAllEnabledExtensions() = withContext(Dispatchers.IO) {
        loadedPlugins.values.forEach { it.onUnload() }
        loadedPlugins.clear()

        val all = dao.getAllInstalled()
        for (ext in all) {
            if (!ext.enabled) continue
            if (ext.isBuiltIn) {
                val loaded = loader.loadBuiltIn(ext.id, BuiltInDemoPlugin())
                loadedPlugins[ext.id] = loaded
            } else {
                val file = File(ext.localPath)
                val format = runCatching { PluginFormat.valueOf(ext.pluginFormat) }
                    .getOrDefault(PluginFormat.MOV3LIX)
                loader.loadFromFile(ext.id, file, ext.pluginClass, format)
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
                val folderName = sanitizeId(id)
                val extDir = File(context.filesDir, "extensions/$folderName")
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
                val tempFile = File(context.cacheDir, "pending_plugin_${System.currentTimeMillis()}.zip")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tempFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: error("Cannot read selected file")

                val detected = loader.inspectArchive(tempFile)
                    ?: error("Archive missing manifest.json (not a valid Mov3Lix or CloudStream .cs3 plugin)")

                when (detected) {
                    is DetectedPluginArchive.Mov3LixArchive -> {
                        val manifest = detected.manifest
                        val destDir = File(context.filesDir, "extensions/${sanitizeId(manifest.id)}")
                            .apply { mkdirs() }
                        val destFile = File(destDir, "plugin.apk")
                        replaceReadOnlyFile(tempFile, destFile)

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
                                pluginFormat = PluginFormat.MOV3LIX.name,
                                isBuiltIn = false,
                                enabled = true
                            )
                        )
                        reloadAllEnabledExtensions()
                        _statusMessage.value = "Installed ${manifest.name} v${manifest.version}"
                    }

                    is DetectedPluginArchive.CloudStreamArchive -> {
                        val manifest = detected.manifest
                        val pluginClass = manifest.pluginClassName
                            ?.takeIf { it.isNotBlank() }
                            ?: error("CloudStream manifest.json missing pluginClassName")
                        val displayName = manifest.name?.takeIf { it.isNotBlank() } ?: pluginClass.substringAfterLast('.')
                        val pluginId = "cs3_local_${sanitizeId(displayName)}"
                        val destDir = File(context.filesDir, "extensions/$pluginId")
                            .apply { mkdirs() }
                        val destFile = File(destDir, "plugin.cs3")
                        replaceReadOnlyFile(tempFile, destFile)

                        dao.upsertExtension(
                            InstalledExtensionEntity(
                                id = pluginId,
                                name = displayName,
                                version = "v${manifest.version ?: 1}",
                                versionCode = manifest.version ?: 1,
                                description = "Sideloaded CloudStream 3 plugin",
                                author = "CloudStream",
                                iconUrl = null,
                                pluginClass = pluginClass,
                                language = "en",
                                localPath = destFile.absolutePath,
                                sourceRepoUrl = null,
                                pluginFormat = PluginFormat.CLOUDSTREAM_CS3.name,
                                isBuiltIn = false,
                                enabled = true
                            )
                        )
                        reloadAllEnabledExtensions()
                        _statusMessage.value = "Installed CloudStream plugin: $displayName"
                    }
                }
            } catch (e: Exception) {
                _statusMessage.value = "Sideload failed: ${e.message}"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun addRepository(rawUrl: String) {
        val input = rawUrl.trim()
        if (input.isEmpty()) return
        scope.launch {
            _isBusy.value = true
            try {
                val resolvedUrl = RepositoryManager.parseRepoUrl(input) ?: input
                val repoName = fetchAndStoreRepo(resolvedUrl)
                _statusMessage.value = "Added repository: $repoName"
            } catch (e: Exception) {
                _statusMessage.value = "Failed to add repository: ${e.message}"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun syncRepository(url: String) {
        scope.launch {
            repoSyncSemaphore.withPermit {
                runCatching { fetchAndStoreRepo(url) }
            }
        }
    }

    fun refreshAllRepositories() {
        scope.launch {
            _isBusy.value = true
            try {
                val repos = dao.getAllRepos()
                repos.map { repo ->
                    async {
                        repoSyncSemaphore.withPermit {
                            runCatching { fetchAndStoreRepo(repo.url) }
                        }
                    }
                }.awaitAll()
                _statusMessage.value = "Refreshed ${repos.size} repository(s)"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun removeRepository(url: String) {
        scope.launch {
            dao.deleteRepo(url)
            _availableRemotePlugins.update { it - url }
        }
    }

    fun installRemotePlugin(repoUrl: String, entry: RemotePluginEntry) {
        scope.launch {
            _isBusy.value = true
            try {
                val folderName = sanitizeId(entry.id)
                val ext = if (entry.format == PluginFormat.CLOUDSTREAM_CS3) "plugin.cs3" else "plugin.apk"
                val destDir = File(context.filesDir, "extensions/$folderName").apply { mkdirs() }
                val destFile = File(destDir, ext)
                httpHelper.downloadFile(entry.downloadUrl, destFile).getOrThrow()

                if (!entry.fileHash.isNullOrBlank()) {
                    val actualHash = sha256Hex(destFile)
                    if (!actualHash.equals(entry.fileHash, ignoreCase = true)) {
                        destFile.setWritable(true)
                        destFile.delete()
                        error("Checksum mismatch for ${entry.name}")
                    }
                }

                val detected = loader.inspectArchive(destFile)
                val resolvedClass = when (detected) {
                    is DetectedPluginArchive.CloudStreamArchive ->
                        detected.manifest.pluginClassName ?: entry.pluginClass
                    is DetectedPluginArchive.Mov3LixArchive ->
                        detected.manifest.pluginClass
                    null -> entry.pluginClass
                }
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
                        pluginClass = resolvedClass,
                        language = entry.language,
                        localPath = destFile.absolutePath,
                        sourceRepoUrl = repoUrl,
                        pluginFormat = entry.format.name,
                        isBuiltIn = false,
                        enabled = true
                    )
                )
                reloadAllEnabledExtensions()
                _statusMessage.value = "Installed ${entry.name} (${entry.version})"
            } catch (e: Exception) {
                _statusMessage.value = "Install failed: ${e.message}"
            } finally {
                _isBusy.value = false
            }
        }
    }

    private suspend fun fetchAndStoreRepo(url: String): String {
        val response = httpHelper.get(url)
        if (!response.isSuccessful) {
            error("HTTP ${response.statusCode} fetching $url")
        }
        val body = response.body
        val rootObj = json.parseToJsonElement(body).jsonObject

        return if ("pluginLists" in rootObj) {
            // CloudStream 3 repo.json format
            val csRepo = json.decodeFromString<CloudStreamRepoIndex>(body)
            dao.upsertRepo(
                ExtensionRepoEntity(
                    url = url,
                    name = csRepo.name,
                    description = csRepo.description.orEmpty(),
                    lastSyncedAt = System.currentTimeMillis()
                )
            )
            fetchCloudStreamPluginLists(url, csRepo.pluginLists)
            csRepo.name
        } else {
            // Mov3Lix native repo index format
            val index = json.decodeFromString<ExtensionRepositoryIndex>(body)
            dao.upsertRepo(
                ExtensionRepoEntity(
                    url = url,
                    name = index.name,
                    description = index.description,
                    lastSyncedAt = System.currentTimeMillis()
                )
            )
            _availableRemotePlugins.update { it + (url to index.plugins) }
            index.name
        }
    }

    private suspend fun fetchCloudStreamPluginLists(repoUrl: String, pluginLists: List<String>) {
        val plugins = coroutineScope {
            pluginLists.map { listUrl ->
                async {
                    val resolvedUrl = resolveUrl(repoUrl, listUrl)
                    runCatching {
                        val listResp = httpHelper.get(resolvedUrl)
                        if (!listResp.isSuccessful) return@runCatching emptyList()
                        json.decodeFromString<List<CloudStreamSitePlugin>>(listResp.body)
                            .filter { it.url.isNotBlank() }
                            .map { site -> site.toRemotePluginEntry() }
                    }.getOrDefault(emptyList())
                }
            }.awaitAll().flatten().distinctBy { it.id }
        }
        _availableRemotePlugins.update { it + (repoUrl to plugins) }
    }

    private fun CloudStreamSitePlugin.toRemotePluginEntry(): RemotePluginEntry {
        val mappedTypes = tvTypes.orEmpty().mapNotNull { raw ->
            when (raw.lowercase()) {
                "movie", "animemovie" -> MediaType.MOVIE
                "tvseries", "asiandrama", "cartoon", "ova" -> MediaType.SERIES
                "anime" -> MediaType.ANIME
                "documentary" -> MediaType.DOCUMENTARY
                "live" -> MediaType.LIVE
                else -> null
            }
        }.ifEmpty { listOf(MediaType.MOVIE, MediaType.SERIES) }

        return RemotePluginEntry(
            id = "cs3_${internalName}",
            name = name,
            version = "v$version",
            versionCode = version,
            description = description.orEmpty(),
            author = authors.joinToString(", ").ifBlank { "CloudStream" },
            iconUrl = iconUrl,
            downloadUrl = url,
            pluginClass = "",
            language = language ?: "en",
            nsfw = tvTypes.orEmpty().any { it.equals("NSFW", ignoreCase = true) },
            types = mappedTypes,
            fileSizeBytes = fileSize,
            fileHash = fileHash,
            status = status,
            format = PluginFormat.CLOUDSTREAM_CS3
        )
    }

    private fun resolveUrl(base: String, target: String): String {
        return runCatching {
            URI(base).resolve(target).toString()
        }.getOrDefault(target)
    }

    private fun sanitizeId(raw: String): String {
        val clean = raw.replace(Regex("[^A-Za-z0-9._-]"), "_").take(48)
        return "${clean}_${raw.hashCode()}"
    }

    private fun replaceReadOnlyFile(sourceTemp: File, dest: File) {
        if (dest.exists()) {
            dest.setWritable(true)
            dest.delete()
        }
        sourceTemp.copyTo(dest, overwrite = true)
        sourceTemp.delete()
        dest.setReadOnly()
    }

    private fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

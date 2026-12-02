package com.mov3lix.app.data.extensions

import android.content.Context
import android.content.res.AssetManager
import android.content.res.Resources
import android.util.Log
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.plugins.BasePlugin
import com.lagradost.cloudstream3.plugins.Plugin
import com.lagradost.cloudstream3.utils.extractorApis
import com.mov3lix.sdk.HttpHelper
import com.mov3lix.sdk.Mov3LixPlugin
import com.mov3lix.sdk.Mov3LixProvider
import com.mov3lix.sdk.PluginFormat
import com.mov3lix.sdk.PluginHost
import com.mov3lix.sdk.PluginManifest
import com.mov3lix.sdk.bindHost
import dalvik.system.PathClassLoader
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import java.io.File
import java.util.zip.ZipFile

sealed class DetectedPluginArchive {
    data class Mov3LixArchive(val manifest: PluginManifest) : DetectedPluginArchive()
    data class CloudStreamArchive(val manifest: CloudStreamPluginManifest) : DetectedPluginArchive()
}

data class LoadedPlugin(
    val pluginId: String,
    val providers: List<Mov3LixProvider>,
    val onUnload: () -> Unit = {}
)

class ExtensionLoader(
    private val context: Context,
    private val httpHelper: HttpHelper
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun inspectArchive(archiveFile: File): DetectedPluginArchive? {
        return runCatching {
            ZipFile(archiveFile).use { zip ->
                val assetsEntry = zip.getEntry("assets/manifest.json")
                if (assetsEntry != null) {
                    val raw = zip.getInputStream(assetsEntry).bufferedReader().use { it.readText() }
                    return@use DetectedPluginArchive.Mov3LixArchive(
                        json.decodeFromString<PluginManifest>(raw)
                    )
                }

                val rootEntry = zip.getEntry("manifest.json") ?: return@use null
                val raw = zip.getInputStream(rootEntry).bufferedReader().use { it.readText() }
                val obj = json.parseToJsonElement(raw).jsonObject
                if ("pluginClassName" in obj) {
                    DetectedPluginArchive.CloudStreamArchive(
                        json.decodeFromString<CloudStreamPluginManifest>(raw)
                    )
                } else {
                    DetectedPluginArchive.Mov3LixArchive(
                        json.decodeFromString<PluginManifest>(raw)
                    )
                }
            }
        }.getOrNull()
    }

    fun loadBuiltIn(pluginId: String, plugin: Mov3LixPlugin): LoadedPlugin {
        val collected = mutableListOf<Mov3LixProvider>()
        val host = createHost(collected)
        plugin.load(host)
        return LoadedPlugin(
            pluginId = pluginId,
            providers = collected,
            onUnload = { runCatching { plugin.unload() } }
        )
    }

    fun loadFromFile(
        pluginId: String,
        pluginFile: File,
        pluginClass: String,
        format: PluginFormat
    ): Result<LoadedPlugin> = runCatching {
        require(pluginFile.exists()) { "Plugin file does not exist: ${pluginFile.absolutePath}" }

        // Android 14+ (API 34+) enforces read-only DEX/APK/CS3 files for dynamic class loading.
        if (pluginFile.canWrite()) {
            pluginFile.setReadOnly()
        }

        val classLoader = PathClassLoader(
            pluginFile.absolutePath,
            context.classLoader
        )

        when (format) {
            PluginFormat.MOV3LIX -> {
                val clazz = classLoader.loadClass(pluginClass)
                val instance = clazz.getDeclaredConstructor().newInstance()
                val plugin = instance as? Mov3LixPlugin
                    ?: error("Class $pluginClass does not implement Mov3LixPlugin")

                val collected = mutableListOf<Mov3LixProvider>()
                val host = createHost(collected)
                plugin.load(host)

                LoadedPlugin(
                    pluginId = pluginId,
                    providers = collected,
                    onUnload = { runCatching { plugin.unload() } }
                )
            }

            PluginFormat.CLOUDSTREAM_CS3 -> {
                val archiveInfo = inspectArchive(pluginFile) as? DetectedPluginArchive.CloudStreamArchive
                val effectiveClass = archiveInfo?.manifest?.pluginClassName?.takeIf { it.isNotBlank() }
                    ?: pluginClass
                require(effectiveClass.isNotBlank()) { "Missing pluginClassName in CloudStream manifest.json" }

                val clazz = classLoader.loadClass(effectiveClass)
                val instance = clazz.getDeclaredConstructor().newInstance()
                val basePlugin = instance as? BasePlugin
                    ?: error("Class $effectiveClass does not extend CloudStream BasePlugin")

                val pluginFilePath = pluginFile.absolutePath
                basePlugin.filename = pluginFilePath

                if (archiveInfo?.manifest?.requiresResources == true && basePlugin is Plugin) {
                    runCatching {
                        val assets = AssetManager::class.java.getDeclaredConstructor().newInstance()
                        val addAssetPath = AssetManager::class.java.getMethod(
                            "addAssetPath",
                            String::class.java
                        )
                        addAssetPath.invoke(assets, pluginFilePath)
                        @Suppress("DEPRECATION")
                        basePlugin.resources = Resources(
                            assets,
                            context.resources.displayMetrics,
                            context.resources.configuration
                        )
                    }
                }

                // Clean up any stale registrations for this exact path before loading
                cleanupCloudStreamRegistrations(pluginFilePath)

                if (basePlugin is Plugin) {
                    basePlugin.load(context)
                } else {
                    basePlugin.load()
                }

                val registeredApis = APIHolder.allProviders.withLock {
                    APIHolder.allProviders.filter { it.sourcePlugin == pluginFilePath }
                }

                val adaptedProviders = registeredApis.map { mainApi ->
                    CloudStreamProviderAdapter(
                        pluginId = pluginId,
                        mainApi = mainApi
                    )
                }

                LoadedPlugin(
                    pluginId = pluginId,
                    providers = adaptedProviders,
                    onUnload = {
                        runCatching { basePlugin.beforeUnload() }
                        cleanupCloudStreamRegistrations(pluginFilePath)
                    }
                )
            }
        }
    }

    private fun cleanupCloudStreamRegistrations(pluginFilePath: String) {
        APIHolder.apis.filter { it.sourcePlugin == pluginFilePath }.forEach {
            APIHolder.removePluginMapping(it)
        }
        APIHolder.allProviders.withLock {
            APIHolder.allProviders.removeAll { it.sourcePlugin == pluginFilePath }
        }
        extractorApis.withLock {
            extractorApis.removeAll { it.sourcePlugin == pluginFilePath }
        }
    }

    private fun createHost(targetList: MutableList<Mov3LixProvider>): PluginHost {
        return object : PluginHost {
            override val http: HttpHelper = httpHelper

            override fun registerProvider(provider: Mov3LixProvider) {
                provider.bindHost(this)
                targetList.add(provider)
            }

            override fun log(tag: String, message: String) {
                Log.d("Mov3LixExt[$tag]", message)
            }
        }
    }
}

package com.mov3lix.app.data.extensions

import android.content.Context
import android.util.Log
import com.mov3lix.sdk.HttpHelper
import com.mov3lix.sdk.Mov3LixPlugin
import com.mov3lix.sdk.Mov3LixProvider
import com.mov3lix.sdk.PluginHost
import com.mov3lix.sdk.PluginManifest
import com.mov3lix.sdk.bindHost
import dalvik.system.DexClassLoader
import kotlinx.serialization.json.Json
import java.io.File
import java.util.zip.ZipFile

data class LoadedPlugin(
    val pluginId: String,
    val plugin: Mov3LixPlugin,
    val providers: List<Mov3LixProvider>
)

class ExtensionLoader(
    private val context: Context,
    private val httpHelper: HttpHelper
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun readManifestFromArchive(archiveFile: File): PluginManifest? {
        return runCatching {
            ZipFile(archiveFile).use { zip ->
                val entry = zip.getEntry("assets/manifest.json")
                    ?: zip.getEntry("manifest.json")
                    ?: return null
                val raw = zip.getInputStream(entry).bufferedReader().use { it.readText() }
                json.decodeFromString<PluginManifest>(raw)
            }
        }.getOrNull()
    }

    fun loadBuiltIn(pluginId: String, plugin: Mov3LixPlugin): LoadedPlugin {
        val collected = mutableListOf<Mov3LixProvider>()
        val host = createHost(collected)
        plugin.load(host)
        return LoadedPlugin(
            pluginId = pluginId,
            plugin = plugin,
            providers = collected
        )
    }

    fun loadFromFile(
        pluginId: String,
        pluginFile: File,
        pluginClass: String
    ): Result<LoadedPlugin> = runCatching {
        require(pluginFile.exists()) { "Plugin file does not exist: ${pluginFile.absolutePath}" }

        // Android 14+ (API 34+) enforces read-only DEX/APK files for dynamic class loading.
        if (pluginFile.canWrite()) {
            pluginFile.setReadOnly()
        }

        val optimizedDir = File(context.codeCacheDir, "ext_dex_opt/$pluginId").apply {
            mkdirs()
        }

        val classLoader = DexClassLoader(
            pluginFile.absolutePath,
            optimizedDir.absolutePath,
            null,
            Mov3LixPlugin::class.java.classLoader
        )

        val clazz = classLoader.loadClass(pluginClass)
        val instance = clazz.getDeclaredConstructor().newInstance()
        val plugin = instance as? Mov3LixPlugin
            ?: error("Class $pluginClass does not implement Mov3LixPlugin")

        val collected = mutableListOf<Mov3LixProvider>()
        val host = createHost(collected)
        plugin.load(host)

        LoadedPlugin(
            pluginId = pluginId,
            plugin = plugin,
            providers = collected
        )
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

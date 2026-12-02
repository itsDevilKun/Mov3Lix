package com.mov3lix.app

import com.mov3lix.app.data.extensions.CloudStreamPluginManifest
import com.mov3lix.app.data.extensions.CloudStreamRepoIndex
import com.mov3lix.app.data.extensions.CloudStreamSitePlugin
import com.mov3lix.sdk.ExtensionRepositoryIndex
import com.mov3lix.sdk.MediaType
import com.mov3lix.sdk.PluginManifest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtensionModelsTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun `parses plugin manifest json cleanly`() {
        val raw = """
            {
              "id": "open-cinema-ext",
              "name": "Open Cinema",
              "version": "1.0.0",
              "versionCode": 1,
              "description": "Creative Commons films",
              "author": "Mov3Lix",
              "pluginClass": "com.mov3lix.ext.opencinema.OpenCinemaPlugin",
              "language": "en",
              "types": ["MOVIE", "SERIES"]
            }
        """.trimIndent()

        val manifest = json.decodeFromString<PluginManifest>(raw)
        assertEquals("open-cinema-ext", manifest.id)
        assertEquals("Open Cinema", manifest.name)
        assertEquals(1, manifest.versionCode)
        assertTrue(manifest.types.contains(MediaType.MOVIE))
        assertTrue(manifest.types.contains(MediaType.SERIES))
    }

    @Test
    fun `parses repository index json cleanly`() {
        val raw = """
            {
              "name": "Community Repo",
              "manifestVersion": 1,
              "plugins": [
                {
                  "id": "sample-ext",
                  "name": "Sample Extension",
                  "version": "1.2.0",
                  "versionCode": 3,
                  "downloadUrl": "https://example.com/sample-ext.apk",
                  "pluginClass": "com.example.SamplePlugin"
                }
              ]
            }
        """.trimIndent()

        val index = json.decodeFromString<ExtensionRepositoryIndex>(raw)
        assertEquals("Community Repo", index.name)
        assertEquals(1, index.plugins.size)
        assertEquals("https://example.com/sample-ext.apk", index.plugins.first().downloadUrl)
    }

    @Test
    fun `parses cloudstream repo and plugins json cleanly`() {
        val repoRaw = """
            {
              "name": "CloudStream Sample Repo",
              "description": "Example CS3 repo",
              "manifestVersion": 1,
              "pluginLists": ["https://example.com/plugins.json"]
            }
        """.trimIndent()
        val repo = json.decodeFromString<CloudStreamRepoIndex>(repoRaw)
        assertEquals("CloudStream Sample Repo", repo.name)
        assertEquals(1, repo.pluginLists.size)

        val pluginsRaw = """
            [
              {
                "url": "https://example.com/Provider.cs3",
                "status": 1,
                "version": 5,
                "apiVersion": 1,
                "name": "SampleCS3",
                "internalName": "SampleCS3",
                "authors": ["Dev"],
                "tvTypes": ["Movie", "TvSeries"],
                "language": "en"
              }
            ]
        """.trimIndent()
        val plugins = json.decodeFromString<List<CloudStreamSitePlugin>>(pluginsRaw)
        assertEquals(1, plugins.size)
        assertEquals("SampleCS3", plugins.first().internalName)
        assertEquals(5, plugins.first().version)

        val csManifestRaw = """
            {
              "name": "SampleCS3",
              "pluginClassName": "com.example.SampleCS3Plugin",
              "requiresResources": false,
              "version": 5
            }
        """.trimIndent()
        val csManifest = json.decodeFromString<CloudStreamPluginManifest>(csManifestRaw)
        assertEquals("com.example.SampleCS3Plugin", csManifest.pluginClassName)
        assertEquals(5, csManifest.version)
    }
}

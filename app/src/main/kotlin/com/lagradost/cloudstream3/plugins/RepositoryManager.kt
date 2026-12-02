package com.lagradost.cloudstream3.plugins

import com.fasterxml.jackson.annotation.JsonProperty
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.mvvm.safeAsync
import com.lagradost.cloudstream3.ui.settings.extensions.RepositoryData
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.concurrent.TimeUnit

@Serializable
data class Repository(
    @JsonProperty("iconUrl") @SerialName("iconUrl") val iconUrl: String? = null,
    @JsonProperty("name") @SerialName("name") val name: String = "",
    @JsonProperty("description") @SerialName("description") val description: String? = null,
    @JsonProperty("manifestVersion") @SerialName("manifestVersion") val manifestVersion: Int = 1,
    @JsonProperty("pluginLists") @SerialName("pluginLists") val pluginLists: List<String> = emptyList(),
)

object RepositoryManager {

    interface HostBridge {
        fun getRepositories(): Array<RepositoryData>
        suspend fun addRepository(repository: RepositoryData, parsedRepo: Repository? = null)
    }

    @Volatile
    internal var hostBridge: HostBridge? = null

    private val repoLock = Mutex()

    suspend fun parseRepoUrl(url: String): String? {
        val fixedUrl = url.trim()
        return when {
            fixedUrl.contains("^https?://".toRegex()) -> fixedUrl
            fixedUrl.contains("^(cloudstreamrepo://)|(https://cs\\.repo/\\??)".toRegex()) -> {
                val stripped = fixedUrl.replace(
                    "^(cloudstreamrepo://)|(https://cs\\.repo/\\??)".toRegex(),
                    ""
                )
                if (!stripped.contains("^https?://".toRegex())) "https://$stripped" else stripped
            }
            fixedUrl.matches("^[a-zA-Z0-9!_-]+$".toRegex()) -> {
                safeAsync {
                    val response = app.get("https://cutt.ly/$fixedUrl", allowRedirects = false)
                    val location = response.headers["Location"]
                    if (location == null ||
                        location.startsWith("https://cutt.ly/404") ||
                        location.removeSuffix("/") == "https://cutt.ly"
                    ) {
                        null
                    } else {
                        location
                    }
                }
            }
            else -> null
        }
    }

    suspend fun parseRepository(url: String): Repository? {
        return safeAsync {
            app.get(url, cacheTime = 5, cacheUnit = TimeUnit.MINUTES)
                .parsedSafe<Repository>()
        }
    }

    fun getRepositories(): Array<RepositoryData> {
        return hostBridge?.getRepositories() ?: emptyArray()
    }

    suspend fun addRepository(repository: RepositoryData) {
        repoLock.withLock {
            val bridge = hostBridge ?: return
            val existing = bridge.getRepositories()
            if (existing.any { it.url == repository.url }) return
            val parsed = parseRepository(repository.url)
            bridge.addRepository(repository, parsed)
        }
    }
}

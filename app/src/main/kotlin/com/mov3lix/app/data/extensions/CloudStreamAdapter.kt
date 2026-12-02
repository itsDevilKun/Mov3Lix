package com.mov3lix.app.data.extensions

import com.lagradost.cloudstream3.AnimeLoadResponse
import com.lagradost.cloudstream3.AnimeSearchResponse
import com.lagradost.cloudstream3.LiveStreamLoadResponse
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageRequest
import com.lagradost.cloudstream3.MovieLoadResponse
import com.lagradost.cloudstream3.MovieSearchResponse
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.TvSeriesLoadResponse
import com.lagradost.cloudstream3.TvSeriesSearchResponse
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import com.lagradost.cloudstream3.utils.Qualities
import com.mov3lix.sdk.CatalogItem
import com.mov3lix.sdk.Episode
import com.mov3lix.sdk.HomeSection
import com.mov3lix.sdk.MediaDetails
import com.mov3lix.sdk.MediaType
import com.mov3lix.sdk.Mov3LixProvider
import com.mov3lix.sdk.StreamFormat
import com.mov3lix.sdk.SubtitleTrack
import com.mov3lix.sdk.VideoSource
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

@Serializable
data class CloudStreamRepoIndex(
    val iconUrl: String? = null,
    val name: String,
    val description: String? = null,
    val manifestVersion: Int = 1,
    val pluginLists: List<String> = emptyList()
)

@Serializable
data class CloudStreamSitePlugin(
    val url: String,
    val status: Int = 1,
    val version: Int = 1,
    val apiVersion: Int = 1,
    val name: String,
    val internalName: String,
    val authors: List<String> = emptyList(),
    val description: String? = null,
    val repositoryUrl: String? = null,
    val tvTypes: List<String>? = null,
    val language: String? = null,
    val iconUrl: String? = null,
    val fileSize: Long? = null,
    val fileHash: String? = null
)

@Serializable
data class CloudStreamPluginManifest(
    @SerialName("name") val name: String? = null,
    @SerialName("pluginClassName") val pluginClassName: String? = null,
    @SerialName("requiresResources") val requiresResources: Boolean = false,
    @SerialName("version") val version: Int? = null
)

class CloudStreamProviderAdapter(
    pluginId: String,
    private val mainApi: MainAPI
) : Mov3LixProvider() {

    override val id: String = "cs3::$pluginId::${mainApi.name}"
    override val name: String = mainApi.name
    override val version: String = "CS3"
    override val language: String = mainApi.lang
    override val description: String = mainApi.mainUrl
    override val supportedTypes: Set<MediaType> = mainApi.supportedTypes
        .map { it.toMov3LixType() }
        .toSet()
        .ifEmpty { setOf(MediaType.MOVIE, MediaType.SERIES) }

    private val cachedMovieDataUrls = ConcurrentHashMap<String, String>()

    override suspend fun getHomeSections(page: Int): List<HomeSection> {
        if (!mainApi.hasMainPage) return emptyList()
        val pages = mainApi.mainPage.filter { it.data.isNotBlank() || it.name.isNotBlank() }
        if (pages.isEmpty()) return emptyList()

        return coroutineScope {
            pages.mapIndexed { index, pageData ->
                async {
                    runCatching {
                        val req = MainPageRequest(
                            name = pageData.name,
                            data = pageData.data,
                            horizontalImages = pageData.horizontalImages
                        )
                        val resp = mainApi.getMainPage(page, req) ?: return@runCatching emptyList()
                        resp.items.mapIndexed { listIdx, hpList ->
                            HomeSection(
                                id = "${pageData.name}_${index}_$listIdx",
                                title = hpList.name.ifBlank { pageData.name },
                                items = hpList.list.map { it.toCatalogItem() },
                                hasMore = resp.hasNext
                            )
                        }.filter { it.items.isNotEmpty() }
                    }.getOrDefault(emptyList())
                }
            }.awaitAll().flatten()
        }
    }

    override suspend fun search(query: String, page: Int): List<CatalogItem> {
        val list = runCatching {
            mainApi.search(query, page)?.items
        }.getOrNull() ?: runCatching {
            if (page == 1) mainApi.search(query) else emptyList()
        }.getOrNull().orEmpty()

        return list.map { it.toCatalogItem() }
    }

    override suspend fun getDetails(mediaId: String): MediaDetails {
        val loaded: LoadResponse = mainApi.load(mediaId)
            ?: throw IllegalStateException("No details returned by ${mainApi.name} for $mediaId")

        val episodes: List<Episode> = when (loaded) {
            is TvSeriesLoadResponse -> {
                loaded.episodes.mapIndexed { idx, ep ->
                    Episode(
                        id = ep.data,
                        season = ep.season ?: 1,
                        episodeNumber = ep.episode ?: (idx + 1),
                        title = ep.name?.takeIf { it.isNotBlank() }
                            ?: "Episode ${ep.episode ?: (idx + 1)}",
                        overview = ep.description,
                        thumbnailUrl = ep.posterUrl,
                        runtimeMinutes = ep.runTime
                    )
                }
            }
            is AnimeLoadResponse -> {
                val multiDub = loaded.episodes.size > 1
                loaded.episodes.entries.flatMap { (dubStatus, list) ->
                    list.mapIndexed { idx, ep ->
                        val baseTitle = ep.name?.takeIf { it.isNotBlank() }
                            ?: "Episode ${ep.episode ?: (idx + 1)}"
                        Episode(
                            id = ep.data,
                            season = ep.season ?: 1,
                            episodeNumber = ep.episode ?: (idx + 1),
                            title = if (multiDub) "[${dubStatus.name}] $baseTitle" else baseTitle,
                            overview = ep.description,
                            thumbnailUrl = ep.posterUrl,
                            runtimeMinutes = ep.runTime
                        )
                    }
                }
            }
            is MovieLoadResponse -> {
                if (loaded.dataUrl.isNotBlank()) {
                    cachedMovieDataUrls[mediaId] = loaded.dataUrl
                }
                emptyList()
            }
            is LiveStreamLoadResponse -> {
                if (loaded.dataUrl.isNotBlank()) {
                    cachedMovieDataUrls[mediaId] = loaded.dataUrl
                }
                emptyList()
            }
            else -> emptyList()
        }

        val statusText = when (loaded) {
            is TvSeriesLoadResponse -> loaded.showStatus?.name
            is AnimeLoadResponse -> loaded.showStatus?.name
            else -> if (loaded.comingSoon) "Coming Soon" else null
        }

        val castList = loaded.actors
            ?.mapNotNull { it.actor.name.takeIf { name -> name.isNotBlank() } }
            .orEmpty()

        return MediaDetails(
            id = mediaId,
            providerId = id,
            title = loaded.name,
            overview = loaded.plot.orEmpty(),
            posterUrl = loaded.posterUrl,
            backdropUrl = loaded.backgroundPosterUrl ?: loaded.posterUrl,
            year = loaded.year,
            runtimeMinutes = loaded.duration,
            rating = loaded.score?.toDouble(10),
            status = statusText,
            genres = loaded.tags.orEmpty(),
            cast = castList,
            type = loaded.type.toMov3LixType(),
            episodes = episodes,
            recommendations = loaded.recommendations.orEmpty().map { it.toCatalogItem() }
        )
    }

    override suspend fun getSources(mediaId: String, episodeId: String?): List<VideoSource> {
        val data = episodeId
            ?: cachedMovieDataUrls[mediaId]
            ?: when (val loaded = mainApi.load(mediaId)) {
                is MovieLoadResponse -> loaded.dataUrl.also { cachedMovieDataUrls[mediaId] = it }
                is LiveStreamLoadResponse -> loaded.dataUrl.also { cachedMovieDataUrls[mediaId] = it }
                else -> mediaId
            }

        val links = Collections.synchronizedList(mutableListOf<ExtractorLink>())
        val subtitles = Collections.synchronizedList(mutableListOf<SubtitleFile>())

        mainApi.loadLinks(
            data = data,
            isCasting = false,
            subtitleCallback = { sub -> subtitles.add(sub) },
            callback = { link -> links.add(link) }
        )

        val mappedSubtitles = subtitles
            .distinctBy { it.url }
            .map { sub ->
                SubtitleTrack(
                    label = sub.lang,
                    language = sub.langTag ?: sub.lang,
                    url = sub.url,
                    mimeType = inferSubtitleMimeType(sub.url)
                )
            }

        return links
            .filter { it.type != ExtractorLinkType.TORRENT && it.type != ExtractorLinkType.MAGNET }
            .distinctBy { it.url }
            .sortedByDescending { it.quality }
            .map { link ->
                val mergedHeaders = buildMap {
                    putAll(link.headers)
                    if (link.referer.isNotBlank() && keys.none { it.equals("Referer", ignoreCase = true) }) {
                        put("Referer", link.referer)
                    }
                }
                VideoSource(
                    name = buildString {
                        append(link.source)
                        if (link.name.isNotBlank() && link.name != link.source) {
                            append(" - ").append(link.name)
                        }
                    },
                    url = link.url,
                    quality = formatCloudStreamQuality(link.quality),
                    format = when (link.type) {
                        ExtractorLinkType.M3U8 -> StreamFormat.HLS
                        ExtractorLinkType.DASH -> StreamFormat.DASH
                        ExtractorLinkType.VIDEO -> StreamFormat.MP4
                        else -> StreamFormat.AUTO
                    },
                    headers = mergedHeaders,
                    subtitles = mappedSubtitles
                )
            }
    }

    private fun SearchResponse.toCatalogItem(): CatalogItem {
        val yearVal = when (this) {
            is MovieSearchResponse -> this.year
            is TvSeriesSearchResponse -> this.year
            is AnimeSearchResponse -> this.year
            else -> null
        }
        return CatalogItem(
            id = this.url,
            providerId = this@CloudStreamProviderAdapter.id,
            title = this.name,
            posterUrl = this.posterUrl,
            type = (this.type ?: TvType.Movie).toMov3LixType(),
            year = yearVal,
            rating = this.score?.toDouble(10),
            quality = this.quality?.name
        )
    }

    private fun TvType.toMov3LixType(): MediaType = when (this) {
        TvType.Movie, TvType.AnimeMovie -> MediaType.MOVIE
        TvType.TvSeries, TvType.AsianDrama, TvType.Cartoon, TvType.OVA -> MediaType.SERIES
        TvType.Anime -> MediaType.ANIME
        TvType.Documentary -> MediaType.DOCUMENTARY
        TvType.Live -> MediaType.LIVE
        else -> MediaType.MOVIE
    }

    private fun formatCloudStreamQuality(quality: Int): String = when {
        quality >= Qualities.P2160.value -> "2160p"
        quality >= Qualities.P1440.value -> "1440p"
        quality >= Qualities.P1080.value -> "1080p"
        quality >= Qualities.P720.value -> "720p"
        quality >= Qualities.P480.value -> "480p"
        quality >= Qualities.P360.value -> "360p"
        quality >= Qualities.P240.value -> "240p"
        quality > 0 -> "${quality}p"
        else -> "Auto"
    }

    private fun inferSubtitleMimeType(url: String): String {
        val clean = url.substringBefore('?').lowercase()
        return when {
            clean.endsWith(".srt") -> "application/x-subrip"
            clean.endsWith(".ass") || clean.endsWith(".ssa") -> "text/x-ssa"
            else -> "text/vtt"
        }
    }
}

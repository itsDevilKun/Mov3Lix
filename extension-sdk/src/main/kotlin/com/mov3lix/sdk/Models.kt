package com.mov3lix.sdk

import kotlinx.serialization.Serializable

@Serializable
enum class MediaType {
    MOVIE,
    SERIES,
    ANIME,
    DOCUMENTARY,
    LIVE
}

@Serializable
enum class StreamFormat {
    AUTO,
    HLS,
    DASH,
    MP4,
    MKV
}

@Serializable
data class CatalogItem(
    val id: String,
    val providerId: String,
    val title: String,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val type: MediaType = MediaType.MOVIE,
    val year: Int? = null,
    val rating: Double? = null,
    val quality: String? = null,
    val description: String? = null
)

@Serializable
data class HomeSection(
    val id: String,
    val title: String,
    val items: List<CatalogItem>,
    val hasMore: Boolean = false
)

@Serializable
data class Episode(
    val id: String,
    val season: Int = 1,
    val episodeNumber: Int,
    val title: String,
    val overview: String? = null,
    val thumbnailUrl: String? = null,
    val runtimeMinutes: Int? = null,
    val airDate: String? = null
)

@Serializable
data class MediaDetails(
    val id: String,
    val providerId: String,
    val title: String,
    val originalTitle: String? = null,
    val overview: String = "",
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val year: Int? = null,
    val runtimeMinutes: Int? = null,
    val rating: Double? = null,
    val status: String? = null,
    val genres: List<String> = emptyList(),
    val cast: List<String> = emptyList(),
    val type: MediaType = MediaType.MOVIE,
    val episodes: List<Episode> = emptyList(),
    val recommendations: List<CatalogItem> = emptyList()
)

@Serializable
data class SubtitleTrack(
    val label: String,
    val language: String,
    val url: String,
    val mimeType: String = "text/vtt"
)

@Serializable
data class VideoSource(
    val name: String,
    val url: String,
    val quality: String = "Auto",
    val format: StreamFormat = StreamFormat.AUTO,
    val headers: Map<String, String> = emptyMap(),
    val subtitles: List<SubtitleTrack> = emptyList()
)

@Serializable
data class PluginManifest(
    val id: String,
    val name: String,
    val version: String,
    val versionCode: Int = 1,
    val description: String = "",
    val author: String = "Unknown",
    val iconUrl: String? = null,
    val pluginClass: String,
    val packageName: String = "",
    val language: String = "en",
    val nsfw: Boolean = false,
    val types: List<MediaType> = listOf(MediaType.MOVIE, MediaType.SERIES)
)

@Serializable
enum class PluginFormat {
    MOV3LIX,
    CLOUDSTREAM_CS3
}

@Serializable
data class RemotePluginEntry(
    val id: String,
    val name: String,
    val version: String,
    val versionCode: Int = 1,
    val description: String = "",
    val author: String = "Unknown",
    val iconUrl: String? = null,
    val downloadUrl: String,
    val pluginClass: String,
    val language: String = "en",
    val nsfw: Boolean = false,
    val types: List<MediaType> = listOf(MediaType.MOVIE, MediaType.SERIES),
    val fileSizeBytes: Long? = null,
    val fileHash: String? = null,
    val status: Int = 1,
    val format: PluginFormat = PluginFormat.MOV3LIX
)

@Serializable
data class ExtensionRepositoryIndex(
    val name: String,
    val description: String = "",
    val manifestVersion: Int = 1,
    val plugins: List<RemotePluginEntry> = emptyList()
)

package com.mov3lix.ext.opencinema

import com.mov3lix.sdk.CatalogItem
import com.mov3lix.sdk.Episode
import com.mov3lix.sdk.HomeSection
import com.mov3lix.sdk.MediaDetails
import com.mov3lix.sdk.MediaType
import com.mov3lix.sdk.Mov3LixPlugin
import com.mov3lix.sdk.Mov3LixProvider
import com.mov3lix.sdk.PluginHost
import com.mov3lix.sdk.StreamFormat
import com.mov3lix.sdk.VideoSource

class OpenCinemaPlugin : Mov3LixPlugin {
    override fun load(host: PluginHost) {
        host.registerProvider(OpenCinemaProvider())
    }
}

class OpenCinemaProvider : Mov3LixProvider() {
    override val id: String = "open-cinema-ext"
    override val name: String = "Open Cinema"
    override val version: String = "1.0.0"
    override val language: String = "en"
    override val description: String = "Open-source Creative Commons films & animation series."
    override val supportedTypes: Set<MediaType> = setOf(
        MediaType.MOVIE,
        MediaType.SERIES,
        MediaType.DOCUMENTARY
    )

    private data class OpenEntry(
        val details: MediaDetails,
        val sourcesByEpisode: Map<String, List<VideoSource>>
    )

    private val entries: List<OpenEntry> = listOf(
        OpenEntry(
            details = MediaDetails(
                id = "tears-of-steel",
                providerId = id,
                title = "Tears of Steel",
                overview = "In a dystopian future Amsterdam, a group of warriors and scientists gather at the Oude Kerk to stage a desperate stand against destructive robots using a crucial memory.",
                posterUrl = "https://mango.blender.org/wp-content/uploads/2013/05/01_thom_celia_bridge.jpg",
                backdropUrl = "https://mango.blender.org/wp-content/uploads/2012/09/tears_of_steel_1280x535.jpg",
                year = 2012,
                runtimeMinutes = 12,
                rating = 7.9,
                status = "Released",
                genres = listOf("Sci-Fi", "Action", "Short"),
                cast = listOf("Derek de Lint", "Sergio Hasselbaink", "Vanja Rukavina"),
                type = MediaType.MOVIE
            ),
            sourcesByEpisode = mapOf(
                "default" to listOf(
                    VideoSource(
                        name = "Commondatastorage MP4",
                        url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
                        quality = "1080p",
                        format = StreamFormat.MP4
                    ),
                    VideoSource(
                        name = "Mux HLS Adaptive",
                        url = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                        quality = "Auto (HLS)",
                        format = StreamFormat.HLS
                    )
                )
            )
        ),
        OpenEntry(
            details = MediaDetails(
                id = "sintel",
                providerId = id,
                title = "Sintel",
                overview = "A lonely young woman named Sintel helps and befriends a dragon she calls Scales. When Scales is kidnapped by an adult dragon, Sintel decides to embark on a dangerous quest to find her friend.",
                posterUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/8/8f/Sintel_poster.jpg/800px-Sintel_poster.jpg",
                backdropUrl = "https://durian.blender.org/wp-content/uploads/2010/09/sintel_trailer_1080.jpg",
                year = 2010,
                runtimeMinutes = 15,
                rating = 8.4,
                status = "Released",
                genres = listOf("Fantasy", "Adventure", "Animation"),
                cast = listOf("Halina Reijn", "Thom Hoffman"),
                type = MediaType.MOVIE
            ),
            sourcesByEpisode = mapOf(
                "default" to listOf(
                    VideoSource(
                        name = "Commondatastorage MP4",
                        url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                        quality = "1080p",
                        format = StreamFormat.MP4
                    )
                )
            )
        ),
        OpenEntry(
            details = MediaDetails(
                id = "big-buck-bunny",
                providerId = id,
                title = "Big Buck Bunny",
                overview = "A giant, kind-hearted rabbit faces three bullying rodents in the forest and decides to teach them a hilarious, inventive lesson.",
                posterUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/c/c5/Big_buck_bunny_poster_big.jpg/800px-Big_buck_bunny_poster_big.jpg",
                backdropUrl = "https://peach.blender.org/wp-content/uploads/title_anouncement.jpg",
                year = 2008,
                runtimeMinutes = 10,
                rating = 8.0,
                status = "Released",
                genres = listOf("Animation", "Comedy", "Family"),
                cast = listOf("Blender Institute"),
                type = MediaType.MOVIE
            ),
            sourcesByEpisode = mapOf(
                "default" to listOf(
                    VideoSource(
                        name = "Commondatastorage MP4",
                        url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                        quality = "1080p",
                        format = StreamFormat.MP4
                    )
                )
            )
        ),
        OpenEntry(
            details = MediaDetails(
                id = "elephants-dream",
                providerId = id,
                title = "Elephants Dream",
                overview = "Two strange characters, Proog and Emo, explore a bizarre and surreal mechanical world that reacts to their emotions and conflicting imaginations.",
                posterUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/0/0c/Elephants_Dream_s1_proog.jpg/800px-Elephants_Dream_s1_proog.jpg",
                backdropUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/0/0c/Elephants_Dream_s1_proog.jpg/800px-Elephants_Dream_s1_proog.jpg",
                year = 2006,
                runtimeMinutes = 11,
                rating = 7.3,
                status = "Released",
                genres = listOf("Sci-Fi", "Animation", "Surreal"),
                cast = listOf("Tygo Gernandt", "Cas Jansen"),
                type = MediaType.MOVIE
            ),
            sourcesByEpisode = mapOf(
                "default" to listOf(
                    VideoSource(
                        name = "Commondatastorage MP4",
                        url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
                        quality = "720p",
                        format = StreamFormat.MP4
                    )
                )
            )
        ),
        OpenEntry(
            details = MediaDetails(
                id = "blender-anthology-series",
                providerId = id,
                title = "Blender Open Anthology",
                overview = "Multi-episode showcase series bundling iconic open-source cinema experiments and adaptive HLS test reels in one continuous collection.",
                posterUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/c/c5/Big_buck_bunny_poster_big.jpg/800px-Big_buck_bunny_poster_big.jpg",
                backdropUrl = "https://mango.blender.org/wp-content/uploads/2012/09/tears_of_steel_1280x535.jpg",
                year = 2015,
                runtimeMinutes = 12,
                rating = 8.6,
                status = "Ongoing",
                genres = listOf("Animation", "Anthology", "Sci-Fi"),
                cast = listOf("Blender Studio"),
                type = MediaType.SERIES,
                episodes = listOf(
                    Episode(
                        id = "ep-1",
                        season = 1,
                        episodeNumber = 1,
                        title = "Chapter 1: Big Buck Bunny",
                        overview = "A gentle giant rabbit outsmarts forest bullies.",
                        runtimeMinutes = 10,
                        airDate = "2008-04-10"
                    ),
                    Episode(
                        id = "ep-2",
                        season = 1,
                        episodeNumber = 2,
                        title = "Chapter 2: Sintel",
                        overview = "A warrior searches across icy peaks for her lost dragon.",
                        runtimeMinutes = 15,
                        airDate = "2010-09-27"
                    ),
                    Episode(
                        id = "ep-3",
                        season = 2,
                        episodeNumber = 1,
                        title = "Chapter 3: Tears of Steel",
                        overview = "Cyborgs and scientists battle to rewrite the past in Amsterdam.",
                        runtimeMinutes = 12,
                        airDate = "2012-09-26"
                    )
                )
            ),
            sourcesByEpisode = mapOf(
                "ep-1" to listOf(
                    VideoSource(
                        name = "Blender MP4",
                        url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                        quality = "1080p",
                        format = StreamFormat.MP4
                    )
                ),
                "ep-2" to listOf(
                    VideoSource(
                        name = "Blender MP4",
                        url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                        quality = "1080p",
                        format = StreamFormat.MP4
                    )
                ),
                "ep-3" to listOf(
                    VideoSource(
                        name = "Blender MP4",
                        url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
                        quality = "1080p",
                        format = StreamFormat.MP4
                    )
                )
            )
        )
    )

    private fun OpenEntry.toCatalogItem(): CatalogItem = CatalogItem(
        id = details.id,
        providerId = id,
        title = details.title,
        posterUrl = details.posterUrl,
        backdropUrl = details.backdropUrl,
        type = details.type,
        year = details.year,
        rating = details.rating,
        quality = if (details.type == MediaType.SERIES) "SERIES" else "1080p",
        description = details.overview
    )

    override suspend fun getHomeSections(page: Int): List<HomeSection> {
        if (page > 1) return emptyList()
        val movies = entries.filter { it.details.type == MediaType.MOVIE }.map { it.toCatalogItem() }
        val series = entries.filter { it.details.type == MediaType.SERIES }.map { it.toCatalogItem() }
        val topRated = entries.sortedByDescending { it.details.rating ?: 0.0 }.map { it.toCatalogItem() }
        return listOf(
            HomeSection(id = "featured", title = "Featured Open Cinema", items = topRated),
            HomeSection(id = "movies", title = "Creative Commons Films", items = movies),
            HomeSection(id = "series", title = "Anthology Series", items = series)
        )
    }

    override suspend fun search(query: String, page: Int): List<CatalogItem> {
        if (page > 1) return emptyList()
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return entries
            .filter { entry ->
                entry.details.title.lowercase().contains(q) ||
                    entry.details.overview.lowercase().contains(q) ||
                    entry.details.genres.any { it.lowercase().contains(q) }
            }
            .map { it.toCatalogItem() }
    }

    override suspend fun getDetails(mediaId: String): MediaDetails {
        return entries.firstOrNull { it.details.id == mediaId }?.details
            ?: throw IllegalArgumentException("Media not found: $mediaId")
    }

    override suspend fun getSources(mediaId: String, episodeId: String?): List<VideoSource> {
        val entry = entries.firstOrNull { it.details.id == mediaId }
            ?: throw IllegalArgumentException("Media not found: $mediaId")
        val key = episodeId ?: "default"
        return entry.sourcesByEpisode[key]
            ?: entry.sourcesByEpisode.values.firstOrNull()
            ?: emptyList()
    }
}

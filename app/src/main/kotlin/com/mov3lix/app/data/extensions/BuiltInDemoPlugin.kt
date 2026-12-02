package com.mov3lix.app.data.extensions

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

/**
 * Built-in starter extension providing Creative Commons & Blender open-source films
 * so Mov3Lix is immediately testable out of the box before sideloading external plugins.
 */
class BuiltInDemoPlugin : Mov3LixPlugin {
    override fun load(host: PluginHost) {
        host.registerProvider(BuiltInOpenCinemaProvider())
    }
}

class BuiltInOpenCinemaProvider : Mov3LixProvider() {
    override val id: String = PLUGIN_ID
    override val name: String = "Open Cinema (Starter)"
    override val version: String = "1.0.0"
    override val language: String = "en"
    override val description: String =
        "Built-in Creative Commons open movies & anthology showcase."
    override val supportedTypes: Set<MediaType> = setOf(
        MediaType.MOVIE,
        MediaType.SERIES,
        MediaType.DOCUMENTARY
    )

    private data class Entry(
        val details: MediaDetails,
        val sourcesByEpisode: Map<String, List<VideoSource>>
    )

    private val catalog: List<Entry> = listOf(
        Entry(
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
                        name = "Google CDN MP4",
                        url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
                        quality = "1080p",
                        format = StreamFormat.MP4
                    ),
                    VideoSource(
                        name = "Mux Adaptive HLS",
                        url = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                        quality = "Auto (HLS)",
                        format = StreamFormat.HLS
                    )
                )
            )
        ),
        Entry(
            details = MediaDetails(
                id = "sintel",
                providerId = id,
                title = "Sintel",
                overview = "A lonely young woman named Sintel helps and befriends a dragon she calls Scales. When Scales is kidnapped by an adult dragon, Sintel embarks on a perilous journey to find her friend.",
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
                        name = "Google CDN MP4",
                        url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                        quality = "1080p",
                        format = StreamFormat.MP4
                    )
                )
            )
        ),
        Entry(
            details = MediaDetails(
                id = "big-buck-bunny",
                providerId = id,
                title = "Big Buck Bunny",
                overview = "A giant, kind-hearted rabbit faces three bullying rodents in the forest and decides to teach them an unforgettable lesson.",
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
                        name = "Google CDN MP4",
                        url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                        quality = "1080p",
                        format = StreamFormat.MP4
                    ),
                    VideoSource(
                        name = "Mux Adaptive HLS",
                        url = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                        quality = "Auto (HLS)",
                        format = StreamFormat.HLS
                    )
                )
            )
        ),
        Entry(
            details = MediaDetails(
                id = "elephants-dream",
                providerId = id,
                title = "Elephants Dream",
                overview = "Two strange characters, Proog and Emo, explore a surreal mechanical world that reacts to their emotions and conflicting imaginations.",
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
                        name = "Google CDN MP4",
                        url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
                        quality = "720p",
                        format = StreamFormat.MP4
                    )
                )
            )
        ),
        Entry(
            details = MediaDetails(
                id = "blender-anthology-series",
                providerId = id,
                title = "Blender Open Anthology",
                overview = "Multi-episode showcase series bundling iconic open-source cinema experiments and adaptive streams into a bingeable anthology.",
                posterUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/8/8f/Sintel_poster.jpg/800px-Sintel_poster.jpg",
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
                        title = "Big Buck Bunny",
                        overview = "A gentle giant rabbit outsmarts forest bullies.",
                        runtimeMinutes = 10,
                        airDate = "2008-04-10"
                    ),
                    Episode(
                        id = "ep-2",
                        season = 1,
                        episodeNumber = 2,
                        title = "Sintel",
                        overview = "A warrior searches across icy peaks for her lost dragon.",
                        runtimeMinutes = 15,
                        airDate = "2010-09-27"
                    ),
                    Episode(
                        id = "ep-3",
                        season = 2,
                        episodeNumber = 1,
                        title = "Tears of Steel",
                        overview = "Cyborgs and scientists battle to rewrite the past in Amsterdam.",
                        runtimeMinutes = 12,
                        airDate = "2012-09-26"
                    )
                )
            ),
            sourcesByEpisode = mapOf(
                "ep-1" to listOf(
                    VideoSource(
                        name = "Google CDN MP4",
                        url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                        quality = "1080p",
                        format = StreamFormat.MP4
                    )
                ),
                "ep-2" to listOf(
                    VideoSource(
                        name = "Google CDN MP4",
                        url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                        quality = "1080p",
                        format = StreamFormat.MP4
                    )
                ),
                "ep-3" to listOf(
                    VideoSource(
                        name = "Google CDN MP4",
                        url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
                        quality = "1080p",
                        format = StreamFormat.MP4
                    )
                )
            )
        )
    )

    private fun Entry.toCatalogItem(): CatalogItem = CatalogItem(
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
        val allItems = catalog.map { it.toCatalogItem() }
        val movies = catalog.filter { it.details.type == MediaType.MOVIE }.map { it.toCatalogItem() }
        val series = catalog.filter { it.details.type == MediaType.SERIES }.map { it.toCatalogItem() }
        return listOf(
            HomeSection(id = "featured", title = "Featured Open Cinema", items = allItems),
            HomeSection(id = "movies", title = "Creative Commons Movies", items = movies),
            HomeSection(id = "series", title = "Open Anthology Series", items = series)
        )
    }

    override suspend fun search(query: String, page: Int): List<CatalogItem> {
        if (page > 1) return emptyList()
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return catalog
            .filter { entry ->
                entry.details.title.lowercase().contains(q) ||
                    entry.details.overview.lowercase().contains(q) ||
                    entry.details.genres.any { it.lowercase().contains(q) }
            }
            .map { it.toCatalogItem() }
    }

    override suspend fun getDetails(mediaId: String): MediaDetails {
        val target = catalog.firstOrNull { it.details.id == mediaId }?.details
            ?: throw IllegalArgumentException("Item not found: $mediaId")
        val recs = catalog
            .filter { it.details.id != mediaId }
            .map { it.toCatalogItem() }
        return target.copy(recommendations = recs)
    }

    override suspend fun getSources(mediaId: String, episodeId: String?): List<VideoSource> {
        val entry = catalog.firstOrNull { it.details.id == mediaId }
            ?: throw IllegalArgumentException("Item not found: $mediaId")
        val key = episodeId ?: "default"
        return entry.sourcesByEpisode[key]
            ?: entry.sourcesByEpisode.values.firstOrNull()
            ?: emptyList()
    }

    companion object {
        const val PLUGIN_ID = "open-cinema-builtin"
    }
}

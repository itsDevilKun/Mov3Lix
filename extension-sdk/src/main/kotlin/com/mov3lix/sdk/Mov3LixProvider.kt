package com.mov3lix.sdk

abstract class Mov3LixProvider {
    abstract val id: String
    abstract val name: String
    open val version: String = "1.0.0"
    open val language: String = "en"
    open val description: String = ""
    open val iconUrl: String? = null
    open val supportedTypes: Set<MediaType> = setOf(MediaType.MOVIE, MediaType.SERIES)

    protected lateinit var host: PluginHost
        private set

    internal fun attachHost(pluginHost: PluginHost) {
        this.host = pluginHost
    }

    protected val http: HttpHelper
        get() = host.http

    protected fun log(message: String) {
        host.log(id, message)
    }

    abstract suspend fun getHomeSections(page: Int = 1): List<HomeSection>

    abstract suspend fun search(query: String, page: Int = 1): List<CatalogItem>

    abstract suspend fun getDetails(mediaId: String): MediaDetails

    abstract suspend fun getSources(mediaId: String, episodeId: String? = null): List<VideoSource>
}

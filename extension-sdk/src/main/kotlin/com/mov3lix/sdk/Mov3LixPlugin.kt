package com.mov3lix.sdk

interface PluginHost {
    val http: HttpHelper
    val sdkVersion: Int get() = 1

    fun registerProvider(provider: Mov3LixProvider)
    fun log(tag: String, message: String)
}

interface Mov3LixPlugin {
    fun load(host: PluginHost)
    fun unload() {}
}

fun Mov3LixProvider.bindHost(host: PluginHost) {
    attachHost(host)
}

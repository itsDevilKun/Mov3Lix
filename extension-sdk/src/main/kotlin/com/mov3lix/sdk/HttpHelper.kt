package com.mov3lix.sdk

data class HttpResponse(
    val statusCode: Int,
    val body: String,
    val headers: Map<String, String> = emptyMap(),
    val finalUrl: String = ""
) {
    val isSuccessful: Boolean get() = statusCode in 200..299
}

interface HttpHelper {
    suspend fun get(
        url: String,
        headers: Map<String, String> = emptyMap()
    ): HttpResponse

    suspend fun post(
        url: String,
        body: String,
        contentType: String = "application/json",
        headers: Map<String, String> = emptyMap()
    ): HttpResponse
}

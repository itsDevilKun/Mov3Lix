package com.mov3lix.app.data.network

import com.mov3lix.sdk.HttpHelper
import com.mov3lix.sdk.HttpResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

class OkHttpHelper : HttpHelper {

    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    override suspend fun get(
        url: String,
        headers: Map<String, String>
    ): HttpResponse = withContext(Dispatchers.IO) {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", DEFAULT_USER_AGENT)
        headers.forEach { (k, v) -> builder.header(k, v) }

        client.newCall(builder.build()).execute().use { response ->
            HttpResponse(
                statusCode = response.code,
                body = response.body?.string().orEmpty(),
                headers = response.headers.toMap(),
                finalUrl = response.request.url.toString()
            )
        }
    }

    override suspend fun post(
        url: String,
        body: String,
        contentType: String,
        headers: Map<String, String>
    ): HttpResponse = withContext(Dispatchers.IO) {
        val requestBody = body.toRequestBody(contentType.toMediaType())
        val builder = Request.Builder()
            .url(url)
            .post(requestBody)
            .header("User-Agent", DEFAULT_USER_AGENT)
        headers.forEach { (k, v) -> builder.header(k, v) }

        client.newCall(builder.build()).execute().use { response ->
            HttpResponse(
                statusCode = response.code,
                body = response.body?.string().orEmpty(),
                headers = response.headers.toMap(),
                finalUrl = response.request.url.toString()
            )
        }
    }

    suspend fun downloadFile(url: String, destination: File): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                destination.parentFile?.mkdirs()
                if (destination.exists()) {
                    destination.setWritable(true)
                    destination.delete()
                }
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", DEFAULT_USER_AGENT)
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("HTTP ${response.code} downloading plugin")
                    }
                    val stream = response.body?.byteStream()
                        ?: error("Empty response body")
                    destination.outputStream().use { out ->
                        stream.copyTo(out)
                    }
                }
                destination
            }
        }

    companion object {
        private const val DEFAULT_USER_AGENT =
            "Mov3Lix/0.1 (Android; ExtensionHost)"
    }
}

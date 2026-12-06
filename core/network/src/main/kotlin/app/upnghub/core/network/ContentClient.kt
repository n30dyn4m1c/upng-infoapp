package app.upnghub.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.KSerializer
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import javax.inject.Inject

sealed interface ManifestResult {
    data class Updated(val manifest: ManifestDto, val etag: String?) : ManifestResult
    data object NotModified : ManifestResult
}

/**
 * Reads the hosted content bundle. A sync with no changes costs one conditional request for
 * manifest.json; collection files are immutable and cached by OkHttp's disk cache.
 */
class ContentClient @Inject constructor(
    private val http: OkHttpClient,
) {
    private val json = ContentJson.default

    suspend fun fetchManifest(baseUrl: String, etag: String?): ManifestResult =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(resolve(baseUrl, "manifest.json"))
                .header("Cache-Control", "no-cache")
                .apply { if (etag != null) header("If-None-Match", etag) }
                .build()
            http.newCall(request).execute().use { response ->
                when {
                    response.code == 304 -> ManifestResult.NotModified
                    response.isSuccessful -> ManifestResult.Updated(
                        manifest = json.decodeFromString(ManifestDto.serializer(), response.body.string()),
                        etag = response.header("ETag"),
                    )
                    else -> throw IOException("manifest.json: HTTP ${response.code}")
                }
            }
        }

    suspend fun <T> fetchCollection(baseUrl: String, file: String, serializer: KSerializer<T>): List<T> =
        withContext(Dispatchers.IO) {
            val request = Request.Builder().url(resolve(baseUrl, file)).build()
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("$file: HTTP ${response.code}")
                json.decodeFromString(ListSerializer(serializer), response.body.string())
            }
        }

    private fun resolve(baseUrl: String, path: String): String =
        if (baseUrl.endsWith("/")) baseUrl + path else "$baseUrl/$path"
}

/** Parses a collection file read from anywhere (the network or the bundled seed). */
fun <T> decodeCollection(text: String, serializer: KSerializer<T>): List<T> =
    ContentJson.default.decodeFromString(ListSerializer(serializer), text)

fun decodeManifest(text: String): ManifestDto =
    ContentJson.default.decodeFromString(ManifestDto.serializer(), text)

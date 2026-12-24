package com.swahilib.core.network.api

import android.util.Log
import com.swahilib.core.common.library.LibraryKeys
import com.swahilib.core.common.utils.ApiConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class KamusiApi @Inject constructor(
    val client: OkHttpClient,
) {
    // Returns the content hash of every synced file, keyed by path.
    suspend fun fetchManifest(): Map<String, String>? {
        val body = fetchRawJson(MANIFEST_PATH) ?: return null
        return runCatching { Json.decodeFromString<Map<String, String>>(body) }
            .onFailure { Log.e(TAG, "Invalid manifest: ${it.message}", it) }
            .getOrNull()
    }

    // Downloads an endpoint and decodes it into a typed list.
    suspend inline fun <reified T> fetchJson(endpoint: Endpoint): List<T>? {
        val body = fetchRawJson(endpoint) ?: return null
        val json = Json { ignoreUnknownKeys = true }
        return runCatching { json.decodeFromString<List<T>>(body) }
            .onFailure { Log.e(TAG, "Invalid JSON in ${endpoint.path}: ${it.message}", it) }
            .getOrNull()
    }

    // Downloads the raw body, for collections whose shapes vary.
    suspend fun fetchRawJson(endpoint: Endpoint): String? = fetchRawJson(endpoint.path)

    private suspend fun fetchRawJson(path: String): String? =
        withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder().url("${ApiConstants.KAMUSI_API}$path").build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.e(TAG, "$path fetch failed: ${response.code}")
                        return@withContext null
                    }
                    response.body.string()
                }
            } catch (e: Exception) {
                Log.e(TAG, "$path fetch failed: ${e.message}", e)
                null
            }
        }

    enum class Endpoint(
        val path: String,
        val prefKey: String,
        val libraryCollectionKey: String? = null,
    ) {
        WORDS("kamusi/words.json", "etag_words"),
        IDIOMS("kamusi/idioms.json", "etag_idioms"),
        PROVERBS("kamusi/proverbs.json", "etag_proverbs"),
        SAYINGS("kamusi/sayings.json", "etag_sayings"),

        LIBRARY_CAPS("maktaba/caps.json", "etag_caps", LibraryKeys.CAPS),
        LIBRARY_COUNTRIES("maktaba/countries.json", "etag_countries", LibraryKeys.COUNTRIES),
        LIBRARY_FAMILY("maktaba/family.json", "etag_family", LibraryKeys.FAMILY),
        LIBRARY_FISH("maktaba/fish.json", "etag_fish", LibraryKeys.FISH),
        LIBRARY_GREETING("maktaba/greetings.json", "etag_greetings", LibraryKeys.GREETING),
        LIBRARY_INSECTS("maktaba/insects.json", "etag_insects", LibraryKeys.INSECTS),
        LIBRARY_KIDGAMES(
            "maktaba/kid_games.json",
            "etag_kid_games",
            LibraryKeys.KIDGAMES,
        ),
        LIBRARY_PUNCTUATION(
            "maktaba/punctuation.json",
            "etag_punctuation",
            LibraryKeys.PUNCTUATION
        ),
        LIBRARY_SEAS("maktaba/seas.json", "etag_seas", LibraryKeys.SEAS);

        companion object {
            fun forLibraryKey(key: String): Endpoint? =
                entries.find { it.libraryCollectionKey == key }
        }
    }

    companion object {
        const val TAG = "KamusiApi"
        private const val MANIFEST_PATH = "manifest.json"
    }
}

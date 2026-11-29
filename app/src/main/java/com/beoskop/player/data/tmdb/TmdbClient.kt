package com.beoskop.player.data.tmdb

import android.content.Context
import com.beoskop.player.data.security.SecureKeyStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TmdbClient @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val secureKeyStore: SecureKeyStore
) {
    private val rateLimiter = Mutex()
    private var lastRequestAtMs = 0L
    private var cachedImageBaseUrl: String? = null

    private val postersDir: File
        get() = File(context.filesDir, "posters").apply { mkdirs() }

    fun hasApiKey(): Boolean = secureKeyStore.hasConfiguredTmdbKey()

    suspend fun searchCandidates(
        titleQuery: String,
        year: Int?,
        isTv: Boolean,
        language: String
    ): List<TmdbCandidate> = withContext(Dispatchers.IO) {
        val key = secureKeyStore.getTmdbApiKey()
        if (key.isBlank() || titleQuery.isBlank()) return@withContext emptyList()

        val imageBase = ensureImageBaseUrl(key)
        val endpoint = if (isTv) "https://api.themoviedb.org/3/search/tv" else "https://api.themoviedb.org/3/search/movie"
        val urlBuilder = endpoint.toHttpUrl().newBuilder()
            .addQueryParameter("query", titleQuery.trim())
            .addQueryParameter("language", language)
            .addQueryParameter("include_adult", "false")

        if (year != null) {
            urlBuilder.addQueryParameter(if (isTv) "first_air_date_year" else "year", year.toString())
        }

        val json = executeTmdbGet(urlBuilder.build().toString(), key) ?: return@withContext emptyList()
        val results = json.optJSONArray("results") ?: return@withContext emptyList()

        buildList {
            for (i in 0 until results.length().coerceAtMost(10)) {
                val obj = results.optJSONObject(i) ?: continue
                val id = obj.optInt("id", -1)
                if (id <= 0) continue
                val title = if (isTv) obj.optString("name") else obj.optString("title")
                val origTitle = if (isTv) obj.optString("original_name") else obj.optString("original_title")
                val dateStr = if (isTv) obj.optString("first_air_date") else obj.optString("release_date")
                val parsedYear = dateStr.take(4).toIntOrNull()
                val posterPath = obj.optString("poster_path").takeIf { it.isNotBlank() && it != "null" }
                val overview = obj.optString("overview").takeIf { it.isNotBlank() && it != "null" }
                val voteAvg = obj.optDouble("vote_average", -1.0).takeIf { it > 0.0 }?.toFloat()

                add(
                    TmdbCandidate(
                        tmdbId = id,
                        title = title.ifBlank { origTitle },
                        originalTitle = origTitle.takeIf { it.isNotBlank() },
                        year = parsedYear,
                        overview = overview,
                        posterPath = posterPath,
                        posterUrl = posterPath?.let { "${imageBase}w342$it" },
                        rating = voteAvg,
                        isTv = isTv
                    )
                )
            }
        }
    }

    suspend fun fetchDetails(
        tmdbId: Int,
        isTv: Boolean,
        language: String
    ): TmdbDetailResult? = withContext(Dispatchers.IO) {
        val key = secureKeyStore.getTmdbApiKey()
        if (key.isBlank()) return@withContext null

        val imageBase = ensureImageBaseUrl(key)
        val endpoint = if (isTv) {
            "https://api.themoviedb.org/3/tv/$tmdbId"
        } else {
            "https://api.themoviedb.org/3/movie/$tmdbId"
        }
        val url = endpoint.toHttpUrl().newBuilder()
            .addQueryParameter("language", language)
            .build()
            .toString()

        val obj = executeTmdbGet(url, key) ?: return@withContext null
        val title = (if (isTv) obj.optString("name") else obj.optString("title")).ifBlank {
            if (isTv) obj.optString("original_name") else obj.optString("original_title")
        }
        val dateStr = if (isTv) obj.optString("first_air_date") else obj.optString("release_date")
        val parsedYear = dateStr.take(4).toIntOrNull()
        val synopsis = obj.optString("overview").takeIf { it.isNotBlank() && it != "null" }
        val rating = obj.optDouble("vote_average", -1.0).takeIf { it > 0.0 }?.toFloat()
        val posterPath = obj.optString("poster_path").takeIf { it.isNotBlank() && it != "null" }

        val genres = buildList {
            val arr = obj.optJSONArray("genres")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val gName = arr.optJSONObject(i)?.optString("name")?.trim().orEmpty()
                    if (gName.isNotEmpty()) add(TmdbMatcher.mapTmdbGenreName(gName))
                }
            }
        }.distinct()

        val country = run {
            val prodCountries = obj.optJSONArray("production_countries")
            val firstProd = prodCountries?.optJSONObject(0)?.optString("name")?.takeIf { it.isNotBlank() }
            if (firstProd != null) {
                firstProd
            } else {
                val origCountries = obj.optJSONArray("origin_country")
                origCountries?.optString(0)?.takeIf { it.isNotBlank() }
            }
        }

        TmdbDetailResult(
            tmdbId = tmdbId,
            title = title,
            year = parsedYear,
            country = country,
            synopsis = synopsis,
            rating = rating,
            genres = genres,
            posterPath = posterPath,
            posterUrl = posterPath?.let { "${imageBase}w500$it" },
            isTv = isTv
        )
    }

    suspend fun downloadPosterLocally(
        prefix: String,
        entityId: Long,
        posterUrl: String,
        oldPosterPath: String?
    ): String? = withContext(Dispatchers.IO) {
        val destFile = File(postersDir, "${prefix}_tmdb_${entityId}_${System.currentTimeMillis()}.jpg")
        val ok = runCatching {
            val req = Request.Builder().url(posterUrl).get().build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use false
                val body = resp.body ?: return@use false
                body.byteStream().use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }
                destFile.exists() && destFile.length() > 0L
            }
        }.getOrDefault(false)

        if (!ok) {
            destFile.delete()
            return@withContext null
        }

        if (!oldPosterPath.isNullOrBlank()) {
            runCatching { File(oldPosterPath).delete() }
        }
        destFile.absolutePath
    }

    private suspend fun ensureImageBaseUrl(apiKey: String): String {
        cachedImageBaseUrl?.let { return it }
        val json = executeTmdbGet("https://api.themoviedb.org/3/configuration", apiKey)
        val base = json?.optJSONObject("images")?.optString("secure_base_url")
            ?.takeIf { it.startsWith("https://") }
            ?: "https://image.tmdb.org/t/p/"
        cachedImageBaseUrl = base
        return base
    }

    private suspend fun executeTmdbGet(url: String, apiKey: String): JSONObject? {
        // Enforce <= 10 requests/second rate limit (PRD v1.2 Section 5)
        rateLimiter.withLock {
            val now = System.currentTimeMillis()
            val wait = 110L - (now - lastRequestAtMs)
            if (wait > 0L) delay(wait)
            lastRequestAtMs = System.currentTimeMillis()
        }

        val isV4Bearer = apiKey.length > 60 && apiKey.contains('.')
        val finalUrl = if (isV4Bearer) {
            url
        } else {
            url.toHttpUrl().newBuilder().addQueryParameter("api_key", apiKey).build().toString()
        }

        val reqBuilder = Request.Builder()
            .url(finalUrl)
            .header("Accept", "application/json")
            .get()

        if (isV4Bearer) {
            reqBuilder.header("Authorization", "Bearer $apiKey")
        }

        return runCatching {
            okHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string() ?: return@use null
                JSONObject(body)
            }
        }.getOrNull()
    }
}

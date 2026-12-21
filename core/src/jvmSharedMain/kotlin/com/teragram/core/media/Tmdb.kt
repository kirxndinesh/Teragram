package com.teragram.core.media

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.security.MessageDigest

/** A film's or show's pictures and blurb from TMDB (MED-11, D-043). Paths are TMDB image paths. */
@Serializable
data class TmdbArt(val id: Int, val title: String, val poster: String? = null, val backdrop: String? = null, val overview: String = "")

/**
 * Looks titles up on TMDB, opt-in (MED-11). Only the cleaned title and year leave the device, never a
 * file name, path or anything from Telegram. Answers, misses included, and images are cached on disk,
 * so each title is asked about once (a miss again after a week).
 */
class Tmdb(private val cacheDir: File) {
    @Serializable
    private data class Entry(val art: TmdbArt? = null, val at: Long = 0)

    private val json = Json { ignoreUnknownKeys = true }
    private val indexFile = File(cacheDir, "tmdb.json")
    private val lock = Any()
    private val index: MutableMap<String, Entry> by lazy {
        runCatching { json.decodeFromString<Map<String, Entry>>(indexFile.readText()).toMutableMap() }.getOrElse { HashMap() }
    }

    /** The best match for [title] ([year] narrows it), or null. [key] is a TMDB v3 API key or v4 read token. */
    suspend fun art(title: String, year: Int?, show: Boolean, key: String): TmdbArt? {
        if (key.isBlank() || title.isBlank()) return null
        val cacheKey = "${if (show) "tv" else "movie"}|${title.lowercase()}|${year ?: ""}"
        synchronized(lock) { index[cacheKey] }?.let { e ->
            if (e.art != null || System.currentTimeMillis() - e.at < MISS_TTL_MS) return e.art
        }
        val found = withContext(Dispatchers.IO) { runCatching { search(title, year, show, key) }.getOrNull() } ?: return null
        val art = found.getOrNull()
        synchronized(lock) {
            index[cacheKey] = Entry(art, System.currentTimeMillis())
            runCatching { cacheDir.mkdirs(); indexFile.writeText(json.encodeToString(index.toMap())) }
        }
        return art
    }

    /** An image's bytes at TMDB [size] ("w500", "w1280"), from the disk cache when it's there. */
    suspend fun image(path: String, size: String): ByteArray? = withContext(Dispatchers.IO) {
        if (!PATH.matches(path) || !SIZE.matches(size)) return@withContext null
        val file = File(cacheDir, "tmdb-img/" + sha(size + path) + ".jpg")
        if (file.isFile) return@withContext file.readBytes()
        val body = get("https://image.tmdb.org/t/p/$size$path", MAX_IMAGE, IMAGE_TIMEOUT_MS) ?: return@withContext null
        file.parentFile.mkdirs()
        file.writeBytes(body)
        body
    }

    /** Result.success(null) when TMDB has no match; null when the call itself failed (try again later). */
    private fun search(title: String, year: Int?, show: Boolean, key: String): Result<TmdbArt?>? {
        val bearer = key.startsWith("eyJ")
        val q = buildString {
            append("query=").append(enc(title)).append("&include_adult=false")
            if (year != null) append(if (show) "&first_air_date_year=" else "&year=").append(year)
            if (!bearer) append("&api_key=").append(enc(key))
        }
        // D-063: TMDB's second address first. Some networks (Jio in India) send api.themoviedb.org to an
        // address that never answers; api.tmdb.org is the same API. The other is tried if this one fails.
        val body = API_HOSTS.firstNotNullOfOrNull { host ->
            get("https://$host/3/search/${if (show) "tv" else "movie"}?$q", MAX_ANSWER, ANSWER_TIMEOUT_MS, if (bearer) key else null)
        } ?: return null
        val first = json.parseToJsonElement(body.decodeToString()).jsonObject["results"]?.jsonArray?.firstOrNull()?.jsonObject
            ?: return Result.success(null)
        return Result.success(first.toArt(show))
    }

    private fun JsonObject.toArt(show: Boolean): TmdbArt? {
        val id = this["id"]?.jsonPrimitive?.intOrNull ?: return null
        fun str(k: String) = this[k]?.jsonPrimitive?.contentOrNull
        return TmdbArt(
            id = id, title = str(if (show) "name" else "title").orEmpty(),
            poster = str("poster_path")?.takeIf { PATH.matches(it) }, backdrop = str("backdrop_path")?.takeIf { PATH.matches(it) },
            overview = str("overview").orEmpty().take(MAX_OVERVIEW),
        )
    }

    /**
     * A GET with no redirects, bounded in time and size; null on any failure. HttpURLConnection, not
     * java.net.http: Android has no java.net.http, and the desktop app's trimmed Java runtime leaves it out,
     * so TMDB silently failed on both (D-063).
     */
    private fun get(url: String, maxBytes: Int, timeoutMs: Int, bearer: String? = null): ByteArray? {
        val conn = runCatching { URI.create(url).toURL().openConnection() as HttpURLConnection }.getOrNull() ?: return null
        // Per-read timeouts don't bound a server that trickles bytes: a watchdog cuts the whole request.
        val watchdog = java.util.Timer("tmdb", true).apply { schedule(object : java.util.TimerTask() { override fun run() = conn.disconnect() }, timeoutMs.toLong()) }
        return try {
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = timeoutMs
            conn.instanceFollowRedirects = false
            conn.setRequestProperty("Accept", "application/json")
            if (bearer != null) conn.setRequestProperty("Authorization", "Bearer $bearer")
            if (conn.responseCode != 200 || conn.contentLengthLong > maxBytes) return null
            conn.inputStream.use { it.readNBytes(maxBytes + 1) }.takeIf { it.size <= maxBytes }
        } catch (_: Exception) {
            null
        } finally {
            watchdog.cancel()
            conn.disconnect()
        }
    }

    private fun enc(s: String) = URLEncoder.encode(s, Charsets.UTF_8)
    private fun sha(s: String) = MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

    companion object {
        /** TMDB's attribution, shown wherever its data is used (its terms require it). */
        const val ATTRIBUTION = "This product uses the TMDB API but is not endorsed or certified by TMDB."
        private const val MISS_TTL_MS = 7L * 24 * 60 * 60 * 1000
        private const val MAX_IMAGE = 8 * 1024 * 1024
        private const val MAX_ANSWER = 512 * 1024
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val ANSWER_TIMEOUT_MS = 15_000
        private const val IMAGE_TIMEOUT_MS = 30_000
        private const val MAX_OVERVIEW = 2_000
        private val PATH = Regex("^/[A-Za-z0-9_-]{1,64}\\.(jpg|png)$")
        private val SIZE = Regex("^(w\\d{2,4}|original)$")
        private val API_HOSTS = listOf("api.tmdb.org", "api.themoviedb.org")
    }
}

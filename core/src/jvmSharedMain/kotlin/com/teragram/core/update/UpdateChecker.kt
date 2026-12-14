package com.teragram.core.update

import com.teragram.core.log.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Asks GitHub whether a newer release exists (APP updater). It only reads the public "latest
 * release" page of [repo]: no identifiers, no analytics, nothing downloaded or installed. The app
 * shows a notice and opens the release page; installing stays the user's step until releases are
 * signed (PLAN Phase 6).
 */
class UpdateChecker(private val repo: String, private val currentVersion: String) {
    val enabled: Boolean get() = repo.isNotEmpty()

    suspend fun check(): Result<ReleaseInfo?> = withContext(Dispatchers.IO) {
        if (!enabled) return@withContext Result.success(null)
        runCatching {
            val conn = URL("https://api.github.com/repos/$repo/releases/latest").openConnection() as HttpURLConnection
            // Per-read timeouts don't bound a server that trickles bytes: cut the whole check at 30 s.
            val watchdog = java.util.Timer("update-check", true).apply { schedule(object : java.util.TimerTask() { override fun run() = conn.disconnect() }, 30_000) }
            try {
                conn.connectTimeout = 10_000
                conn.readTimeout = 10_000
                conn.instanceFollowRedirects = false
                // A generic name only: nothing that identifies the user or the device (RULES.md §3).
                conn.setRequestProperty("User-Agent", "Teragram-update-check")
                conn.setRequestProperty("Accept", "application/vnd.github+json")
                when (conn.responseCode) {
                    200 -> {
                        val body = conn.inputStream.use { it.readNBytes(MAX_BYTES + 1) }
                        if (body.size > MAX_BYTES) error("Release info too large")
                        Releases.newerRelease(body.decodeToString(), repo, currentVersion)
                    }
                    404 -> null // no releases yet
                    else -> error("HTTP ${conn.responseCode}")
                }
            } finally {
                watchdog.cancel()
                conn.disconnect()
            }
        }.onFailure { AppLog.warn("update", "check failed: ${it.javaClass.simpleName}") }
    }

    companion object {
        private const val MAX_BYTES = 256 * 1024
        /** At most one automatic check a day. */
        const val EVERY_MS = 24 * 60 * 60 * 1000L
    }
}

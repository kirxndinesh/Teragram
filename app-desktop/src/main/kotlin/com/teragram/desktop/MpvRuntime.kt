package com.teragram.desktop

import com.teragram.core.log.AppLog
import java.io.File
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/**
 * mpv's native libraries, loaded once per run in the background (D-054).
 *
 * Left to itself, mediamp copies its ~50 MB of libraries into a new temp folder on every launch and
 * never removes it; macOS then checks every new library file, which took 4 to 10 s each start (seen
 * on the owner's Mac, 2026-12-16). Here they are copied once into the app's data folder and loaded
 * from there on later runs. A folder without its "complete" mark (a copy cut short) is copied again,
 * and a new mediamp version gets a folder of its own.
 */
object MpvRuntime {
    private val ready = CompletableFuture<Unit>()
    @Volatile private var started = false

    /** Starts loading in the background. Call once, before any player is made. */
    fun warmUp(dataDir: File) {
        started = true
        Thread({
            try {
                prepare(dataDir)
            } catch (e: Throwable) {
                // mediamp falls back to its own temp folder when the first player is made.
                AppLog.info("player", "mpv warm-up failed: ${e::class.simpleName}")
            } finally {
                ready.complete(Unit)
            }
        }, "teragram-mpv-warmup").apply { isDaemon = true }.start()
    }

    /** Waits (off the UI thread) for a warm-up in progress, so a player never starts a second load beside it. */
    fun awaitReady() {
        if (started) runCatching { ready.get(2, TimeUnit.MINUTES) }
    }

    private fun prepare(dataDir: File) {
        val asked = System.currentTimeMillis()
        val dir = File(dataDir, "mpv-runtime/${versionKey()}")
        val complete = File(dir, ".complete")
        val fresh = !complete.isFile
        if (fresh && dir.exists()) dir.deleteRecursively()
        // Copies the libraries in when they aren't there yet, then loads them in place.
        org.openani.mediamp.mpv.MPVHandle.setRuntimeLibraryDirectory(dir.absolutePath, true)
        if (fresh) complete.writeText("")
        org.openani.mediamp.mpv.MPVHandle(Unit).close()
        AppLog.info("player", "mpv loaded in ${System.currentTimeMillis() - asked} ms${if (fresh) " (first run: copied)" else ""}")
        removeOldVersions(dir)
    }

    /** The mediamp build in use: its jar's name and size, so an update never loads the old libraries. */
    private fun versionKey(): String {
        val jar = runCatching { File(org.openani.mediamp.mpv.MPVHandle::class.java.protectionDomain.codeSource.location.toURI()) }.getOrNull()
        val raw = if (jar != null && jar.isFile) "${jar.nameWithoutExtension}-${jar.length()}" else "dev"
        return (raw + "-" + System.getProperty("os.arch")).replace(Regex("[^A-Za-z0-9._-]"), "_")
    }

    private fun removeOldVersions(current: File) {
        current.parentFile?.listFiles()?.filter { it.isDirectory && it != current }?.forEach { it.deleteRecursively() }
    }
}

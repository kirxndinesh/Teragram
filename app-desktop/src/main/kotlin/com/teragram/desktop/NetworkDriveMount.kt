package com.teragram.desktop

import com.teragram.core.dav.DriveAddress
import com.teragram.core.log.AppLog
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Puts the Drive in Finder (D-050). The app's WebDAV server does the work; this mounts its address
 * as a folder named "Teragram" in the home folder, which opens straight to the Drive's folders
 * (owner's choice, 2026-12-15: no "127.0.0.1" server entry, no extra level). `nobrowse` keeps the
 * server entry out of Finder's sidebar and the drive out of Spotlight; the user drags the folder
 * into the sidebar once to keep it there. The mount itself goes through [NetFs], which takes the
 * drive's password in memory.
 *
 * The folder exists only while the app runs: it is removed (when empty) on eject, so nothing can
 * be saved into a plain folder that a later mount would hide. A ~/Teragram the user made
 * themselves, with files in it, is never mounted over: the drive then mounts under Locations.
 * Windows has the same server but no mount yet (a gap in PLAN).
 */
object NetworkDriveMount {
    val supported: Boolean = System.getProperty("os.name").lowercase().contains("mac")

    /** Where the drive is mounted: ~/Teragram. */
    // The home folder resolved once (`mount` prints real paths); never the mount itself, which could hang if dead.
    val folder: File = File(File(System.getProperty("user.home")).canonicalFile, "Teragram")

    /**
     * Mounts [address]; returns where, or null. Blocks while macOS mounts, so call it off the UI thread.
     * The password goes to macOS in memory ([NetFs]), never on a command line or in the address.
     */
    fun mount(address: DriveAddress): File? {
        if (!supported) return null
        val url = address.url
        cleanUp(keep = url)
        mountedAt(url)?.let { return it }
        val home = folderUsable()
        if (home) folder.mkdirs() else AppLog.info("network-drive", "~/Teragram holds other files; mounting under Locations instead")
        val started = System.currentTimeMillis()
        val status = runCatching { NetFs.mount(url, address.user, address.password, if (home) folder else null) }.getOrElse { -1 }
        val took = (System.currentTimeMillis() - started) / 1000
        val at = mountedAt(url)
        if (at == null) AppLog.warn("network-drive", "mount failed (NetFS $status) after ${took}s") else AppLog.info("network-drive", "mounted in ${took}s")
        return at
    }

    /**
     * Ejects the drive at [url], if it is mounted. Never waits more than [seconds]: quitting must
     * not hang on a mount macOS is slow to let go of.
     */
    fun unmount(url: String, seconds: Long = 20) {
        if (!supported) return
        val job = Thread({ mountedAt(url)?.let { eject(it) } }, "teragram-eject").apply { isDaemon = true; start() }
        job.join(seconds * 1000)
        if (job.isAlive) AppLog.warn("network-drive", "eject still running after ${seconds}s; quitting anyway")
    }

    /** Opens the mounted drive in a Finder window. */
    fun reveal(url: String): Boolean {
        val at = mountedAt(url) ?: return false
        return run(listOf("open", at.path), 10)
    }

    /** ~/Teragram can be used when it doesn't exist, is empty, or is a drive this app left mounted. */
    private fun folderUsable(): Boolean {
        if (!folder.exists()) return true
        if (!folder.isDirectory) return false
        if (webdavMounts().any { it.second == folder }) return false
        // Finder may leave its own .DS_Store in an empty folder.
        return folder.list()?.all { it == ".DS_Store" || it == ".localized" } == true
    }

    /**
     * Ejects drives a previous run left mounted (after a crash): their server is gone, so Finder
     * would show a drive that hangs when opened.
     */
    private fun cleanUp(keep: String) {
        webdavMounts().filter { (source, _) -> val s = norm(source); s.startsWith("http://127.0.0.1:") && s.endsWith("/teragram") && s != norm(keep) }
            .forEach { (_, at) -> eject(at) }
    }

    private fun mountedAt(url: String): File? = webdavMounts().firstOrNull { norm(it.first) == norm(url) }?.second

    /** `mount` may print the address without its trailing slash, or with the host in another case. */
    private fun norm(url: String) = url.trim().trimEnd('/').lowercase()

    /** Lines of `mount` such as "http://127.0.0.1:1234/abc/Teragram/ on /Users/me/Teragram (webdav, …)". */
    private fun webdavMounts(): List<Pair<String, File>> {
        val out = output(listOf("/sbin/mount")) ?: return emptyList()
        return out.lines().filter { "(webdav" in it }.mapNotNull { line ->
            val on = line.indexOf(" on ")
            val paren = line.lastIndexOf(" (")
            if (on <= 0 || paren <= on) null else line.substring(0, on) to File(line.substring(on + 4, paren))
        }
    }

    private fun eject(at: File) {
        if (!at.path.startsWith("/Volumes/") && at != folder) return
        if (!run(listOf("/usr/sbin/diskutil", "unmount", at.path), 8)) run(listOf("/usr/sbin/diskutil", "unmount", "force", at.path), 8)
        // The empty ~/Teragram stays: a Finder sidebar shortcut keeps pointing at it between runs.
        // Nothing here touches the path after unmounting: while macOS is still taking a WebDAV
        // mount down, a lookup on it can block for good (seen live, 2026-12-15).
    }

    private fun run(cmd: List<String>, seconds: Long): Boolean = runCatching {
        val p = ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start()
        if (!p.waitFor(seconds, TimeUnit.SECONDS)) { p.destroyForcibly(); false } else p.exitValue() == 0
    }.getOrDefault(false)

    private fun output(cmd: List<String>): String? = runCatching {
        val p = ProcessBuilder(cmd).redirectErrorStream(true).start()
        val text = p.inputStream.bufferedReader().readText()
        p.waitFor(10, TimeUnit.SECONDS)
        text
    }.getOrNull()
}

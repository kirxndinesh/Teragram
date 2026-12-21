package com.teragram.core.dav

import com.teragram.core.drive.DriveState
import com.teragram.core.drive.Node
import com.teragram.core.drive.NodeIds
import com.teragram.core.drive.Op
import com.teragram.core.store.JsonStore
import com.teragram.core.stream.ByteSource
import com.teragram.core.stream.LocalFileSource
import com.teragram.core.transfer.Transfer
import com.teragram.core.transfer.TransferStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermissions

/** What the network drive needs from the Drive (an adapter over DriveService, or a fake in tests). */
interface DavDrive {
    val state: StateFlow<DriveState>
    /** Ops saved locally but not yet confirmed by Telegram. */
    val pending: StateFlow<Int>
    fun ready(): Boolean
    suspend fun submit(op: Op): Boolean
    suspend fun createFolder(parentId: String, name: String): String?
    fun open(node: Node): ByteSource
}

/** What the network drive needs from the transfer queue. */
interface DavUploads {
    val items: StateFlow<List<Transfer>>
    suspend fun upload(file: File, folderId: String): Transfer
    suspend fun cancel(id: String)
}

/** A file Finder copied in, kept in the private cache until Telegram has it (D-050). */
@Serializable
data class InboxFile(
    val id: String,
    val parent: String,
    val name: String,
    val size: Long,
    val stagedAt: Long,
    val writtenAt: Long,
    val transferId: String = "",
    val nodeId: String = "",
    /** A Drive file this one replaces (Finder's "Replace"); it goes to the Trash after the upload. */
    val replaces: String = "",
)

/**
 * The Drive as Finder sees it (D-050), and the upload cache behind it.
 *
 * - Browsing lists the Drive's folders and files; Vaults and the Trash are left out.
 * - Opening a file streams it from Telegram (or from an offline copy).
 * - A file copied in is written to a private cache and shows in Finder at once. Uploads then run
 *   one at a time; a cached file is removed only after Telegram has the file's record, so a crash
 *   or a lost connection never loses a copy (RULES.md §2).
 * - Delete moves things to Teragram's Trash, where they can be restored; nothing is deleted for good.
 */
class DriveDav(
    private val drive: DavDrive,
    private val uploads: DavUploads,
    accountDir: File,
    private val clock: () -> Long = System::currentTimeMillis,
) : DavBackend {
    private val dir = File(accountDir, "drive-inbox")
    private val store = JsonStore(File(accountDir, "drive-inbox.json"), ListSerializer(InboxFile.serializer())) { emptyList() }
    private val lock = Any()
    private var files: List<InboxFile> = store.read()
    /** Records being written by a PUT, or being handed to the queue: neither may start while the other runs. */
    private val busy = HashSet<String>()
    @Volatile private var closed = false
    /** Paths Finder holds a write lock on, and since when (locks Finder never released expire). */
    private val locks = java.util.concurrent.ConcurrentHashMap<String, Long>()

    init {
        sweepOrphans()
    }

    /** Cached files waiting for or in upload, newest state, for the app's own display. */
    val waiting: List<InboxFile> get() = synchronized(lock) { files }.filter { !DavNames.temp(it.name) }

    private sealed interface Target {
        data object Root : Target
        data class Item(val node: Node) : Target
        data class Cached(val file: InboxFile) : Target
    }

    private data class Row(val name: String, val node: Node? = null, val cached: InboxFile? = null)

    // ---- Browsing ----

    private fun visible(state: DriveState, folderId: String): List<Node> =
        state.children(folderId).filter { it.trashedAt == null && it.vault == null && (it.folder || it.parts.isNotEmpty()) }

    private fun rows(state: DriveState, folderId: String): List<Row> {
        val cached = synchronized(lock) { files }.filter { it.parent == folderId && state.nodes[it.nodeId] == null }
        val cachedNames = cached.map { it.name.lowercase() }.toSet()
        // Every record, not only those still uploading: until the old version is in the Trash, Finder must not see both.
        val replaced = synchronized(lock) { files }.map { it.replaces }.filter { it.isNotEmpty() }.toSet()
        val nodes = DavNames.listing(visible(state, folderId).filter { it.id !in replaced })
            .filter { (name, _) -> name.lowercase() !in cachedNames }
        return nodes.map { (name, n) -> Row(name, node = n) } + cached.map { Row(it.name, cached = it) }
    }

    private fun resolve(path: List<String>): Target? {
        val state = drive.state.value
        var folder = DriveState.ROOT
        var target: Target = Target.Root
        path.forEachIndexed { i, seg ->
            if (target is Target.Cached) return null
            if (target is Target.Item && !(target as Target.Item).node.folder) return null
            val row = rows(state, folder).firstOrNull { it.name == seg } ?: return null
            target = row.node?.let { Target.Item(it) } ?: Target.Cached(row.cached!!)
            if (row.node?.folder == true) folder = row.node.id
            if (i == path.lastIndex) return target
        }
        return target
    }

    private fun folderId(t: Target?): String? = when (t) {
        Target.Root -> DriveState.ROOT
        is Target.Item -> t.node.id.takeIf { t.node.folder }
        else -> null
    }

    override fun available() = drive.ready()

    override fun stat(path: List<String>): DavItem? = when (val t = resolve(path)) {
        null -> null
        Target.Root -> DavItem("", collection = true)
        is Target.Item -> item(path.last(), t.node)
        is Target.Cached -> DavItem(path.last(), false, t.file.size, t.file.writtenAt, "c-${t.file.id}-${t.file.size}")
    }

    private fun item(name: String, n: Node) =
        DavItem(name, n.folder, if (n.folder) 0 else n.size, n.addedAt, if (n.folder) "" else "${n.id}-${n.size}", n.mime)

    override fun list(path: List<String>): List<DavItem>? {
        val folder = folderId(resolve(path)) ?: return null
        return rows(drive.state.value, folder).map { r ->
            r.node?.let { item(r.name, it) } ?: r.cached!!.let { DavItem(r.name, false, it.size, it.writtenAt, "c-${it.id}-${it.size}") }
        }
    }

    override fun open(path: List<String>): ByteSource? = when (val t = resolve(path)) {
        is Target.Item -> if (t.node.folder) null else drive.open(t.node)
        is Target.Cached -> cachedFile(t.file).takeIf { it.isFile }?.let { LocalFileSource(it) }
        else -> null
    }


    // ---- Changes ----

    override fun put(path: List<String>, body: InputStream): Int {
        if (closed) return 503
        if (path.isEmpty()) return 405
        val parent = folderId(resolve(path.dropLast(1))) ?: return 409
        val name = path.last()
        val existing = resolve(path)
        val now = clock()
        val record = when (existing) {
            is Target.Item -> if (existing.node.folder) return 405 else InboxFile(NodeIds.new(), parent, name, 0, now, now, replaces = existing.node.id)
            // Already handed to the upload queue: its bytes are fixed now.
            is Target.Cached -> if (existing.file.transferId.isNotEmpty()) return 423 else existing.file
            else -> InboxFile(NodeIds.new(), parent, name, 0, now, now)
        }
        // Checked again under the lock: the upload may have started since the lookup above.
        val claimed = synchronized(lock) {
            val current = files.firstOrNull { it.id == record.id }
            if ((current != null && current.transferId.isNotEmpty()) || record.id in busy) false else { busy += record.id; true }
        }
        if (!claimed) return 423
        try {
            return write(record, existing is Target.Cached, name, body)
        } finally {
            synchronized(lock) { busy -= record.id }
        }
    }

    private fun write(record: InboxFile, overwrite: Boolean, name: String, body: InputStream): Int {
        val home = File(dir, record.id).apply { mkdirs(); ownerOnly(this, "rwx------") }
        val incoming = File(home, ".incoming-${NodeIds.new()}")
        val size = try {
            Files.newOutputStream(incoming.toPath()).use { out -> body.copyTo(out, 1 shl 20) }
            ownerOnly(incoming, "rw-------")
            incoming.length()
        } catch (e: IOException) {
            incoming.delete()
            if (!overwrite) home.delete()
            return if (e.message?.contains("space", true) == true) 507 else 500
        }
        val dest = File(home, name)
        try {
            Files.move(incoming.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (e: IOException) {
            incoming.delete()
            if (!overwrite) home.delete()
            return 500
        }
        edit { list ->
            val saved = (list.firstOrNull { it.id == record.id } ?: record).copy(size = size, writtenAt = clock())
            list.filter { it.id != record.id } + saved
        }
        com.teragram.core.log.AppLog.info("drive-inbox", "cached ${record.id}, $size bytes")
        return if (overwrite) 204 else 201
    }

    override fun mkcol(path: List<String>): Int {
        if (path.isEmpty()) return 405
        // A hidden folder at the top would become a Telegram channel. Inside a folder it is real data:
        // refusing it stopped Finder copies of project folders with "you don't have permission" (D-050).
        if (path.size == 1 && DavNames.hidden(path.last())) return 403
        if (resolve(path) != null) return 405
        val parent = folderId(resolve(path.dropLast(1))) ?: return 409
        return if (runBlocking { drive.createFolder(parent, path.last()) } != null) 201 else 500
    }

    override fun move(from: List<String>, to: List<String>, overwrite: Boolean): Int {
        if (from.isEmpty() || to.isEmpty()) return 403
        val source = resolve(from) ?: return 404
        val parentTarget = resolve(to.dropLast(1))
        val parent = folderId(parentTarget) ?: return 409
        val newName = to.last()
        if (DavNames.clutter(newName)) return 403
        if (source is Target.Item && source.node.folder && to.size == 1 && DavNames.hidden(newName)) return 403
        val existing = resolve(to)
        if (existing == source) return 204
        if (source is Target.Item && source.node.folder && (parent == source.node.id || isInside(parent, source.node.id))) return 403
        // A safe save renames its temp file over the real one: the old version stays until the new
        // one has uploaded, then goes to the Trash (as a Finder "Replace" does).
        val replacing = (existing as? Target.Item)?.node?.takeIf { !it.folder && source is Target.Cached }
        if (existing != null) {
            if (!overwrite) return 412
            if (replacing == null && delete(to) != 204) return 409
        }
        when (source) {
            is Target.Item -> runBlocking {
                if (source.node.parent != parent) drive.submit(Op.Move(source.node.id, parent))
                if (from.last() != newName) drive.submit(Op.Rename(source.node.id, newName))
            }
            is Target.Cached -> {
                if (source.file.transferId.isNotEmpty()) return 423
                val home = File(dir, source.file.id)
                if (!File(home, source.file.name).renameTo(File(home, newName))) return 500
                edit { list -> list.map { if (it.id == source.file.id) it.copy(parent = parent, name = newName, replaces = replacing?.id ?: it.replaces, writtenAt = clock()) else it } }
            }
            Target.Root -> return 403
        }
        return if (existing != null) 204 else 201
    }

    private fun isInside(id: String, ancestor: String): Boolean {
        val state = drive.state.value
        var cur = state[id]
        var guard = 0
        while (cur != null && guard++ < 512) {
            if (cur.id == ancestor) return true
            cur = cur.parent?.let(state::get)
        }
        return false
    }

    override fun delete(path: List<String>): Int = when (val t = resolve(path)) {
        null -> 404
        Target.Root -> 403
        // To Teragram's Trash, never for good (RULES.md §2). A false submit is still saved and sent later.
        is Target.Item -> { runBlocking { drive.submit(Op.Trash(t.node.id, clock())) }; 204 }
        is Target.Cached -> {
            if (t.file.transferId.isNotEmpty()) runBlocking { uploads.cancel(t.file.transferId) }
            drop(t.file)
            204
        }
    }

    override fun locked(path: List<String>, held: Boolean) {
        val key = path.joinToString("/")
        if (held) locks[key] = clock() else locks.remove(key)
    }

    // ---- The upload cache ----

    /** Checks the cache every second: settles finished uploads, then starts the next one. */
    fun start(scope: CoroutineScope): Job {
        return scope.launch {
            while (true) {
                runCatching { step() }.onFailure { com.teragram.core.log.AppLog.warn("drive-inbox", "step failed: ${it.javaClass.simpleName}") }
                delay(STEP_MS)
            }
        }
    }

    /** One pass; public for tests. */
    suspend fun step() {
        if (!drive.ready()) return
        val now = clock()
        val transfers = uploads.items.value.associateBy { it.id }
        for (f in synchronized(lock) { files }) {
            if (f.transferId.isEmpty()) {
                // Telegram can't store an empty file: one nobody wrote to for a day is let go. Nothing
                // with bytes in it is ever removed here; it uploads, or stays until someone deletes it.
                if (f.size == 0L && now - f.writtenAt > STALE_MS && !isLocked(f)) drop(f)
                continue
            }
            val t = transfers[f.transferId] ?: continue
            when (t.status) {
                TransferStatus.Done -> {
                    // Remove the cached copy only once Telegram has the file's record (not just our outbox).
                    val node = drive.state.value[f.nodeId]
                    if (node != null && (t.error == null || drive.pending.value == 0)) {
                        if (f.replaces.isNotEmpty() && drive.state.value[f.replaces]?.trashedAt == null) drive.submit(Op.Trash(f.replaces, clock()))
                        drop(f)
                        com.teragram.core.log.AppLog.info("drive-inbox", "uploaded ${f.id}, cache copy removed")
                    }
                }
                TransferStatus.Cancelled -> drop(f)
                else -> {}
            }
        }
        // One at a time (owner, D-050): the next file starts when the last one has finished.
        val current = synchronized(lock) { files }
        if (current.any { it.transferId.isNotEmpty() && transfers[it.transferId]?.active == true }) return
        // Claimed under the lock, so a PUT can't rewrite the file while it is handed over (it gets 423).
        val next = synchronized(lock) {
            files.sortedBy { it.stagedAt }.firstOrNull { f ->
                f.transferId.isEmpty() && f.size > 0 && f.id !in busy && !DavNames.temp(f.name) &&
                    now - f.writtenAt >= (if (DavNames.hidden(f.name)) HIDDEN_SETTLE_MS else SETTLE_MS) &&
                    !isLocked(f) && cachedFile(f).length() == f.size
            }?.also { busy += it.id }
        } ?: return
        try {
            val target = destination(next.parent)
            val t = uploads.upload(cachedFile(next), target)
            edit { list -> list.map { if (it.id == next.id) it.copy(transferId = t.id, nodeId = t.nodeId, parent = target) else it } }
        } finally {
            synchronized(lock) { busy -= next.id }
        }
    }

    /** Where a cached file goes: its folder, or "Recovered" if that folder went away meanwhile (RULES.md §2). */
    private suspend fun destination(parent: String): String {
        val state = drive.state.value
        if (parent == DriveState.ROOT) return parent
        val folder = state[parent]
        if (folder != null && folder.folder && !state.isTrashed(parent) && state.vaultOf(parent) == null) return parent
        state.children(DriveState.ROOT).firstOrNull { it.folder && it.name == RECOVERED && it.trashedAt == null && it.vault == null }?.let { return it.id }
        return drive.createFolder(DriveState.ROOT, RECOVERED) ?: DriveState.ROOT
    }

    /**
     * Sign-out removes this account's folder. Files still waiting are handed to [deliver] (the
     * Downloads folder) first, so signing out never loses a copy that hasn't reached Telegram.
     */
    fun rescue(deliver: (File, String) -> Unit): Rescue {
        closed = true
        var moved = 0
        var failed = 0
        for (f in synchronized(lock) { files }) {
            val file = cachedFile(f)
            if (file.isFile && file.length() > 0) runCatching { deliver(file, f.name) }.onSuccess { moved++ }.onFailure { failed++ }
        }
        return Rescue(moved, failed)
    }

    data class Rescue(val moved: Int, val failed: Int)

    /** Sign-out: no more files are taken in. */
    fun close() { closed = true }

    /** The cache folder, to keep aside when a rescue failed. */
    val cacheDir: File get() = dir

    private fun isLocked(f: InboxFile): Boolean {
        val now = clock()
        locks.entries.removeIf { now - it.value > LOCK_EXPIRY_MS }
        return locks.keys.any { k -> (resolve(k.split('/')) as? Target.Cached)?.file?.id == f.id }
    }

    private fun cachedFile(f: InboxFile) = File(File(dir, f.id), f.name)

    private fun drop(f: InboxFile) {
        // Only ever inside the cache, by an id this class made.
        if (f.id.all { it.isLetterOrDigit() } && f.id.isNotEmpty()) File(dir, f.id).deleteRecursively()
        edit { list -> list.filter { it.id != f.id } }
    }

    /**
     * Cache folders with no record: a crash between saving the file and recording it, or a record
     * list that couldn't be read. A whole file is never thrown away: it uploads to /Recovered.
     * Only half-written ".incoming-" files (whose copy Finder saw fail) are removed.
     */
    private fun sweepOrphans() {
        val known = synchronized(lock) { files }.map { it.id }.toSet()
        dir.listFiles()?.forEach { home ->
            if (home.name in known || !home.isDirectory || !home.name.all { c -> c.isLetterOrDigit() }) return@forEach
            home.listFiles()?.filter { it.name.startsWith(".incoming-") }?.forEach { it.delete() }
            val kept = home.listFiles()?.filter { it.isFile && it.length() > 0 }.orEmpty()
            if (kept.size == 1) {
                val f = kept.single()
                val now = clock()
                // No folder known: destination() sends it to /Recovered.
                edit { it + InboxFile(home.name, parent = "", name = f.name, size = f.length(), stagedAt = now, writtenAt = now) }
                com.teragram.core.log.AppLog.info("drive-inbox", "recovered ${home.name}, ${f.length()} bytes")
            } else if (kept.isEmpty()) home.deleteRecursively()
        }
    }

    private fun edit(change: (List<InboxFile>) -> List<InboxFile>) = synchronized(lock) {
        files = change(files)
        store.write(files)
    }

    private fun ownerOnly(f: File, perms: String) {
        runCatching { Files.setPosixFilePermissions(f.toPath(), PosixFilePermissions.fromString(perms)) }
    }

    companion object {
        const val RECOVERED = "Recovered"
        const val STEP_MS = 1_000L
        /** Finder writes a file in a few requests; wait this long after the last one. */
        const val SETTLE_MS = 3_000L
        /** Empty files nobody touched for a day are let go (Telegram can't store them). */
        const val STALE_MS = 24 * 60 * 60_000L
        /** Hidden files wait longer: a safe save renames its temp file within this time. */
        const val HIDDEN_SETTLE_MS = 60_000L
        const val LOCK_EXPIRY_MS = 10 * 60_000L
    }
}

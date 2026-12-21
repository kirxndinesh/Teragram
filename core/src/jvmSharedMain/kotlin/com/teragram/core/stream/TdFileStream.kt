package com.teragram.core.stream

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.IOException
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Decides which open stream of a file may steer TDLib's download. TDLib keeps one download per
 * file and the last request wins, so only the newest stream (the player's current position) may
 * re-aim it. Older streams, left behind by a seek, just wait until they're closed.
 */
class DownloadOwners {
    private val next = AtomicLong()
    private val owner = ConcurrentHashMap<Int, Long>()

    fun claim(fileId: Int): Long = next.incrementAndGet().also { owner[fileId] = it }

    /** True for the newest stream; also lets a surviving stream take over once the newest closed. */
    fun mayReaim(fileId: Int, ticket: Long): Boolean =
        owner[fileId] == ticket || owner.putIfAbsent(fileId, ticket) == null

    /** Makes [ticket] the stream that steers [fileId]'s download. */
    fun take(fileId: Int, ticket: Long) {
        owner[fileId] = ticket
    }

    fun release(fileId: Int, ticket: Long) {
        owner.remove(fileId, ticket)
    }
}

/**
 * Reads a Telegram file while TDLib is still downloading it, from any position.
 *
 * Reads block the calling thread (a loopback-server worker or a player's loader) until the bytes
 * are on disk. A read outside what TDLib has re-aims its download at that byte, so a seek costs
 * about one round trip instead of downloading everything before it (ARCHITECTURE.md §6).
 * One instance per open connection; [close] it when the player lets go, which also unblocks a
 * waiting [read].
 *
 * With [claimOnRead], a read that has to wait takes the download over once, when it starts
 * waiting, instead of only the newest stream steering it. The network drive (D-050) needs this:
 * Finder keeps a long read of a file open in the background while it asks for small pieces
 * elsewhere for previews, and with newest-wins those pieces waited behind it until they timed out.
 * Players keep newest-wins, which is what a seek needs.
 */
class TdFileStream(
    private val files: RemoteFiles,
    private val fileId: Int,
    scope: CoroutineScope,
    private val owners: DownloadOwners,
    private val claimOnRead: Boolean = false,
) : ByteSource {
    private val lock = Object()
    private val ticket = owners.claim(fileId)

    @Volatile private var state: FileState? = null
    @Volatile private var closed = false
    private var raf: RandomAccessFile? = null
    private var rafPath: String = ""

    private val updates: Job = scope.launch(start = CoroutineStart.UNDISPATCHED) {
        files.fileStates(fileId).collect { absorb(it) }
    }

    init {
        val initial = runBlocking { files.fileState(fileId) }
        if (initial == null) {
            close()
            throw IOException("File $fileId is not available")
        }
        absorb(initial)
    }

    override val size: Long get() = state?.size ?: 0

    private fun absorb(s: FileState) {
        synchronized(lock) {
            val keepPath = s.path.ifEmpty { state?.path.orEmpty() }
            state = s.copy(path = keepPath)
            lock.notifyAll()
        }
    }

    override fun read(position: Long, buffer: ByteArray, offset: Int, length: Int): Int =
        read(position, buffer, offset, length, timeoutMs = 60_000)

    /**
     * Reads up to [length] bytes at [position]. Returns at least 1, or -1 at the end of the file.
     * Throws [IOException] when closed, or if nothing arrives within [timeoutMs].
     */
    fun read(position: Long, buffer: ByteArray, offset: Int, length: Int, timeoutMs: Long): Int {
        if (length == 0) return 0
        val deadline = System.currentTimeMillis() + timeoutMs
        var reaimedAt = -1L
        var claimed = false
        while (true) {
            if (closed) throw IOException("Stream closed")
            val s = state ?: throw IOException("No file state")
            val w = s.toWindow()
            if (w.isEndOfFile(position)) return -1

            var readable = w.readableAt(position)
            if (readable == 0L) {
                // Bytes may be on disk outside TDLib's current stretch (watched earlier).
                readable = runBlocking { files.downloadedPrefixSize(fileId, position) }
            }
            if (readable > 0 && s.path.isNotEmpty()) {
                val n = readFromDisk(s.path, position, buffer, offset, minOf(length.toLong(), readable).toInt())
                if (n > 0) return n
                // The file on disk is shorter than reported; wait for TDLib to catch up.
            } else if (w.needsReaim(position) && reaimedAt != position && (claimOnRead && !claimed || owners.mayReaim(fileId, ticket))) {
                if (claimOnRead && !claimed) { owners.take(fileId, ticket); claimed = true }
                com.teragram.core.log.AppLog.info("stream", "download re-aimed at byte $position")
                runBlocking { files.downloadFrom(fileId, position) }?.let(::absorb)
                reaimedAt = position
                continue
            }

            val left = deadline - System.currentTimeMillis()
            if (left <= 0) throw IOException("Timed out waiting for Telegram at byte $position")
            synchronized(lock) {
                if (!closed && state === s) lock.wait(minOf(left, 500))
            }
            // Quiet and not downloading after a wait: allow one more re-aim at the same spot.
            if (state === s && !s.active) reaimedAt = -1
        }
    }

    private fun readFromDisk(path: String, position: Long, buffer: ByteArray, offset: Int, length: Int): Int {
        synchronized(this) {
            if (closed) throw IOException("Stream closed")
            if (raf == null || rafPath != path) {
                raf?.close()
                raf = RandomAccessFile(path, "r")
                rafPath = path
            }
            val f = raf!!
            f.seek(position)
            return f.read(buffer, offset, length).coerceAtLeast(0)
        }
    }

    override fun close() {
        if (closed) return
        closed = true
        owners.release(fileId, ticket)
        updates.cancel()
        synchronized(lock) { lock.notifyAll() }
        synchronized(this) {
            raf?.close()
            raf = null
        }
    }
}

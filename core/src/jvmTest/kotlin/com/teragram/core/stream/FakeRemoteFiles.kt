package com.teragram.core.stream

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import java.io.File
import java.util.TreeMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Models TDLib's file download the way streaming depends on it:
 * - one download per file, and the last `downloadFrom` wins;
 * - bytes already downloaded stay on disk (seek back is free);
 * - the current download fills forward at [bytesPerTick] every [tickMs];
 * - every change is published as an update.
 *
 * The bytes really live in [source]; the fake only controls which of them count as downloaded.
 */
class FakeRemoteFiles(
    private val source: File,
    @Volatile var bytesPerTick: Long,
    tickMs: Long = 10,
) : RemoteFiles, AutoCloseable {
    val fileId = 1
    val size = source.length()
    val reaims = AtomicInteger()
    private val ranges = TreeMap<Long, Long>() // start -> end (exclusive), non-overlapping
    private var cursor = 0L
    private var active = false
    private val updates = MutableSharedFlow<FileState>(extraBufferCapacity = 1024)
    private val ticker = Executors.newSingleThreadScheduledExecutor { r -> Thread(r, "fake-td").apply { isDaemon = true } }

    init {
        ticker.scheduleAtFixedRate(::tick, tickMs, tickMs, TimeUnit.MILLISECONDS)
    }

    @Synchronized
    private fun contiguousEnd(from: Long): Long {
        var end = from
        while (true) {
            val e = ranges.floorEntry(end) ?: return end
            if (e.value <= end) return end
            end = e.value
        }
    }

    @Synchronized
    private fun add(start: Long, end: Long) {
        var s = start
        var e = end
        ranges.floorEntry(s)?.let { if (it.value >= s) { s = it.key; e = maxOf(e, it.value) } }
        while (true) {
            val next = ranges.ceilingEntry(s) ?: break
            if (next.key > e) break
            e = maxOf(e, next.value)
            ranges.remove(next.key)
        }
        ranges[s] = e
    }

    @Synchronized
    private fun state(): FileState {
        val prefix = contiguousEnd(cursor) - cursor
        val complete = contiguousEnd(0) >= size
        return FileState(fileId, size, source.absolutePath, cursor, prefix, complete, active && !complete)
    }

    private fun tick() {
        val s: FileState
        synchronized(this) {
            if (!active || bytesPerTick <= 0) return
            val from = contiguousEnd(cursor)
            if (from >= size) { active = false } else add(from, minOf(size, from + bytesPerTick))
            s = state()
        }
        updates.tryEmit(s)
    }

    override suspend fun fileState(fileId: Int): FileState? = if (fileId == this.fileId) state() else null

    override suspend fun downloadFrom(fileId: Int, offset: Long): FileState? {
        reaims.incrementAndGet()
        val s = synchronized(this) {
            cursor = offset
            active = true
            state()
        }
        updates.tryEmit(s)
        return s
    }

    override suspend fun downloadedPrefixSize(fileId: Int, offset: Long): Long = contiguousEnd(offset) - offset

    override fun fileStates(fileId: Int): Flow<FileState> = updates

    override fun close() {
        ticker.shutdownNow()
    }
}

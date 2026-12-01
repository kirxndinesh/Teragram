package com.teragram.core.stream

/**
 * The bytes TDLib has on disk for one partially downloaded file, and the rules for reading them.
 *
 * TDLib reports one contiguous stretch per file: it starts at `downloadOffset` and is
 * `downloadedPrefixSize` bytes long. Everything outside it may be missing. When a player wants a
 * byte outside the stretch, the download has to be re-aimed at that byte with
 * `downloadFile(offset = …)` (ARCHITECTURE.md §6). Pure so that the edge cases are unit-tested.
 */
data class DownloadWindow(
    /** Total file size in bytes, or 0 when not known yet. */
    val size: Long,
    /** First byte of the stretch on disk. */
    val start: Long,
    /** Length of the stretch on disk. */
    val length: Long,
    /** The whole file is on disk. */
    val complete: Boolean,
    /** TDLib is currently downloading this file. */
    val active: Boolean,
) {
    val end: Long get() = start + length

    /** How many bytes can be read right now starting at [position]; 0 when none. */
    fun readableAt(position: Long): Long = when {
        position < 0 -> 0
        complete -> (size - position).coerceAtLeast(0)
        position in start until end -> end - position
        else -> 0
    }

    /**
     * Whether the download must be re-aimed so that [position] gets filled.
     *
     * Not needed when the byte is on disk, or a little ahead of the stretch while it is still
     * growing ([FORWARD_TOLERANCE]): the running download reaches it sooner than a restart would.
     */
    fun needsReaim(position: Long): Boolean {
        if (complete || readableAt(position) > 0) return false
        if (position < start) return true
        val gap = position - end
        if (gap > FORWARD_TOLERANCE) return true
        // At or just past the edge but nothing is downloading: TDLib stopped, so ask again.
        return !active
    }

    /** True when [position] is the end of the file, so a reader should report end-of-stream. */
    fun isEndOfFile(position: Long): Boolean = size > 0 && position >= size

    companion object {
        /** A seek this close ahead of the stretch waits for the running download instead. */
        const val FORWARD_TOLERANCE: Long = 4L * 1024 * 1024

        val EMPTY = DownloadWindow(size = 0, start = 0, length = 0, complete = false, active = false)
    }
}

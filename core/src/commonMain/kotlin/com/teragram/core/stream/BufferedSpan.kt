package com.teragram.core.stream

/**
 * How much of a (possibly split) file is already on disk, contiguous from a byte position: the
 * "downloaded range" the player draws ahead of the playhead (MED-3, PLAN Phase 2).
 *
 * TDLib only answers "how many bytes are on disk from offset X" per file, so a split file is
 * walked part by part: a part counts fully only if it is on disk to its end, then the next part
 * is asked from its start.
 */
object BufferedSpan {
    /**
     * Bytes on disk from [start] onward, across parts. [prefixAt] answers TDLib's
     * downloadedPrefixSize for (part index, offset in that part).
     */
    suspend fun contiguous(partSizes: List<Long>, start: Long, prefixAt: suspend (part: Int, offset: Long) -> Long): Long {
        if (partSizes.isEmpty() || start < 0) return 0
        var partStart = 0L
        var index = 0
        while (index < partSizes.size && partStart + partSizes[index] <= start) { partStart += partSizes[index]; index++ }
        if (index == partSizes.size) return 0
        var offset = start - partStart
        var total = 0L
        while (index < partSizes.size) {
            val left = partSizes[index] - offset
            val have = prefixAt(index, offset).coerceIn(0, left)
            total += have
            if (have < left) break
            index++
            offset = 0
        }
        return total
    }

    /** Milliseconds of video the [bytes] ahead cover, assuming an even bitrate. */
    fun toMillis(bytes: Long, totalBytes: Long, durationMs: Long): Long =
        if (totalBytes <= 0 || durationMs <= 0) 0 else (bytes.toDouble() / totalBytes * durationMs).toLong().coerceIn(0, durationMs)

    /** The byte a playback position sits at, under the same even-bitrate assumption. */
    fun byteAt(positionMs: Long, durationMs: Long, totalBytes: Long): Long =
        if (durationMs <= 0 || totalBytes <= 0) 0 else (positionMs.toDouble() / durationMs * totalBytes).toLong().coerceIn(0, totalBytes - 1)
}

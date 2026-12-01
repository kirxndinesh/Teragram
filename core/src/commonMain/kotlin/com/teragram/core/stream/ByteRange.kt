package com.teragram.core.stream

/**
 * A satisfiable HTTP byte range `[first, last]` (both inclusive), as the loopback server answers
 * it. Players send these on every seek.
 */
data class ByteRange(val first: Long, val last: Long) {
    val length: Long get() = last - first + 1

    companion object {
        /**
         * Parses a single-range `Range` header against a resource of [size] bytes (RFC 9110 §14).
         *
         * - `null` header → the whole resource.
         * - Returns `null` when the range can't be satisfied (the server answers 416).
         * - Multi-range requests are answered with their first range, which players accept.
         */
        fun parse(header: String?, size: Long): ByteRange? {
            if (size <= 0) return null
            if (header.isNullOrBlank()) return ByteRange(0, size - 1)
            val spec = header.trim()
            if (!spec.startsWith("bytes=", ignoreCase = true)) return ByteRange(0, size - 1)
            val first = spec.substring(6).split(',').first().trim()
            val dash = first.indexOf('-')
            if (dash < 0) return null
            val a = first.substring(0, dash).trim()
            val b = first.substring(dash + 1).trim()
            return when {
                a.isEmpty() -> {
                    // Suffix range: the last N bytes.
                    val n = b.toLongOrNull() ?: return null
                    if (n <= 0) return null
                    ByteRange(maxOf(0, size - n), size - 1)
                }
                else -> {
                    val start = a.toLongOrNull() ?: return null
                    if (start < 0 || start >= size) return null
                    val end = if (b.isEmpty()) size - 1 else (b.toLongOrNull() ?: return null)
                    if (end < start) return null
                    ByteRange(start, minOf(end, size - 1))
                }
            }
        }
    }
}

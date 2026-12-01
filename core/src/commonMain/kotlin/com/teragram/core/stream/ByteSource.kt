package com.teragram.core.stream

/**
 * Random-access bytes of one file, read with blocking calls from a player's loader thread.
 *
 * The streaming chain (ARCHITECTURE.md §6) is built from these: a TDLib source at the bottom,
 * then split-file and decrypting sources stacked on top, and players or the loopback server
 * reading from the top.
 */
interface ByteSource : AutoCloseable {
    /** Total size in bytes; 0 while unknown. */
    val size: Long

    /**
     * Reads up to [length] bytes at [position] into [buffer] at [offset]. Blocks until at least
     * one byte is available. Returns the count read, or -1 at the end of the file.
     */
    fun read(position: Long, buffer: ByteArray, offset: Int, length: Int): Int
}

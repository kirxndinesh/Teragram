package com.teragram.core.stream

import java.io.File
import java.io.RandomAccessFile

/** A [ByteSource] over a file already on disk (downloads, tests). */
class LocalFileSource(file: File) : ByteSource {
    private val raf = RandomAccessFile(file, "r")
    override val size: Long = raf.length()

    @Synchronized
    override fun read(position: Long, buffer: ByteArray, offset: Int, length: Int): Int {
        if (position >= size) return -1
        raf.seek(position)
        return raf.read(buffer, offset, length)
    }

    override fun close() = raf.close()
}

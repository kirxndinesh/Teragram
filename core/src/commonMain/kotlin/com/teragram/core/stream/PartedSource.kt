package com.teragram.core.stream

/**
 * One file stored as several Telegram messages (split because it was bigger than the per-file
 * limit), read as if it were one file (ARCHITECTURE.md §6, TRF-2, MED-9).
 *
 * Parts are opened lazily and closed when the reader moves to another part.
 */
class PartedSource(
    private val partSizes: List<Long>,
    private val openPart: (index: Int) -> ByteSource,
) : ByteSource {
    init {
        require(partSizes.isNotEmpty() && partSizes.all { it > 0 }) { "Parts must be non-empty" }
    }

    private val starts: LongArray = LongArray(partSizes.size).also { s ->
        var acc = 0L
        partSizes.forEachIndexed { i, n -> s[i] = acc; acc += n }
    }
    override val size: Long = partSizes.sum()

    private var openIndex = -1
    private var open: ByteSource? = null

    /** Which part holds byte [position] (binary search over part starts). */
    fun partAt(position: Long): Int {
        var lo = 0
        var hi = starts.size - 1
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (starts[mid] <= position) lo = mid else hi = mid - 1
        }
        return lo
    }

    override fun read(position: Long, buffer: ByteArray, offset: Int, length: Int): Int {
        if (position >= size) return -1
        if (length == 0) return 0
        val index = partAt(position)
        val inPart = position - starts[index]
        val canRead = minOf(length.toLong(), partSizes[index] - inPart).toInt()
        val source = sourceFor(index)
        val n = source.read(inPart, buffer, offset, canRead)
        return if (n < 0) -1 else n
    }

    private fun sourceFor(index: Int): ByteSource {
        if (index != openIndex) {
            open?.close()
            open = openPart(index)
            openIndex = index
        }
        return open!!
    }

    override fun close() {
        open?.close()
        open = null
        openIndex = -1
    }
}

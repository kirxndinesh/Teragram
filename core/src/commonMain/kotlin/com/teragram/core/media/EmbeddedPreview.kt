package com.teragram.core.media

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * The small JPEG previews some formats carry inside themselves (D-064), read from the start of the
 * file so a tile never needs the whole file. Both readers take untrusted bytes: every length and
 * offset is checked against [bytes], and anything malformed gives null.
 */
object EmbeddedPreview {
    /** How much of a file's start to read: PSD resources and Illustrator's XMP sit well inside it. */
    const val HEAD_BYTES = 4 * 1024 * 1024

    /** Largest preview accepted; Photoshop's and Illustrator's are a few tens of KB. */
    const val MAX_PREVIEW = 1024 * 1024

    /**
     * Photoshop (PSD, and PSB for large documents): the thumbnail image resource. 1036 is JPEG in RGB
     * (Photoshop 5 and later); 1033 is the Photoshop 4 form, also JPEG.
     */
    fun psd(bytes: ByteArray): ByteArray? {
        if (bytes.size < HEADER || u32(bytes, 0) != SIGNATURE_8BPS) return null
        val version = u16(bytes, 4)
        if (version != 1 && version != 2) return null
        var at = HEADER
        val colorModeLength = u32(bytes, at) ?: return null
        at = add(at, 4, colorModeLength) ?: return null
        val resourcesLength = u32(bytes, at) ?: return null
        at += 4
        val end = minOf(bytes.size.toLong(), at + resourcesLength).toInt()
        var fallback: ByteArray? = null
        while (at + 12 <= end) {
            val signature = u32(bytes, at) ?: return fallback
            if (signature != SIGNATURE_8BIM && signature != SIGNATURE_MESA) return fallback
            val id = u16(bytes, at + 4) ?: return fallback
            // The name is a Pascal string padded so length byte plus text is even.
            val nameLength = bytes[at + 6].toInt() and 0xFF
            val nameBlock = (1 + nameLength).let { it + (it and 1) }
            val sizeAt = at + 6 + nameBlock
            val size = u32(bytes, sizeAt) ?: return fallback
            val dataAt = sizeAt + 4
            if (dataAt + size > end) return fallback
            if (id == THUMBNAIL || id == THUMBNAIL_PS4) {
                val jpeg = thumbnailResource(bytes, dataAt, size.toInt())
                if (id == THUMBNAIL && jpeg != null) return jpeg
                if (jpeg != null) fallback = jpeg
            }
            at = add(dataAt, 0, size + (size and 1)) ?: return fallback
        }
        return fallback
    }

    /**
     * Illustrator (and other Adobe files): the XMP `xmpGImg:image` thumbnail, a base64 JPEG. Found as
     * an element or an attribute; Illustrator breaks the base64 with `&#xA;` line entities.
     */
    @OptIn(ExperimentalEncodingApi::class)
    fun xmp(bytes: ByteArray): ByteArray? {
        val text = bytes.decodeToString()
        val start = text.indexOf("xmpGImg:image")
        if (start < 0) return null
        val after = start + "xmpGImg:image".length
        val (from, to) = when {
            text.startsWith(">", after) -> (after + 1) to text.indexOf("</xmpGImg:image>", after)
            text.startsWith("=\"", after) -> (after + 2) to text.indexOf('"', after + 2)
            else -> return null
        }
        if (to < 0 || to - from > MAX_PREVIEW * 2) return null
        val clean = text.substring(from, to).replace("&#xA;", "").replace("&#xa;", "").filter { !it.isWhitespace() }
        val jpeg = runCatching { Base64.Default.decode(clean) }.getOrNull() ?: return null
        return jpeg.takeIf { it.isJpeg() && it.size <= MAX_PREVIEW }
    }

    /** True when the bytes start like a PDF (Illustrator files saved PDF-compatible do). */
    fun looksLikePdf(bytes: ByteArray): Boolean = bytes.size >= 5 && bytes.decodeToString(0, 5) == "%PDF-"

    // Resource 1036/1033: format, width, height, row bytes, total size, compressed size, bits, planes, then the JPEG.
    private fun thumbnailResource(bytes: ByteArray, at: Int, size: Int): ByteArray? {
        if (size < THUMB_HEADER) return null
        if (u32(bytes, at) != JPEG_FORMAT) return null
        val compressed = u32(bytes, at + 20) ?: return null
        val length = minOf(compressed, (size - THUMB_HEADER).toLong())
        if (length <= 0 || length > MAX_PREVIEW) return null
        val jpeg = bytes.copyOfRange(at + THUMB_HEADER, at + THUMB_HEADER + length.toInt())
        return jpeg.takeIf { it.isJpeg() }
    }

    private fun ByteArray.isJpeg() = size > 3 && this[0] == 0xFF.toByte() && this[1] == 0xD8.toByte()

    private fun u16(b: ByteArray, at: Int): Int? =
        if (at < 0 || at + 2 > b.size) null else ((b[at].toInt() and 0xFF) shl 8) or (b[at + 1].toInt() and 0xFF)

    private fun u32(b: ByteArray, at: Int): Long? {
        if (at < 0 || at + 4 > b.size) return null
        var v = 0L
        for (i in 0 until 4) v = (v shl 8) or (b[at + i].toLong() and 0xFF)
        return v
    }

    /** [at] + [header] + [length] as an index, or null past Int range (a hostile length). */
    private fun add(at: Int, header: Int, length: Long): Int? = (at.toLong() + header + length).takeIf { it <= Int.MAX_VALUE }?.toInt()

    private const val HEADER = 26
    private const val THUMB_HEADER = 28
    private const val THUMBNAIL = 1036
    private const val THUMBNAIL_PS4 = 1033
    private const val JPEG_FORMAT = 1L
    private const val SIGNATURE_8BPS = 0x38425053L
    private const val SIGNATURE_8BIM = 0x3842494DL
    private const val SIGNATURE_MESA = 0x4D655361L
}

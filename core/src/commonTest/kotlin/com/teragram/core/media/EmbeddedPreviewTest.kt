package com.teragram.core.media

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EmbeddedPreviewTest {
    private val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 1, 2, 3, 4, 0xFF.toByte(), 0xD9.toByte())

    private fun be32(v: Long) = byteArrayOf((v ushr 24).toByte(), (v ushr 16).toByte(), (v ushr 8).toByte(), v.toByte())
    private fun be16(v: Int) = byteArrayOf((v ushr 8).toByte(), v.toByte())

    private fun resource(id: Int, data: ByteArray, name: String = ""): ByteArray {
        val nameBytes = byteArrayOf(name.length.toByte()) + name.encodeToByteArray()
        val paddedName = if (nameBytes.size % 2 == 1) nameBytes + 0 else nameBytes
        val paddedData = if (data.size % 2 == 1) data + 0 else data
        return "8BIM".encodeToByteArray() + be16(id) + paddedName + be32(data.size.toLong()) + paddedData
    }

    private fun thumbnail(jpg: ByteArray, compressed: Long = jpg.size.toLong()) =
        be32(1) + be32(160) + be32(120) + be32(480) + be32(57_600) + be32(compressed) + be16(24) + be16(1) + jpg

    private fun psd(vararg resources: ByteArray, version: Int = 1, colorMode: ByteArray = ByteArray(0)): ByteArray {
        val header = "8BPS".encodeToByteArray() + be16(version) + ByteArray(6) + be16(3) + be32(120) + be32(160) + be16(8) + be16(3)
        val res = resources.fold(ByteArray(0)) { a, b -> a + b }
        return header + be32(colorMode.size.toLong()) + colorMode + be32(res.size.toLong()) + res + ByteArray(64)
    }

    @Test fun psdThumbnailAfterOtherResources() {
        val file = psd(resource(1005, ByteArray(16)), resource(1036, thumbnail(jpeg), name = "thumb"), colorMode = ByteArray(768))
        assertContentEquals(jpeg, EmbeddedPreview.psd(file))
    }

    @Test fun psbIsReadToo() = assertContentEquals(jpeg, EmbeddedPreview.psd(psd(resource(1036, thumbnail(jpeg)), version = 2)))

    @Test fun photoshop4ThumbnailIsTheFallback() = assertContentEquals(jpeg, EmbeddedPreview.psd(psd(resource(1033, thumbnail(jpeg)))))

    @Test fun psdWithoutThumbnail() = assertNull(EmbeddedPreview.psd(psd(resource(1005, ByteArray(16)))))

    @Test fun psdTruncatedMidResource() {
        val file = psd(resource(1036, thumbnail(jpeg)))
        for (cut in listOf(10, 30, 40, 50, file.size - 70)) assertNull(EmbeddedPreview.psd(file.copyOf(cut)), "cut at $cut")
    }

    @Test fun psdHostileLengths() {
        // A colour-mode length near 4 GB, and a thumbnail claiming more bytes than it holds.
        val huge = "8BPS".encodeToByteArray() + be16(1) + ByteArray(20) + be32(0xFFFF_FFF0L) + ByteArray(32)
        assertNull(EmbeddedPreview.psd(huge))
        val lying = psd(resource(1036, thumbnail(jpeg, compressed = 0xFFFF_FFFFL)))
        assertContentEquals(jpeg, EmbeddedPreview.psd(lying)) // capped to the bytes the resource really has
        val badSize = psd(resource(1036, thumbnail(jpeg))).also { it[26 + 4 + 4 + 4 + 2 + 2 + 3] = 0x7F }
        assertNull(EmbeddedPreview.psd(badSize))
    }

    @Test fun notAPsd() {
        assertNull(EmbeddedPreview.psd(ByteArray(0)))
        assertNull(EmbeddedPreview.psd("%PDF-1.7 hello".encodeToByteArray()))
        assertNull(EmbeddedPreview.psd(psd(resource(1036, thumbnail(jpeg)), version = 3)))
    }

    @OptIn(ExperimentalEncodingApi::class)
    @Test fun illustratorXmpElementWithLineEntities() {
        val b64 = Base64.Default.encode(jpeg)
        val broken = b64.chunked(4).joinToString("&#xA;")
        val file = "%PDF-1.6\n%binary\n<x:xmpmeta><xmpGImg:image>$broken</xmpGImg:image></x:xmpmeta>".encodeToByteArray()
        assertContentEquals(jpeg, EmbeddedPreview.xmp(file))
        assertTrue(EmbeddedPreview.looksLikePdf(file))
    }

    @OptIn(ExperimentalEncodingApi::class)
    @Test fun xmpAttributeForm() {
        val file = "<rdf:li xmpGImg:width=\"256\" xmpGImg:image=\"${Base64.Default.encode(jpeg)}\"/>".encodeToByteArray()
        assertContentEquals(jpeg, EmbeddedPreview.xmp(file))
    }

    @Test fun xmpRejectsBrokenOrNonJpeg() {
        assertNull(EmbeddedPreview.xmp("no metadata here".encodeToByteArray()))
        assertNull(EmbeddedPreview.xmp("<xmpGImg:image>not base64!!</xmpGImg:image>".encodeToByteArray()))
        assertNull(EmbeddedPreview.xmp("<xmpGImg:image>aGVsbG8=</xmpGImg:image>".encodeToByteArray())) // "hello", not a JPEG
        assertNull(EmbeddedPreview.xmp("<xmpGImg:image>/9j/4AAQ".encodeToByteArray())) // never closed
        assertFalse(EmbeddedPreview.looksLikePdf("8BPS".encodeToByteArray()))
    }
}

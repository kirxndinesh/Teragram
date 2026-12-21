package com.teragram.desktop

import com.teragram.core.media.EmbeddedPreview
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** D-064: tile pictures for formats Skia can't decode, made from real files that macOS's sips writes. */
class SystemPictureTest {
    private val mac = System.getProperty("os.name").orEmpty().startsWith("Mac")

    private fun sample(dir: File): File = File(dir, "sample.png").also { f ->
        val img = BufferedImage(400, 300, BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics(); g.color = java.awt.Color(40, 120, 200); g.fillRect(0, 0, 400, 300); g.dispose()
        ImageIO.write(img, "png", f)
    }

    private fun sips(input: File, format: String, out: File): File? {
        val p = ProcessBuilder("/usr/bin/sips", "-s", "format", format, input.absolutePath, "--out", out.absolutePath).redirectErrorStream(true).start()
        p.inputStream.readAllBytes(); p.waitFor()
        return out.takeIf { p.exitValue() == 0 && it.length() > 0 }
    }

    @Test fun heicAndPsdBecomePicturesOnMac() {
        if (!mac) return
        val dir = kotlin.io.path.createTempDirectory("teragram-heic").toFile()
        try {
            val png = sample(dir)
            val heic = sips(png, "heic", File(dir, "sample.heic")) ?: return
            val pic = assertNotNull(SystemPicture.make(heic.absolutePath, 160), "HEIC through sips")
            assertTrue(maxOf(pic.width, pic.height) <= 160, "scaled to the tile size")
            // A PSD sips writes has no Photoshop preview resource, so it takes the sips fallback too.
            val psd = sips(png, "psd", File(dir, "sample.psd")) ?: return
            assertNull(EmbeddedPreview.psd(psd.readBytes().copyOf(EmbeddedPreview.HEAD_BYTES.coerceAtMost(psd.length().toInt()))))
            assertNotNull(SystemPicture.make(psd.absolutePath, 160), "PSD through sips")
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test fun pdfFirstPageRenders() {
        if (!mac) return
        val dir = kotlin.io.path.createTempDirectory("teragram-pdf").toFile()
        try {
            val pdf = sips(sample(dir), "pdf", File(dir, "sample.pdf")) ?: return
            assertTrue(EmbeddedPreview.looksLikePdf(pdf.readBytes()))
            DesktopPdf.open(pdf.absolutePath)!!.use { assertNotNull(it.render(0, 160)) }
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test fun svgDrawsAtTileSize() {
        val svg = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 100"><rect width="200" height="100" fill="blue"/><circle cx="50" cy="50" r="40" fill="white"/></svg>"""
        val pic = assertNotNull(com.teragram.ui.platform.decodeSvgBitmap(svg.encodeToByteArray(), 160))
        kotlin.test.assertEquals(160, pic.width)
        kotlin.test.assertEquals(80, pic.height)
        // Only width and height, no viewBox; and percentages alone give no size.
        assertNotNull(com.teragram.ui.platform.decodeSvgBitmap("""<svg xmlns="http://www.w3.org/2000/svg" width="64" height="32"><rect width="64" height="32"/></svg>""".encodeToByteArray(), 160))
        assertNull(com.teragram.ui.platform.decodeSvgBitmap("""<svg xmlns="http://www.w3.org/2000/svg" width="100%" height="100%"/>""".encodeToByteArray(), 160))
    }

    @Test fun svgLinksAreNotFollowed() {
        // An external image must not be fetched: no resource provider is given to Skia.
        java.net.ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress()).use { server ->
            server.soTimeout = 1_000
            val url = "http://127.0.0.1:${server.localPort}/x.png"
            val svg = """<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" viewBox="0 0 10 10"><image href="$url" width="10" height="10"/><image xlink:href="$url" width="10" height="10"/></svg>"""
            assertNotNull(com.teragram.ui.platform.decodeSvgBitmap(svg.encodeToByteArray(), 32))
            val connected = runCatching { server.accept().close() }.isSuccess
            kotlin.test.assertFalse(connected, "the SVG made a network request")
        }
        assertNull(com.teragram.ui.platform.decodeSvgBitmap("not svg at all".encodeToByteArray(), 32))
        assertNull(com.teragram.ui.platform.decodeSvgBitmap(ByteArray(0), 32))
    }

    @Test fun refusesWhatIsNotAPicture() {
        val f = File.createTempFile("teragram-not", ".heic").apply { writeText("not a picture") }
        try { assertNull(SystemPicture.make(f.absolutePath, 160)) } finally { f.delete() }
        assertNull(SystemPicture.make("/nonexistent/file.heic", 160))
    }
}

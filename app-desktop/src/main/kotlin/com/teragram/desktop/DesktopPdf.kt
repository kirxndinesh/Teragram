package com.teragram.desktop

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.teragram.ui.app.PdfPages
import org.apache.pdfbox.Loader
import org.apache.pdfbox.io.MemoryUsageSetting
import org.apache.pdfbox.io.RandomAccessReadBufferedFile
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.rendering.ImageType
import org.apache.pdfbox.rendering.PDFRenderer
import java.io.File

/**
 * PDF pages through Apache PDFBox. The file comes from the user's own Drive but is still parsed as
 * untrusted input: PDFBox reads it with temp-file buffering (not all in memory), rendering is
 * serialised, and any failure (including running out of memory on a hostile file) just means
 * "no preview".
 */
class DesktopPdf private constructor(private val doc: PDDocument) : PdfPages {
    private val renderer = PDFRenderer(doc)
    override val pageCount: Int = doc.numberOfPages

    @Synchronized
    override fun render(index: Int, widthPx: Int): ImageBitmap? = try {
        val page = doc.getPage(index)
        val widthPt = page.cropBox.width.takeIf { it > 0 } ?: return null
        val heightPt = page.cropBox.height.takeIf { it > 0 } ?: return null
        // A hostile page box (1 pt wide, a mile tall) mustn't ask for a gigantic bitmap: cap the
        // scale, then the total pixels.
        var scale = (widthPx / widthPt).coerceIn(0.01f, MAX_SCALE)
        val pixels = widthPt * scale * heightPt * scale
        if (pixels > MAX_PIXELS) scale *= kotlin.math.sqrt(MAX_PIXELS / pixels)
        if (widthPt * scale < 1f || heightPt * scale < 1f) return null
        renderer.renderImage(index, scale, ImageType.RGB).toComposeImageBitmap()
    } catch (e: Throwable) {
        if (e is VirtualMachineError && e !is OutOfMemoryError) throw e
        null
    }

    override fun close() = runCatching { doc.close() }.let { }

    companion object {
        private const val MAX_SCALE = 4f
        private const val MAX_PIXELS = 16_000_000f

        fun open(path: String): DesktopPdf? = try {
            DesktopPdf(Loader.loadPDF(RandomAccessReadBufferedFile(File(path)), "", null, null, MemoryUsageSetting.setupTempFileOnly().streamCache))
        } catch (e: Throwable) {
            if (e is VirtualMachineError && e !is OutOfMemoryError) throw e
            null
        }
    }
}

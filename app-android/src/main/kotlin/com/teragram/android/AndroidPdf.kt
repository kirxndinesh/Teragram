package com.teragram.android

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.teragram.ui.app.PdfPages
import java.io.File

/**
 * PDF pages through Android's own PdfRenderer (no extra library). Any failure on a malformed or
 * hostile file means "no preview", never a crash.
 */
class AndroidPdf private constructor(private val fd: ParcelFileDescriptor, private val renderer: PdfRenderer) : PdfPages {
    override val pageCount: Int = renderer.pageCount

    @Synchronized
    override fun render(index: Int, widthPx: Int): ImageBitmap? = try {
        renderer.openPage(index).use { page ->
            var w = widthPx.coerceIn(1, MAX_WIDTH)
            var h = (w.toLong() * page.height / page.width.coerceAtLeast(1)).coerceIn(1, Int.MAX_VALUE.toLong())
            // A hostile page shape mustn't ask for a gigantic bitmap: keep the pixels bounded, same aspect.
            if (w.toLong() * h > MAX_PIXELS) {
                val f = kotlin.math.sqrt(MAX_PIXELS.toDouble() / (w.toLong() * h))
                w = (w * f).toInt().coerceAtLeast(1); h = (h * f).toLong().coerceAtLeast(1)
            }
            val hh = h.toInt()
            val bitmap = Bitmap.createBitmap(w, hh, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmap.asImageBitmap()
        }
    } catch (e: Throwable) {
        if (e is VirtualMachineError && e !is OutOfMemoryError) throw e
        null
    }

    override fun close() {
        runCatching { renderer.close() }
        runCatching { fd.close() }
    }

    companion object {
        private const val MAX_WIDTH = 2_400
        private const val MAX_PIXELS = 8_000_000L

        fun open(path: String): AndroidPdf? {
            val fd = runCatching { ParcelFileDescriptor.open(File(path), ParcelFileDescriptor.MODE_READ_ONLY) }.getOrNull() ?: return null
            return try {
                AndroidPdf(fd, PdfRenderer(fd))
            } catch (e: Throwable) {
                runCatching { fd.close() }
                if (e is VirtualMachineError && e !is OutOfMemoryError) throw e
                null
            }
        }
    }
}

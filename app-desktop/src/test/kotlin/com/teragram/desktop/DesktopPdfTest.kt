package com.teragram.desktop

import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.pdmodel.font.Standard14Fonts
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class DesktopPdfTest {
    private fun samplePdf(pages: Int): File {
        val f = File.createTempFile("teragram-test", ".pdf").apply { deleteOnExit() }
        PDDocument().use { doc ->
            repeat(pages) { i ->
                val page = PDPage(PDRectangle.A4)
                doc.addPage(page)
                PDPageContentStream(doc, page).use { s ->
                    s.beginText(); s.setFont(PDType1Font(Standard14Fonts.FontName.HELVETICA), 24f)
                    s.newLineAtOffset(72f, 700f); s.showText("Page ${i + 1}"); s.endText()
                }
            }
            doc.save(f)
        }
        return f
    }

    @Test fun rendersEveryPageAtTheAskedWidth() {
        val pdf = assertNotNull(DesktopPdf.open(samplePdf(3).absolutePath))
        pdf.use {
            assertEquals(3, it.pageCount)
            val img = assertNotNull(it.render(2, 600))
            assertEquals(600, img.width, absoluteToleranceOf1 = true)
            // A4 is 1:1.414, so the page comes out taller than wide.
            kotlin.test.assertTrue(img.height in 840..860)
        }
    }

    @Test fun garbageIsNoPreviewNotACrash() {
        val f = File.createTempFile("teragram-bad", ".pdf").apply { deleteOnExit(); writeBytes(ByteArray(4096) { (it * 31).toByte() }) }
        assertNull(DesktopPdf.open(f.absolutePath))
        assertNull(DesktopPdf.open("/nonexistent/file.pdf"))
    }

    @Test fun outOfRangePageIsNull() {
        DesktopPdf.open(samplePdf(1).absolutePath)!!.use { assertNull(it.render(5, 600)) }
    }

    private fun assertEquals(expected: Int, actual: Int, absoluteToleranceOf1: Boolean) =
        kotlin.test.assertTrue(kotlin.math.abs(expected - actual) <= if (absoluteToleranceOf1) 1 else 0, "expected $expected, got $actual")
}

class DesktopPdfHostileTest {
    @Test fun aTallThinPageStaysWithinThePixelBudget() {
        val f = java.io.File.createTempFile("teragram-tall", ".pdf").apply { deleteOnExit() }
        org.apache.pdfbox.pdmodel.PDDocument().use { doc ->
            doc.addPage(org.apache.pdfbox.pdmodel.PDPage(org.apache.pdfbox.pdmodel.common.PDRectangle(2f, 14_000f)))
            doc.save(f)
        }
        DesktopPdf.open(f.absolutePath)!!.use { pdf ->
            val img = pdf.render(0, 1_600)
            if (img != null) kotlin.test.assertTrue(img.width.toLong() * img.height <= 16_000_000L + 20_000, "${img.width}x${img.height}")
        }
    }
}

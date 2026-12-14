package com.teragram.desktop

import com.teragram.ui.components.fitMiddle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The middle cut behind MiddleText (break-ui, D-033): file names keep their start and their extension. */
class MiddleTextTest {
    private fun width(max: Int): (String) -> Boolean = { it.codePointCount(0, it.length) <= max }

    @Test fun shortTextIsUntouched() = assertEquals("notes.md", fitMiddle("notes.md", width(20)))

    @Test fun longNameKeepsStartAndExtension() {
        val out = fitMiddle("Annual_Report_2025_Consolidated_FINAL_signed_v12.pdf", width(20))
        assertEquals(20, out.codePointCount(0, out.length))
        assertTrue(out.startsWith("Annual_Re"), out)
        assertTrue(out.endsWith("v12.pdf"), out)
        assertTrue("…" in out, out)
    }

    @Test fun neverSplitsAnEmojiOrACombinedLetter() {
        val family = "👨‍👩‍👧" // one family emoji, five code points
        val name = "$family trip photos from the hills $family.jpg"
        val out = fitMiddle(name, width(16))
        // Either the whole emoji survives at an end, or none of it does: no lone surrogate or joiner.
        assertTrue(out.none { Character.isSurrogate(it) } || out.startsWith(family) || out.endsWith("$family.jpg"), out)
        val bengali = "পরিবারের ছবি — Durga Puja.jpg"
        val cut = fitMiddle(bengali, width(12))
        assertTrue(cut.endsWith(".jpg"), cut)
        assertTrue(!cut.contains("্…") && !cut.startsWith("ি"), cut)
    }

    @Test fun nothingFitsLeavesOnlyTheEllipsis() = assertEquals("…", fitMiddle("IMG_0001.HEIC", width(1)))
}

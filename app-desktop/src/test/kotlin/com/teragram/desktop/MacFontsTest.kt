package com.teragram.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MacFontsTest {
    /** D-070: with a blank-named font installed, Java must still load the Mac's fonts. */
    @Test fun blankFontNamesDontStopJavaLoadingFonts() {
        if (!System.getProperty("os.name").lowercase().contains("mac")) return
        MacFonts.skipNamelessFonts()
        val (families, blank) = MacFonts.familyCounts()
        assertTrue(families > 0, "the Mac's own fonts are still listed")
        assertEquals(0, blank, "no blank family reaches Java")
        assertTrue(java.awt.Font("Dialog", java.awt.Font.PLAIN, 13).canDisplay('A'))
    }
}

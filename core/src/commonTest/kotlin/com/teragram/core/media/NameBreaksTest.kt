package com.teragram.core.media

import kotlin.test.Test
import kotlin.test.assertEquals

class NameBreaksTest {
    private fun marks(name: String) = NameBreaks.wrappable(name).replace(NameBreaks.ZERO_WIDTH_SPACE, '|')

    @Test fun dashesBeforeDigits() = assertEquals("Font|Pack-|3-|0-|2|.zip", marks("FontPack-3-0-2.zip"))

    @Test fun extensionStaysWhole() {
        assertEquals("quarterly-|report|.final|.pdf", marks("quarterly-report.final.pdf"))
        assertEquals("IMG_|4012_|edited|.HEIC", marks("IMG_4012_edited.HEIC"))
    }

    @Test fun shortStretchesWrapAtTheirSpaces() {
        assertEquals("Brand guide 2026.ai", marks("Brand guide 2026.ai"))
        assertEquals("Project backup 2026-11.zip", marks("Project backup 2026-11.zip"))
        assertEquals("IMG_4012.HEIC", marks("IMG_4012.HEIC"))
        assertEquals("Final cut Font|Pack-|3-|0-|2|.zip", marks("Final cut FontPack-3-0-2.zip"))
    }

    @Test fun onlyInvisibleCharactersAreAdded() {
        for (n in listOf("FontPack-3-0-2.zip", "পরিবারের ছবি — Durga Puja.jpg", "بطاقة الهوية.pdf", "a", "", ".env", "x--y__z..w"))
            assertEquals(n, NameBreaks.wrappable(n).replace(NameBreaks.ZERO_WIDTH_SPACE.toString(), ""))
    }

    @Test fun noMarksWhereTheyDontHelp() {
        assertEquals(".environment_|local", marks(".environment_local")) // no mark before a leading dot
        assertEquals("averyveryverylongname-", marks("averyveryverylongname-")) // a trailing dash
        assertEquals("xxxxxx--|yyyyy__|zzz|..w", marks("xxxxxx--yyyyy__zzz..w"))
        assertEquals("ALLCAPSFILENAMEHERE", marks("ALLCAPSFILENAMEHERE"))
        assertEquals("my|Phone|Backup|Archive", marks("myPhoneBackupArchive"))
    }
}

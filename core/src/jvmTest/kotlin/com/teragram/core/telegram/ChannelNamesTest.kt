package com.teragram.core.telegram

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** D-040, D-041: how folder names and channel titles map onto each other. */
class ChannelNamesTest {
    @Test fun folderChannelsEndInTg() = assertEquals("Photos [TG]", ChannelNames.title("  Photos "))

    @Test fun titlesStayWithinTelegramsLimit() {
        val t = ChannelNames.title("x".repeat(300))
        assertTrue(t.length <= 128)
        assertTrue(t.endsWith(" [TG]"))
    }

    @Test fun markersComeOffForTheFolderName() {
        assertEquals("Movies", ChannelNames.folderName("Movies [TG]"))
        assertEquals("Tax papers", ChannelNames.folderName("Tax papers [TD]"))
        assertEquals("Old films", ChannelNames.folderName("Old [td] films"))
        assertEquals("Anime club", ChannelNames.folderName("Anime club"))
        assertEquals("[TG]", ChannelNames.folderName("[TG]"), "a title that is only a marker keeps it rather than going blank")
    }
}

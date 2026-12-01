package com.teragram.core.media

import kotlin.test.Test
import kotlin.test.assertEquals

class FormatTest {
    @Test fun bytes() {
        assertEquals("512 B", formatBytes(512))
        assertEquals("1.0 KB", formatBytes(1024))
        assertEquals("1.5 MB", formatBytes(1_572_864))
        assertEquals("820 MB", formatBytes(820L * 1024 * 1024))
        assertEquals("4.2 GB", formatBytes(4_509_715_660))
    }

    @Test fun duration() {
        assertEquals("", formatDuration(0))
        assertEquals("0:07", formatDuration(7))
        assertEquals("4:07", formatDuration(247))
        assertEquals("1:02:05", formatDuration(3725))
    }
}

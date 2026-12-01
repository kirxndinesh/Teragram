package com.teragram.core.stream

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DownloadWindowTest {
    private val mb = 1024L * 1024
    private val size = 4_000 * mb

    private fun window(start: Long, length: Long, active: Boolean = true, complete: Boolean = false) =
        DownloadWindow(size = size, start = start, length = length, complete = complete, active = active)

    @Test
    fun readableInsideTheStretch() {
        val w = window(start = 100 * mb, length = 10 * mb)
        assertEquals(10 * mb, w.readableAt(100 * mb))
        assertEquals(1, w.readableAt(110 * mb - 1))
        assertEquals(0, w.readableAt(110 * mb))
        assertEquals(0, w.readableAt(99 * mb))
        assertEquals(0, w.readableAt(-1))
    }

    @Test
    fun completeFileIsReadableEverywhere() {
        val w = window(start = 0, length = 0, complete = true, active = false)
        assertEquals(size, w.readableAt(0))
        assertEquals(1, w.readableAt(size - 1))
        assertEquals(0, w.readableAt(size))
        assertFalse(w.needsReaim(1234))
    }

    @Test
    fun seekBehindTheStretchReaims() {
        // Seek back to a part TDLib no longer reports as the current stretch (S3 goes to disk via re-aim).
        assertTrue(window(start = 500 * mb, length = 20 * mb).needsReaim(10 * mb))
    }

    @Test
    fun smallSeekAheadWaitsForTheRunningDownload() {
        val w = window(start = 0, length = 50 * mb)
        assertFalse(w.needsReaim(50 * mb))
        assertFalse(w.needsReaim(50 * mb + DownloadWindow.FORWARD_TOLERANCE))
        assertTrue(w.needsReaim(50 * mb + DownloadWindow.FORWARD_TOLERANCE + 1))
    }

    @Test
    fun farSeekAheadReaims() {
        // Seek matrix S2: ten minutes into an undownloaded part.
        assertTrue(window(start = 0, length = 30 * mb).needsReaim(1_800 * mb))
    }

    @Test
    fun stalledDownloadAtTheEdgeReaims() {
        val w = window(start = 0, length = 50 * mb, active = false)
        assertTrue(w.needsReaim(50 * mb))
    }

    @Test
    fun bytesOnDiskNeverReaim() {
        assertFalse(window(start = 0, length = 50 * mb, active = false).needsReaim(10 * mb))
    }

    @Test
    fun endOfFile() {
        val w = window(start = 0, length = 0)
        assertTrue(w.isEndOfFile(size))
        assertFalse(w.isEndOfFile(size - 1))
        assertFalse(DownloadWindow.EMPTY.isEndOfFile(0))
    }
}

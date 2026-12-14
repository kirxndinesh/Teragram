package com.teragram.core.stream

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class BufferedSpanTest {
    private val parts = listOf(100L, 100L, 50L)

    @Test fun singlePartPartlyDownloaded() = runTest {
        assertEquals(30, BufferedSpan.contiguous(listOf(100L), 20) { _, _ -> 30 })
    }

    @Test fun prefixLargerThanPartIsClamped() = runTest {
        assertEquals(80, BufferedSpan.contiguous(listOf(100L), 20) { _, _ -> 500 })
    }

    @Test fun continuesIntoNextPartOnlyWhenThisOneIsComplete() = runTest {
        val asked = mutableListOf<Pair<Int, Long>>()
        val n = BufferedSpan.contiguous(parts, 150) { p, o -> asked += p to o; if (p == 1) 50 else 20 }
        // Part 1 from 50 has its last 50 bytes, so part 2 is asked from 0 and has 20.
        assertEquals(70, n)
        assertEquals(listOf(1 to 50L, 2 to 0L), asked)
    }

    @Test fun stopsAtAGap() = runTest {
        assertEquals(10, BufferedSpan.contiguous(parts, 0) { p, _ -> if (p == 0) 10 else 100 })
    }

    @Test fun startAtAPartBoundaryUsesTheNextPart() = runTest {
        assertEquals(100, BufferedSpan.contiguous(parts, 100) { p, o -> if (p == 1 && o == 0L) 100 else 0 })
    }

    @Test fun startPastTheEndOrNegativeIsZero() = runTest {
        assertEquals(0, BufferedSpan.contiguous(parts, 250) { _, _ -> 100 })
        assertEquals(0, BufferedSpan.contiguous(parts, -1) { _, _ -> 100 })
        assertEquals(0, BufferedSpan.contiguous(emptyList(), 0) { _, _ -> 100 })
    }

    @Test fun everythingOnDisk() = runTest {
        assertEquals(250, BufferedSpan.contiguous(parts, 0) { p, _ -> parts[p] })
    }

    @Test fun timeMapping() {
        assertEquals(30_000, BufferedSpan.toMillis(300, 1_000, 100_000))
        assertEquals(0, BufferedSpan.toMillis(300, 0, 100_000))
        assertEquals(100_000, BufferedSpan.toMillis(5_000, 1_000, 100_000))
        assertEquals(500, BufferedSpan.byteAt(50_000, 100_000, 1_000))
        assertEquals(999, BufferedSpan.byteAt(200_000, 100_000, 1_000))
    }
}

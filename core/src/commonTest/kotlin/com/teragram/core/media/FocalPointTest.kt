package com.teragram.core.media

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** D-049: crops aim at the subject. */
class FocalPointTest {
    private fun image(w: Int, h: Int, fill: Int, block: IntRange, rows: IntRange, color: Int, noisy: Boolean = false): IntArray =
        IntArray(w * h) { i ->
            val x = i % w; val y = i / w
            if (x in block && y in rows) (if (noisy && (x + y) % 2 == 0) color xor 0x101010 else color) else fill
        }

    private val skinTone = 0xFFC68C6B.toInt()
    private val wall = 0xFF3A4A5A.toInt()

    @Test fun aFaceNearTheLeftPullsTheCropLeft() {
        val px = image(100, 60, wall, 10..25, 10..30, skinTone, noisy = true)
        val (x, y) = FocalPoint.of(px, 100, 60)
        assertTrue(x < 0.3f, "x was $x")
        assertTrue(y < 0.5f, "y was $y")
    }

    @Test fun withoutPeopleTheDetailedPartWins() {
        val px = image(100, 60, 0xFF808080.toInt(), 75..95, 20..40, 0xFF000000.toInt(), noisy = false)
            .also { a -> for (i in a.indices) if ((i % 100) in 75..95 && (i / 100) in 20..40 && (i % 2 == 0)) a[i] = 0xFFFFFFFF.toInt() }
        val (x, _) = FocalPoint.of(px, 100, 60)
        assertTrue(x > 0.6f, "x was $x")
    }

    @Test fun aPlainPictureStaysCentred() {
        val (x, y) = FocalPoint.of(IntArray(40 * 40) { 0xFF777777.toInt() }, 40, 40)
        assertEquals(0.5f, x, 0.05f)
        assertEquals(0.5f, y, 0.05f)
    }

    @Test fun tinyOrBrokenInputIsCentred() = assertEquals(0.5f to 0.5f, FocalPoint.of(IntArray(0), 0, 0))
}

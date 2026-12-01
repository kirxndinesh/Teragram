package com.teragram.core.stream

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ByteRangeTest {
    private val size = 1000L

    @Test fun noHeaderMeansWholeFile() = assertEquals(ByteRange(0, 999), ByteRange.parse(null, size))
    @Test fun openEnded() = assertEquals(ByteRange(200, 999), ByteRange.parse("bytes=200-", size))
    @Test fun closed() = assertEquals(ByteRange(0, 99), ByteRange.parse("bytes=0-99", size))
    @Test fun endClampedToSize() = assertEquals(ByteRange(900, 999), ByteRange.parse("bytes=900-5000", size))
    @Test fun suffix() = assertEquals(ByteRange(900, 999), ByteRange.parse("bytes=-100", size))
    @Test fun suffixLargerThanFile() = assertEquals(ByteRange(0, 999), ByteRange.parse("bytes=-5000", size))
    @Test fun multiRangeUsesFirst() = assertEquals(ByteRange(0, 9), ByteRange.parse("bytes=0-9, 20-29", size))
    @Test fun caseAndSpaces() = assertEquals(ByteRange(5, 999), ByteRange.parse("  Bytes=5- ", size))
    @Test fun startPastEndOfFile() = assertNull(ByteRange.parse("bytes=1000-", size))
    @Test fun reversed() = assertNull(ByteRange.parse("bytes=50-10", size))
    @Test fun garbage() = assertNull(ByteRange.parse("bytes=abc-", size))
    @Test fun zeroSuffix() = assertNull(ByteRange.parse("bytes=-0", size))
    @Test fun unknownSize() = assertNull(ByteRange.parse("bytes=0-", 0))
    @Test fun length() = assertEquals(100, ByteRange(0, 99).length)
}

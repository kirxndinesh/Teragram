package com.teragram.core.drive

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WireTest {
    private val put = Op.CreateFile(
        id = "7c1fqk2m9x", parent = "root", name = "Holiday 2024.mov", size = 5_368_709_120, mime = "video/quicktime",
        sha256 = "9a41c0d2" + "0".repeat(56), parts = listOf(PartRef(-100123, 55, 1, 2_000_000_000), PartRef(-100123, 56, 2, 3_368_709_120)),
    )

    @Test
    fun opsRoundTrip() {
        for (op in listOf(put, Op.CreateFolder("f", "root", "Films"), Op.Rename("f", "Movies"), Op.Move("f", "x"),
            Op.Star("f", true), Op.SetTags("f", listOf("a", "b")), Op.Trash("f", 1), Op.Restore("f"), Op.Purge("f"))) {
            val text = Wire.encodeOp(op)
            assertTrue(text.startsWith("#tgo1 {\"op\":"), text)
            assertEquals(op, Wire.decodeOp(text))
        }
    }

    @Test
    fun rejectsWhatIsNotAnOp() {
        assertNull(Wire.decodeOp("hello"))
        assertNull(Wire.decodeOp("#tgo1 {not json"))
        assertNull(Wire.decodeOp("#tgo1 {\"op\":\"format-disk\",\"id\":\"x\"}"))
        assertNull(Wire.decodeOp("#tgo1 {\"op\":\"ren\"}")) // missing fields
        assertNull(Wire.decodeOp("#tgo2 {\"op\":\"ren\",\"id\":\"x\",\"name\":\"y\"}"))
        assertNull(Wire.decodeOp("#tgo1 " + " ".repeat(Wire.MAX_MESSAGE)))
    }

    @Test
    fun toleratesUnknownFieldsFromNewerVersions() {
        assertEquals(Op.Rename("x", "y"), Wire.decodeOp("#tgo1 {\"op\":\"ren\",\"id\":\"x\",\"name\":\"y\",\"future\":1}"))
    }

    @Test
    fun refusesOpsTooLargeForAMessage() {
        assertFailsWith<IllegalArgumentException> { Wire.encodeOp(Op.Rename("x", "y".repeat(5000))) }
    }

    @Test
    fun snapshotRoundTrip() {
        val s = DriveState.replay(listOf(LoggedOp(1, Op.CreateFolder("f", "root", "F")), LoggedOp(2, put.copy(parent = "f"))))
        assertEquals(s, Wire.decodeSnapshot(Wire.encodeSnapshot(s)))
        assertNull(Wire.decodeSnapshot("{broken"))
    }

    @Test
    fun captionRoundTrip() {
        val tag = CaptionTag("7c1fqk2m9x", 1, 3, "9a41c0d2a1b2c3d4", "Holiday 2024 – part one.mov")
        assertEquals(tag, CaptionTag.parse(tag.encode()))
        val noName = tag.copy(name = null)
        assertEquals(noName, CaptionTag.parse(noName.encode()))
    }

    @Test
    fun captionNameIsTruncatedToFit() {
        val text = CaptionTag("7c1fqk2m9x", 1, 1, "", "x".repeat(5000)).encode()
        assertTrue(text.length <= Wire.MAX_CAPTION)
        assertEquals("7c1fqk2m9x", CaptionTag.parse(text)!!.fileId)
    }

    @Test
    fun captionRejectsJunk() {
        assertNull(CaptionTag.parse("just a caption"))
        assertNull(CaptionTag.parse("#tgr1 f=SHOUTING p=1/1"))
        assertNull(CaptionTag.parse("#tgr1 f=7c1fqk2m9x p=4/3"))
        assertNull(CaptionTag.parse("#tgr1 f=7c1fqk2m9x p=0/3"))
        assertNull(CaptionTag.parse("#tgr1 f=7c1fqk2m9x"))
        assertNull(CaptionTag.parse("#tgr1 f=7c1fqk2m9x p=1/1 h=nothex"))
    }
}

class BatchTest {
    private fun put(i: Int) = Op.CreateFile("file${i.toString().padStart(6, '0')}x", "root", "A fairly long file name number $i.mkv", 1_000_000L * i, "video/x-matroska",
        sha256 = "", parts = listOf(PartRef(-1001234567890, 1000L + i, 1, 1_000_000L * i)), linked = true, at = 1_764_590_000_000)

    @Test
    fun packsManyOpsIntoFewMessagesThatAllFit() {
        val ops = (1..500).map(::put)
        val packed = Wire.pack(ops)
        assertTrue(packed.size in 20..100, "500 files packed into ${packed.size} messages")
        packed.forEach { assertTrue(Wire.encodeOp(it).length <= Wire.MAX_MESSAGE) }
        val decoded = packed.map { Wire.decodeOp(Wire.encodeOp(it))!! }
        val state = DriveState.replay(decoded.mapIndexed { i, op -> LoggedOp(i + 1L, op) })
        assertEquals(500, state.nodes.size - 1)
        assertEquals(DriveState.replay(ops.mapIndexed { i, op -> LoggedOp(i + 1L, op) }).nodes, state.nodes)
    }

    @Test
    fun singleOpStaysUnbatched() = assertEquals(listOf<Op>(Op.Rename("a", "b")), Wire.pack(listOf(Op.Rename("a", "b"))))

    @Test
    fun nestedBatchesAreIgnored() {
        val inner = Op.Batch("x", listOf(Op.CreateFolder("x", "root", "X")))
        val s = DriveState.replay(listOf(LoggedOp(1, Op.Batch("y", listOf(inner, Op.CreateFolder("y", "root", "Y"))))))
        assertEquals(setOf("root", "y"), s.nodes.keys)
    }
}

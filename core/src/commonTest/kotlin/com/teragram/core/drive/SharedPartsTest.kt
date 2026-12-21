package com.teragram.core.drive

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SharedPartsTest {
    private fun node(id: String, vararg msgs: Long, linked: Boolean = false, folder: Boolean = false) =
        Node(id = id, folder = folder, parent = DriveState.ROOT, name = "$id.bin", size = 10, linked = linked,
            parts = msgs.mapIndexed { i, m -> PartRef(chat = 7, msg = m, n = i + 1, size = 5) })

    @Test
    fun deletingTheOriginalKeepsMessagesACopyUses() {
        val original = node("a", 1, 2)
        val copy = node("b", 1, 2)
        assertTrue(SharedParts.releasable(listOf(original, copy), listOf(original)).isEmpty())
    }

    @Test
    fun deletingTheLastEntryReleasesItsMessages() {
        val original = node("a", 1, 2)
        assertEquals(listOf(1L, 2L), SharedParts.releasable(listOf(original), listOf(original)).map { it.msg })
    }

    @Test
    fun deletingOriginalAndCopyTogetherReleasesEachMessageOnce() {
        val original = node("a", 1, 2)
        val copy = node("b", 1, 2)
        assertEquals(listOf(1L, 2L), SharedParts.releasable(listOf(original, copy), listOf(original, copy)).map { it.msg })
    }

    @Test
    fun linkedFilesNeverReleaseTheirMessages() {
        val linked = node("a", 1, linked = true)
        assertTrue(SharedParts.releasable(listOf(linked), listOf(linked)).isEmpty())
    }

    @Test
    fun onlyUnsharedPartsAreReleased() {
        val a = node("a", 1, 2)
        val b = node("b", 2, 3)
        assertEquals(listOf(1L), SharedParts.releasable(listOf(a, b), listOf(a)).map { it.msg })
    }

    @Test
    fun aCopyPointsAtTheSameParts() {
        val src = node("a", 1, 2)
        val op = SharedParts.copyOp(src, "f", "a copy.bin", "new", at = 5)!!
        assertEquals(src.parts, op.parts)
        assertEquals(src.size, op.size)
        assertNull(SharedParts.copyOp(node("d", folder = true), "f", "d", "x", 0))
    }

    @Test
    fun copyNamesNeverCollide() {
        assertEquals("r.pdf", SharedParts.copyName("r.pdf", setOf("x"), "copy"))
        assertEquals("r copy.pdf", SharedParts.copyName("r.pdf", setOf("r.pdf"), "copy"))
        assertEquals("r copy 2.pdf", SharedParts.copyName("r.pdf", setOf("r.pdf", "r copy.pdf"), "copy"))
        assertEquals("notes copy", SharedParts.copyName("notes", setOf("notes"), "copy"))
    }
}

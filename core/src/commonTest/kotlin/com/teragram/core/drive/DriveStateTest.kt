package com.teragram.core.drive

import com.teragram.core.drive.DriveState.Companion.RECOVERED
import com.teragram.core.drive.DriveState.Companion.ROOT
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DriveStateTest {
    private fun file(id: String, parent: String = ROOT, name: String = "$id.mp4") =
        Op.CreateFile(id, parent, name, size = 10, mime = "video/mp4", parts = listOf(PartRef(1, 100, 1, 10)))

    private fun log(vararg ops: Op): List<LoggedOp> = ops.mapIndexed { i, op -> LoggedOp((i + 1).toLong(), op) }

    @Test
    fun buildsATree() {
        val s = DriveState.replay(log(Op.CreateFolder("f1", ROOT, "Films"), file("a", "f1")))
        assertEquals(listOf("f1"), s.children(ROOT).map { it.id })
        assertEquals("Films/a.mp4", s.path("a"))
        assertEquals(2L, s.lastOpId)
    }

    @Test
    fun arrivalOrderDoesNotMatterOnlyMessageIds() {
        // T7: device A renames, device B renames the same file; whoever the server ordered last wins, everywhere.
        val ops = listOf(
            LoggedOp(1, file("a")),
            LoggedOp(5, Op.Rename("a", "from-B")),
            LoggedOp(3, Op.Rename("a", "from-A")),
        )
        val onA = DriveState.replay(ops)
        val onB = DriveState.replay(ops.reversed())
        assertEquals("from-B", onA["a"]!!.name)
        assertEquals(onA, onB)
    }

    @Test
    fun replayIsIdempotent() {
        val ops = log(file("a"), Op.Rename("a", "b.mp4"))
        val once = DriveState.replay(ops)
        assertEquals(once, ops.fold(once) { s, op -> s.apply(op) })
    }

    @Test
    fun trashWhileRenamingKeepsBoth() {
        // T8: trash on A, rename on B: the file is in the Trash with the new name.
        val s = DriveState.replay(log(file("a"), Op.Trash("a", at = 9), Op.Rename("a", "renamed.mp4")))
        assertTrue(s.isTrashed("a"))
        assertEquals("renamed.mp4", s["a"]!!.name)
    }

    @Test
    fun trashingAFolderHidesItsContentsAndRestoreBringsThemBack() {
        var s = DriveState.replay(log(Op.CreateFolder("f", ROOT, "F"), file("a", "f"), Op.Trash("f", 5)))
        assertTrue(s.isTrashed("a"))
        assertEquals(listOf("f"), s.trash().map { it.id })
        s = s.apply(LoggedOp(10, Op.Restore("f")))
        assertFalse(s.isTrashed("a"))
    }

    @Test
    fun moveIntoOwnDescendantIsIgnored() {
        val s = DriveState.replay(
            log(Op.CreateFolder("p", ROOT, "P"), Op.CreateFolder("c", "p", "C"), Op.Move("p", "c")),
        )
        assertEquals(ROOT, s["p"]!!.parent)
        assertEquals("p", s["c"]!!.parent)
    }

    @Test
    fun moveToMissingFolderGoesToRecovered() {
        val s = DriveState.replay(log(file("a"), Op.Move("a", "nope")))
        assertEquals(RECOVERED, s["a"]!!.parent)
        assertNotNull(s[RECOVERED])
        assertEquals("Recovered/a.mp4", s.path("a"))
    }

    @Test
    fun purgeIsFinalAndRemovesDescendants() {
        val s = DriveState.replay(
            log(Op.CreateFolder("f", ROOT, "F"), file("a", "f"), Op.Purge("f"), Op.Rename("a", "x"), Op.Restore("f")),
        )
        assertNull(s["f"])
        assertNull(s["a"])
    }

    @Test
    fun restoreWhenParentWasPurgedGoesToRecovered() {
        val s = DriveState.replay(
            log(
                Op.CreateFolder("f", ROOT, "F"), file("a", "f"),
                Op.Trash("a", 3), Op.Move("a", ROOT), Op.Move("a", "f"), Op.Purge("f"),
            ),
        )
        // "a" was inside f when f was purged, so it's gone too: purge is final for descendants.
        assertNull(s["a"])
        val t = DriveState.replay(log(Op.CreateFolder("f", ROOT, "F"), file("a", "f"), Op.Trash("a", 3)))
            .copy(lastOpId = 3)
        // Simulate a parent that vanished without a purge (e.g. a corrupt snapshot).
        val broken = t.copy(nodes = t.nodes - "f")
        assertEquals(RECOVERED, broken.apply(LoggedOp(4, Op.Restore("a")))["a"]!!.parent)
    }

    @Test
    fun opsOnUnknownNodesAndOnTheRootAreIgnored() {
        val s0 = DriveState()
        val s = DriveState.replay(log(Op.Rename("ghost", "x"), Op.Trash(ROOT), Op.Purge(ROOT), Op.Move(ROOT, "x")))
        assertEquals(s0.nodes, s.nodes)
    }

    @Test
    fun duplicateCreateKeepsTheFirst() {
        val s = DriveState.replay(log(file("a", name = "first.mp4"), file("a", name = "second.mp4")))
        assertEquals("first.mp4", s["a"]!!.name)
    }

    @Test
    fun namesAreCleaned() {
        assertEquals("ab", DriveState.cleanName("a/b"))
        assertEquals("Untitled", DriveState.cleanName("  \u0000 "))
        assertEquals(DriveState.MAX_NAME, DriveState.cleanName("x".repeat(500)).length)
        assertEquals("evil.mp4", DriveState.replay(log(file("a", name = "evil\n.mp4")))["a"]!!.name)
    }

    @Test
    fun foldersSortBeforeFilesThenByName() {
        val s = DriveState.replay(log(file("z", name = "b.mp4"), Op.CreateFolder("f", ROOT, "zeta"), file("y", name = "A.mp4")))
        assertEquals(listOf("f", "y", "z"), s.children(ROOT).map { it.id })
    }

    @Test
    fun recoveredFolderCanBeRenamedOrEmptiedAndComesBackWhenNeeded() {
        var s = DriveState.replay(log(file("a"), Op.Move("a", "gone"), Op.Rename(RECOVERED, "Lost and found")))
        assertEquals("Lost and found", s[RECOVERED]!!.name)
        s = s.apply(LoggedOp(10, Op.Purge(RECOVERED)))
        assertNull(s["a"])
        s = s.apply(LoggedOp(11, file("b"))).apply(LoggedOp(12, Op.Move("b", "gone")))
        assertEquals(RECOVERED, s["b"]!!.parent)
        assertEquals(ROOT, s[RECOVERED]!!.parent)
    }

    @Test
    fun newIdsAreValidCaptionIdsAndUnique() {
        val ids = List(1000) { NodeIds.new() }
        assertEquals(1000, ids.toSet().size)
        ids.forEach { assertEquals(it, CaptionTag.parse(CaptionTag(it, 1, 1, "", null).encode())!!.fileId) }
    }

    @Test
    fun localOpsApplyWithoutAdvancingTheLog() {
        val s = DriveState.replay(log(file("a"))).applyLocal(Op.Star("a", true))
        assertTrue(s["a"]!!.starred)
        assertEquals(1L, s.lastOpId)
    }
}

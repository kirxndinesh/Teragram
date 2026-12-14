package com.teragram.core.backup

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackupPlanTest {
    private fun e(p: String, size: Long = 10, m: Long = 1) = LocalEntry(p, size, m)

    @Test fun firstPassUploadsEverything() {
        val plan = BackupPlan.diff(listOf(e("a.txt"), e("x/b.txt")), emptyMap(), emptySet())
        assertEquals(listOf("a.txt", "x/b.txt"), plan.upload.map { it.path })
        assertTrue(plan.removed.isEmpty() && plan.replaced.isEmpty())
    }

    @Test fun unchangedFilesStay() {
        val prev = mapOf("a.txt" to BackedUp(10, 1, "n1"))
        val plan = BackupPlan.diff(listOf(e("a.txt")), prev, setOf("n1"))
        assertTrue(plan.upload.isEmpty() && plan.removed.isEmpty())
    }

    @Test fun changedFilesReplaceTheOldVersion() {
        val prev = mapOf("a.txt" to BackedUp(10, 1, "n1"))
        val plan = BackupPlan.diff(listOf(e("a.txt", 12, 2)), prev, setOf("n1"))
        assertEquals(listOf("a.txt"), plan.upload.map { it.path })
        assertEquals(mapOf("a.txt" to "n1"), plan.replaced)
    }

    @Test fun removedLocallyGoesToTrash() {
        val prev = mapOf("a.txt" to BackedUp(10, 1, "n1"), "b.txt" to BackedUp(10, 1, "n2"))
        val plan = BackupPlan.diff(listOf(e("a.txt")), prev, setOf("n1", "n2"))
        assertEquals(listOf("n2"), plan.removed)
        assertFalse(plan.guardTripped)
    }

    @Test fun massDeleteGuardStopsRemovals() {
        val prev = (1..20).associate { "f$it" to BackedUp(1, 1, "n$it") }
        val keep = (1..9).map { e("f$it", 1, 1) }
        val plan = BackupPlan.diff(keep, prev, prev.values.map { it.nodeId }.toSet())
        assertTrue(plan.guardTripped)
        assertTrue(plan.removed.isEmpty())
        // Half exactly is allowed.
        val half = (1..10).map { e("f$it", 1, 1) }
        assertFalse(BackupPlan.diff(half, prev, prev.values.map { it.nodeId }.toSet()).guardTripped)
    }

    @Test fun aFileTrashedInTheDriveIsUploadedAgain() {
        val prev = mapOf("a.txt" to BackedUp(10, 1, "n1"))
        val plan = BackupPlan.diff(listOf(e("a.txt")), prev, emptySet())
        assertEquals(listOf("a.txt"), plan.upload.map { it.path })
        assertTrue(plan.replaced.isEmpty())
    }

    @Test fun foldersComeParentsFirst() {
        assertEquals(listOf("a", "x", "a/b"), BackupPlan.folders(listOf("a/b/c.txt", "x/y.txt", "top.txt", "a/z.txt")))
    }

    @Test fun clutterIsIgnored() {
        assertTrue(BackupPlan.ignored(".DS_Store"))
        assertTrue(BackupPlan.ignored("~\$report.docx"))
        assertTrue(BackupPlan.ignored("movie.mkv.part"))
        assertFalse(BackupPlan.ignored("photo.jpg"))
    }
}

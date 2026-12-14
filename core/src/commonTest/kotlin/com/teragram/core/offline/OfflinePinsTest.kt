package com.teragram.core.offline

import com.teragram.core.drive.DriveState
import com.teragram.core.drive.DriveState.Companion.ROOT
import com.teragram.core.drive.LoggedOp
import com.teragram.core.drive.Op
import com.teragram.core.drive.PartRef
import kotlin.test.Test
import kotlin.test.assertEquals

class OfflinePinsTest {
    private fun file(id: String, parent: String = ROOT) =
        Op.CreateFile(id, parent, "$id.bin", size = 10, mime = "", parts = listOf(PartRef(1, 100, 1, 10)))

    private val state = DriveState.replay(
        listOf(
            Op.CreateFolder("films", ROOT, "Films"),
            Op.CreateFolder("old", "films", "Old"),
            file("a", "films"),
            file("b", "old"),
            file("c"),
            file("gone", "films"),
            Op.Trash("gone", 1),
            Op.CreateFolder("bin", ROOT, "Bin"),
            file("d", "bin"),
            Op.Trash("bin", 2),
        ).mapIndexed { i, op -> LoggedOp(i + 1L, op) },
    )

    @Test fun aPinnedFolderBringsEverythingUnderItButNotTrash() {
        assertEquals(setOf("a", "b"), OfflinePins.expand(state, setOf("films")))
    }

    @Test fun pinnedFilesAndMissingPins() {
        assertEquals(setOf("c"), OfflinePins.expand(state, setOf("c", "nope")))
    }

    @Test fun aTrashedFolderOrFileIsNotKept() {
        assertEquals(emptySet(), OfflinePins.expand(state, setOf("bin", "gone", "d")))
    }

    @Test fun overlappingPinsCountOnce() {
        assertEquals(setOf("a", "b"), OfflinePins.expand(state, setOf("films", "old", "a")))
    }

    @Test fun thePlanFetchesWhatIsMissingAndDropsWhatIsNoLongerPinned() {
        val plan = OfflinePins.plan(expected = setOf("a", "b", "c"), present = setOf("a", "x"), inFlight = setOf("b"))
        assertEquals(setOf("c"), plan.fetch)
        assertEquals(setOf("x"), plan.drop)
    }

    @Test fun theLimitStopsAHugeFolder() {
        assertEquals(1, OfflinePins.expand(state, setOf("films"), limit = 1).size)
    }
}

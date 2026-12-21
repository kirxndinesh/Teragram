package com.teragram.core.media

import com.teragram.core.drive.DriveState
import com.teragram.core.drive.LoggedOp
import com.teragram.core.drive.Op
import com.teragram.core.drive.PartRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MediaLibraryTest {
    private var msg = 0L
    private fun put(id: String, name: String, at: Long = 0, parent: String = "lib") =
        Op.CreateFile(id, parent, name, 100, "", parts = listOf(PartRef(1, ++msg, 1, 100)), at = at)

    private val state = DriveState.replay(
        listOf(
            // Media shows the library's folders only (D-040); "root" can't be one, so the root's files stay out.
            Op.CreateFolder("lib", "root", "Movies", lib = true),
            put("outside", "Outside.Film.mkv", parent = "root"),
            put("e2", "Dark.S01E02.mkv", at = 3),
            put("e1", "Dark.S01E01.mkv", at = 2),
            put("e3", "Dark.S02E01.mkv", at = 4),
            put("f1", "Arrival.2016.mkv", at = 1),
            put("p1", "IMG_1.jpg", at = 5),
            put("doc", "notes.txt"),
            put("gone", "Old.Film.mkv"),
            Op.Trash("gone", 1),
            Op.Position("e1", ms = 3_500_000, dur = 3_600_000, at = 10), // finished
            Op.Position("f1", ms = 1_200_000, dur = 6_000_000, at = 20), // in progress
        ).mapIndexed { i, op -> LoggedOp(i + 1L, op) },
    )
    private val lib = MediaLibrary.from(state)

    @Test fun onlyLiveVideos() = assertEquals(setOf("e1", "e2", "e3", "f1"), lib.videos.map { it.id }.toSet())
    @Test fun photos() = assertEquals(listOf("p1"), lib.photos.map { it.id })
    @Test fun continueWatchingSkipsFinished() = assertEquals(listOf("f1"), lib.continueWatching.map { it.id })
    @Test fun recentlyAddedNewestFirst() = assertEquals(listOf("e3", "e2", "e1", "f1"), lib.recentlyAdded.map { it.id })

    @Test fun showsGroupedAndOrdered() {
        val dark = lib.shows.single()
        assertEquals("Dark", dark.title)
        assertEquals(listOf("e1", "e2", "e3"), dark.episodes.map { it.node.id })
        assertEquals(setOf(1, 2), dark.seasons.keys)
    }

    @Test fun upNextAfterAFinishedEpisode() = assertEquals("e2", lib.shows.single().upNext.node.id)
    @Test fun nextEpisodeCrossesSeasons() = assertEquals("e3", lib.nextEpisode(state["e2"]!!)?.id)
    @Test fun noNextAfterTheLast() = assertNull(lib.nextEpisode(state["e3"]!!))
    @Test fun filmsAreTheRest() = assertEquals(listOf("f1"), lib.films.map { it.id })
}

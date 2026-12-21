package com.teragram.core.drive

import com.teragram.core.drive.DriveState.Companion.ROOT
import com.teragram.core.media.EpisodeParser
import com.teragram.core.media.FileKinds
import com.teragram.core.media.MediaLibrary
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** D-044: what Photos shows, folders kept out of it, and photo rotation. */
class PhotosRulesTest {
    private fun log(vararg ops: Op) = ops.mapIndexed { i, op -> LoggedOp(i + 1L, op) }
    private fun file(id: String, parent: String, name: String) =
        Op.CreateFile(id, parent, name, 10, "", parts = listOf(PartRef(1, id.hashCode().toLong(), 1, 10)))

    private val state = DriveState.replay(
        log(
            Op.CreateFolder("trip", ROOT, "Trip"),
            Op.CreateFolder("raw", "trip", "Raw"),
            Op.CreateFolder("work", ROOT, "Work"),
            file("a", "trip", "beach.jpg"), file("b", "raw", "beach.NEF"), file("c", "raw", "beach2.jpeg"),
            file("d", "work", "scan.png"), file("e", "work", "phone.heic"),
        ),
    )

    @Test fun onlyPicturesTheAppCanDrawAreInPhotos() {
        assertEquals(setOf("a", "c", "d"), MediaLibrary.from(state).photos.map { it.id }.toSet())
        assertTrue(FileKinds.previewable("x.JPG", ""))
        assertFalse(FileKinds.previewable("x.nef", "image/x-nikon-nef"))
        assertFalse(FileKinds.previewable("x.heic", "image/heic"))
        assertTrue(FileKinds.previewable("noext", "image/png"))
    }

    @Test fun aHiddenFolderHidesItsSubfoldersToo() {
        val photos = MediaLibrary.from(state).photos
        assertEquals(setOf("d"), MediaLibrary.shownPhotos(state, photos, listOf("trip")).map { it.id }.toSet())
        assertEquals(setOf("a", "d"), MediaLibrary.shownPhotos(state, photos, listOf("raw")).map { it.id }.toSet())
        assertEquals(photos, MediaLibrary.shownPhotos(state, photos, emptyList()))
    }

    @Test fun rotationTurnsInQuarterStepsAndWrapsAround() {
        var s = state.apply(LoggedOp(100, Op.Rotate("a", 90)))
        assertEquals(90, s["a"]!!.rotation)
        s = s.apply(LoggedOp(101, Op.Rotate("a", 360 + 270)))
        assertEquals(270, s["a"]!!.rotation)
        s = s.apply(LoggedOp(102, Op.Rotate("a", -90)))
        assertEquals(270, s["a"]!!.rotation)
        s = s.apply(LoggedOp(103, Op.Rotate("a", 135)))
        assertEquals(90, s["a"]!!.rotation, "odd angles snap down to a quarter turn")
        assertEquals(0, s.apply(LoggedOp(104, Op.Rotate("trip", 90)))["trip"]!!.rotation, "folders don't rotate")
    }

    @Test fun rotationSurvivesTheWire() {
        val op = Op.Rotate("a", 180)
        assertEquals(op, Wire.decodeOp(Wire.encodeOp(op)))
    }

    @Test fun leadingDashesComeOffFilmTitles() {
        assertEquals("Anchakkallakokkan", EpisodeParser.filmTitle("- Anchakkallakokkan (2024) 1080p.mkv"))
        assertEquals("La La Land", EpisodeParser.filmTitle("La.La.Land.2016.mkv"))
    }
}

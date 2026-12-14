package com.teragram.core.media

import com.teragram.core.drive.DriveSearch
import com.teragram.core.drive.DriveState
import com.teragram.core.drive.LoggedOp
import com.teragram.core.drive.Op
import com.teragram.core.drive.PartRef
import com.teragram.core.stream.ByteSource
import com.teragram.core.stream.PartedSource
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EpisodeParserTest {
    @Test fun sxxexx() = assertEquals(Episode("The Office US", 2, 4), EpisodeParser.parse("The.Office.US.S02E04.1080p.WEB-DL.mkv"))
    @Test fun lowercase() = assertEquals(Episode("Dark", 1, 10), EpisodeParser.parse("dark s01e10.mp4"))
    @Test fun nxnn() = assertEquals(Episode("Friends", 3, 12), EpisodeParser.parse("Friends - 3x12 - The One.mkv"))
    @Test fun words() = assertEquals(Episode("Severance", 1, 2), EpisodeParser.parse("Severance Season 1 Episode 2.mp4"))
    @Test fun groupTag() = assertEquals(Episode("Frieren", 1, 28), EpisodeParser.parse("[SubsPlease] Frieren - S01E28 (1080p).mkv"))
    @Test fun notAnEpisode() = assertNull(EpisodeParser.parse("Arrival.2016.1080p.BluRay.mkv"))
    @Test fun resolutionIsNotAnEpisode() = assertNull(EpisodeParser.parse("clip 1920x1080.mp4"))
    @Test fun filmTitleAndYear() {
        assertEquals("Arrival", EpisodeParser.filmTitle("Arrival.2016.1080p.BluRay.mkv"))
        assertEquals(2016, EpisodeParser.year("Arrival.2016.1080p.BluRay.mkv"))
        assertEquals("Holiday Clip", EpisodeParser.filmTitle("holiday_clip.mov"))
        assertNull(EpisodeParser.year("holiday_clip.mov"))
    }
}

class FileKindsTest {
    @Test fun kinds() {
        assertEquals(FileKind.Video, FileKinds.of("a.mkv", ""))
        assertEquals(FileKind.Video, FileKinds.of("a.bin", "video/mp4"))
        assertEquals(FileKind.Image, FileKinds.of("IMG_0001.HEIC", ""))
        assertEquals(FileKind.Pdf, FileKinds.of("doc.pdf", ""))
        assertEquals(FileKind.Folder, FileKinds.of("x", "", folder = true))
        assertEquals(FileKind.Other, FileKinds.of("noext", ""))
        assertEquals("video/x-matroska", FileKinds.mimeFor("Film.MKV"))
    }
}

class SearchTest {
    private val state = DriveState.replay(
        listOf(
            Op.CreateFolder("f", "root", "Holidays"),
            Op.CreateFile("a", "f", "Café_Paris.2024.jpg", 1, "image/jpeg", parts = listOf(PartRef(1, 1, 1, 1))),
            Op.CreateFile("b", "root", "Paris notes.txt", 1, "text/plain", parts = listOf(PartRef(1, 2, 1, 1))),
            Op.CreateFile("c", "root", "old paris.txt", 1, "text/plain", parts = listOf(PartRef(1, 3, 1, 1))),
            Op.Trash("c", 1),
        ).mapIndexed { i, op -> LoggedOp(i + 1L, op) },
    )

    @Test fun wordsInAnyOrderIgnoringAccentsAndPath() {
        assertEquals(listOf("a"), DriveSearch.search(state, "paris cafe 2024").map { it.node.id })
        assertEquals(listOf("a"), DriveSearch.search(state, "holidays paris").map { it.node.id })
    }

    @Test fun trashedItemsAreHidden() = assertEquals(setOf("a", "b"), DriveSearch.search(state, "paris").map { it.node.id }.toSet())

    @Test fun prefixOfNameRanksFirst() = assertEquals("b", DriveSearch.search(state, "paris").first().node.id)

    @Test fun kindFilter() = assertEquals(listOf("b"), DriveSearch.search(state, "paris", FileKind.Text).map { it.node.id })

    @Test fun emptyQuery() = assertEquals(emptyList(), DriveSearch.search(state, "   "))
}

class PartedSourceTest {
    private class Mem(val bytes: ByteArray) : ByteSource {
        var closed = false
        override val size: Long = bytes.size.toLong()
        override fun read(position: Long, buffer: ByteArray, offset: Int, length: Int): Int {
            if (position >= size) return -1
            val n = minOf(length.toLong(), size - position).toInt()
            bytes.copyInto(buffer, offset, position.toInt(), position.toInt() + n)
            return n
        }
        override fun close() { closed = true }
    }

    private val whole = ByteArray(250) { it.toByte() }
    private val parts = listOf(whole.copyOfRange(0, 100), whole.copyOfRange(100, 200), whole.copyOfRange(200, 250))
    private val opened = mutableListOf<Mem>()
    private val source = PartedSource(parts.map { it.size.toLong() }) { i -> Mem(parts[i]).also { opened += it } }

    private fun readAll(from: Long): ByteArray {
        val out = ArrayList<Byte>()
        var pos = from
        val buf = ByteArray(64)
        while (true) {
            val n = source.read(pos, buf, 0, buf.size)
            if (n < 0) break
            for (i in 0 until n) out += buf[i]
            pos += n
        }
        return out.toByteArray()
    }

    @Test fun readsAcrossBoundaries() = assertContentEquals(whole, readAll(0))
    @Test fun seekIntoAMiddlePart() = assertContentEquals(whole.copyOfRange(150, 250), readAll(150))
    @Test fun partAt() {
        assertEquals(0, source.partAt(0)); assertEquals(0, source.partAt(99)); assertEquals(1, source.partAt(100)); assertEquals(2, source.partAt(249))
    }
    @Test fun closesThePartItLeaves() {
        readAll(0)
        assertEquals(true, opened.dropLast(1).all { it.closed })
        source.close()
        assertEquals(true, opened.last().closed)
    }
    @Test fun size() = assertEquals(250, source.size)
}

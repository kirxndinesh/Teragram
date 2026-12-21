package com.teragram.core.dav

import com.teragram.core.drive.Node
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** D-050: the network drive's names, paths and XML. */
class DavTest {
    private fun file(id: String, name: String) = Node(id, folder = false, parent = "root", name = name, size = 1)
    private fun folder(id: String, name: String) = Node(id, folder = true, parent = "root", name = name)

    @Test fun namesFromTelegramCannotClimbOrHideSeparators() {
        assertEquals("a_b", DavNames.safe("a/b"))
        assertEquals("a_b", DavNames.safe("a\\b"))
        assertEquals("_", DavNames.safe(".."))
        assertEquals("_", DavNames.safe("."))
        assertEquals("_", DavNames.safe("   "))
        assertEquals("tab_here", DavNames.safe("tab\there"))
        assertEquals("Film: Part 2.mkv", DavNames.safe("Film: Part 2.mkv"))
    }

    @Test fun longNamesKeepTheirExtension() {
        val n = DavNames.safe("x".repeat(400) + ".mkv")
        assertTrue(n.endsWith(".mkv"))
        assertTrue(n.length <= 200)
    }

    @Test fun duplicateNamesGetNumbersInAStableOrder() {
        val names = DavNames.listing(listOf(file("b", "Notes.txt"), file("a", "Notes.txt"), file("c", "notes.TXT"), folder("f", "Notes.txt")))
        assertEquals(listOf("Notes.txt", "Notes (2).txt", "Notes (3).txt", "notes (4).TXT"), names.map { it.first })
        assertEquals(listOf("f", "a", "b", "c"), names.map { it.second.id }, "folders first, then by id among equal names")
    }

    @Test fun aNumberedNameNeverClashesWithARealOne() {
        val names = DavNames.listing(listOf(file("a", "x.txt"), file("b", "x.txt"), file("c", "x (2).txt"))).map { it.first.lowercase() }
        assertEquals(names.size, names.toSet().size)
    }

    @Test fun systemClutterIsRecognised() {
        listOf(".DS_Store", "._Movie.mkv", ".localized", ".metadata_never_index", "Thumbs.db", "desktop.ini", "Icon\r").forEach { assertTrue(DavNames.clutter(it), it) }
        // An app's own hidden temp file is data, not clutter (safe saves rename it over the real file).
        listOf("Movie.mkv", "notes.txt", "Icon.png", ".sb-1a2b-notes", "~\$report.docx").forEach { assertFalse(DavNames.clutter(it), it) }
        listOf(".sb-1a2b-notes", "~\$report.docx").forEach { assertTrue(DavNames.hidden(it), it) }
    }

    @Test fun pathsDecodeAndRejectClimbing() {
        assertEquals(listOf("tok", "Teragram", "My Films", "été.mkv"), DavPaths.parse("/tok/Teragram/My%20Films/%C3%A9t%C3%A9.mkv"))
        assertEquals(listOf("tok", "a"), DavPaths.parse("http://127.0.0.1:8080/tok/a/?x=1"))
        assertNull(DavPaths.parse("/tok/../etc/passwd"))
        assertNull(DavPaths.parse("/tok/%2E%2E/x"))
        assertNull(DavPaths.parse("/tok/a%2Fb"), "an encoded slash would hide a separator")
        assertNull(DavPaths.parse("/tok/a%00b"))
        assertNull(DavPaths.parse("/tok/%zz"))
        assertNull(DavPaths.parse("/tok/%C3"), "cut UTF-8")
        assertNull(DavPaths.parse("tok/a"))
        assertEquals(emptyList(), DavPaths.parse("/"))
    }

    @Test fun hrefsRoundTrip() {
        val segs = listOf("tok", "Teragram", "Holiday & friends", "100% <done>.mp4", "日本")
        val href = DavPaths.href(segs, collection = false)
        assertFalse(href.contains(' ') || href.contains('<') || href.contains('&'))
        assertEquals(segs, DavPaths.parse(href))
        assertTrue(DavPaths.href(segs.take(2), collection = true).endsWith("/"))
    }

    @Test fun xmlEscapesEverythingFromTheDrive() {
        val xml = DavXml.multistatus(listOf(DavEntry("/t/a", "<b>&\"'", collection = false, size = 5, modified = "m", created = "c", etag = "e\"x", mime = "text/plain")), quota = 10L to 20L)
        assertFalse(xml.contains("<b>"))
        assertTrue(xml.contains("&lt;b&gt;&amp;&quot;&apos;"))
        assertTrue(xml.contains("<D:getcontentlength>5</D:getcontentlength>"))
        assertTrue(xml.contains("<D:quota-available-bytes>20</D:quota-available-bytes>"))
        assertEquals("a_b", DavXml.escape("a\u0001b"))
    }
}

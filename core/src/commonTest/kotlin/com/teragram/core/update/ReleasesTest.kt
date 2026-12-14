package com.teragram.core.update

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReleasesTest {
    @Test fun versionsOrder() {
        val order = listOf("0.9.9", "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-beta", "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0", "1.0.1", "1.10.0", "2.0.0")
        val parsed = order.map { assertNotNull(SemVer.parse(it), it) }
        assertEquals(parsed, parsed.shuffled(kotlin.random.Random(1)).sorted())
        assertEquals(SemVer(1, 2, 3), SemVer.parse("v1.2.3"))
        assertEquals(SemVer(1, 2, 3), SemVer.parse("1.2.3+build.7"))
        assertNull(SemVer.parse("1.2"))
        assertNull(SemVer.parse("latest"))
        assertNull(SemVer.parse("1.2.3; rm -rf"))
    }

    private fun release(tag: String, url: String = "https://github.com/me/tg/releases/tag/$tag", extra: String = "") =
        """{"tag_name":"$tag","html_url":"$url","body":"Fixes","draft":false,"prerelease":false$extra}"""

    @Test fun newerReleasesOnly() {
        assertEquals("1.1.0", Releases.newerRelease(release("v1.1.0"), "me/tg", "1.0.0")?.version)
        assertNull(Releases.newerRelease(release("v1.0.0"), "me/tg", "1.0.0"))
        assertNull(Releases.newerRelease(release("v0.9.0"), "me/tg", "1.0.0"))
        assertTrue(Releases.newerRelease(release("v1.0.0"), "me/tg", "1.0.0-beta.1") != null)
    }

    @Test fun draftsPreReleasesAndForeignLinksAreIgnored() {
        assertNull(Releases.newerRelease(release("v2.0.0", extra = ""","draft":true"""), "me/tg", "1.0.0"))
        assertNull(Releases.newerRelease(release("v2.0.0").replace("\"prerelease\":false", "\"prerelease\":true"), "me/tg", "1.0.0"))
        // Whatever html_url says, the link is always this repo's page for the tag.
        for (url in listOf("https://evil.example/releases/x", "https://github.com/me/tg/releases/../../../attacker/x/releases/download/v9/Teragram.dmg")) {
            assertEquals("https://github.com/me/tg/releases/tag/v2.0.0", Releases.newerRelease(release("v2.0.0", url = url), "me/tg", "1.0.0")?.pageUrl)
        }
        assertNull(Releases.newerRelease("not json", "me/tg", "1.0.0"))
        assertNull(Releases.newerRelease("""{"tag_name":"../x"}""", "me/tg", "1.0.0"))
    }
}

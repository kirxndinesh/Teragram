package com.teragram.core.log

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppLogTest {
    @Test fun scrubsPhoneNumbersTokensPathsAndQuotedNames() {
        val s = AppLog.scrub("Moved “Passport scan.pdf” from /Users/kiran/Documents/tax/ +91 98765 43210 token=Zm9vYmFyYmF6cXV4cXV1eHF1dXhxdXV4cXV1eA== msg 123456")
        assertFalse("Passport" in s, s)
        assertFalse("kiran" in s, s)
        assertFalse("98765" in s, s)
        assertFalse("Zm9vYmFy" in s, s)
        assertTrue("123456" in s, "short numbers like ids stay: $s")
    }

    @Test fun keepsOrdinaryWords() {
        assertEquals("upload done: 3 parts, 12 MB", AppLog.scrub("upload done: 3 parts, 12 MB"))
    }

    @Test fun writesAndExports() {
        val dir = kotlin.io.path.createTempDirectory("tglog").toFile()
        AppLog.init(dir)
        AppLog.info("test", "hello")
        AppLog.error("test", "boom", IllegalStateException("for /Users/x/secret.txt"))
        val out = AppLog.export()
        assertTrue("I test: hello" in out)
        assertTrue("IllegalStateException" in out)
        assertFalse("secret.txt" in out)
        dir.deleteRecursively()
    }
}

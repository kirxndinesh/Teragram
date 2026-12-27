package com.teragram.core.telegram

import com.teragram.core.drive.CaptionTag
import com.teragram.core.drive.PartRef
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** D-071: a file's record must only ever point at its own message. */
class SendOutcomesTest {
    @Test fun sameTemporaryIdInAnotherChatIsNotThisSend() = runTest {
        val o = SendOutcomes()
        o.record(chatId = -1, tempId = 7, realId = 300)
        val other = async { o.await(chatId = -2, tempId = 7, timeoutMs = 1_000) }
        yield()
        assertFalse(other.isCompleted, "the other chat's outcome must not end this wait")
        o.record(chatId = -2, tempId = 7, realId = 400)
        assertEquals(400, other.await())
        assertEquals(300, o.await(-1, 7, 1_000))
    }

    @Test fun anOutcomeIsUsedOnce() = runTest {
        val o = SendOutcomes()
        o.record(-1, 7, 300)
        assertEquals(300, o.await(-1, 7, 1_000))
        assertNull(o.await(-1, 7, 1_000))
    }

    @Test fun failedAndCancelledSends() = runTest {
        val o = SendOutcomes()
        o.record(-1, 7, null)
        assertNull(o.await(-1, 7, 1_000))
        o.record(-1, 8, 300)
        o.forget(-1, 8)
        assertNull(o.await(-1, 8, 1_000))
    }

    @Test fun aPartOnlyMatchesItsOwnMessage() {
        val tag = CaptionTag("abcdefgh12", 1, 1, "", null)
        val sent = MessageMedia(-1, 300, 5, 1_000, "a.jpg", "image/jpeg", 0, caption = tag.encode())
        assertTrue(sent.isPart("abcdefgh12", 1, 1_000))
        assertFalse(sent.isPart("zzzzzzzz12", 1, 1_000), "another file's message")
        assertFalse(sent.isPart("abcdefgh12", 2, 1_000), "another part")
        assertFalse(sent.isPart("abcdefgh12", 1, 999), "another size")
        assertTrue(sent.contradicts(PartRef(-1, 300, 1, 999)))
        assertFalse(sent.contradicts(PartRef(-1, 300, 1, 1_000)))
        // Files posted by other apps carry no tag, so there is nothing to hold them to.
        assertFalse(sent.copy(caption = "hello").contradicts(PartRef(-1, 300, 1, 999)))
    }
}

package com.teragram.core.drive

import com.teragram.core.drive.DriveState.Companion.ROOT
import com.teragram.core.media.MediaLibrary
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** D-040: folders backed by Telegram channels, and the Media library made from chosen folders. */
class ChannelFolderTest {
    private val kdf = VaultKdf(65_536, 3, 1, "c2FsdA==")
    private fun log(vararg ops: Op) = ops.mapIndexed { i, op -> LoggedOp(i + 1L, op) }
    private fun video(id: String, parent: String) = Op.CreateFile(id, parent, "$id.mkv", 10, "video/x-matroska", parts = listOf(PartRef(1, id.hashCode().toLong(), 1, 10)))

    private val state = DriveState.replay(
        log(
            Op.CreateFolder("movies", ROOT, "Movies", chat = -100, post = true, lib = true),
            Op.CreateFolder("sub", "movies", "Classics"),
            Op.CreateFolder("linked", ROOT, "Someone's channel", chat = -200, post = false),
            Op.CreateFolder("plain", ROOT, "Documents"),
            Op.CreateFolder("v", ROOT, "Vault"),
            Op.VaultCreate("v", kdf, "p", "r"),
            video("m1", "movies"), video("m2", "sub"), video("l1", "linked"), video("d1", "plain"),
        ),
    )

    @Test fun uploadsGoToTheNearestPostingChannel() {
        assertEquals(-100, state.uploadChat("movies"))
        assertEquals(-100, state.uploadChat("sub"), "a subfolder uses its parent's channel")
        assertEquals(0, state.uploadChat("plain"), "ordinary folders use the Storage channel")
        assertEquals(0, state.uploadChat(ROOT))
    }

    @Test fun aChannelSomeoneElseRunsNeverReceivesUploads() = assertEquals(0, state.uploadChat("linked"))

    @Test fun vaultsNeverPostToAChannel() {
        assertEquals(0, state.uploadChat("v"))
        // A plain op can't make a folder inside a Vault at all, so it can't make a channel one there either.
        val s = state.apply(LoggedOp(100, Op.CreateFolder("inner", "v", "Inner", chat = -300, post = true)))
        assertEquals(0, s["inner"]?.chat ?: 0)
        // And a channel folder can't become a Vault.
        val t = s.apply(LoggedOp(101, Op.VaultCreate("linked", kdf, "p", "r")))
        assertNull(t["linked"]?.vault)
    }

    @Test fun mediaShowsOnlyLibraryFolders() {
        val lib = MediaLibrary.from(state)
        assertEquals(setOf("m1", "m2"), lib.videos.map { it.id }.toSet())
    }

    @Test fun anyFolderCanJoinOrLeaveTheLibrary() {
        val on = state.apply(LoggedOp(100, Op.Library("plain", true)))
        assertTrue(on.inLibrary("d1"))
        assertEquals(setOf("m1", "m2", "d1"), MediaLibrary.from(on).videos.map { it.id }.toSet())
        val off = on.apply(LoggedOp(101, Op.Library("movies", false)))
        assertFalse(off.inLibrary("m2"))
        // Files can't be marked, only folders.
        assertFalse(state.apply(LoggedOp(102, Op.Library("l1", true))).inLibrary("l1"))
    }

    @Test fun boundChatsSkipTrashAndPickOneFolderPerChannel() {
        val s = state.apply(LoggedOp(100, Op.CreateFolder("aaa-dup", ROOT, "Movies", chat = -100)))
            .apply(LoggedOp(101, Op.Trash("linked", 5)))
        assertEquals(mapOf(-100L to "aaa-dup"), s.boundChats())
    }

    @Test fun channelFieldsSurviveTheWireAndOldOpsStillDecode() {
        val op = Op.CreateFolder("x", ROOT, "Movies", chat = -1001234567890, post = true, lib = true)
        assertEquals(op, Wire.decodeOp(Wire.encodeOp(op)))
        assertEquals(Op.Library("x", true), Wire.decodeOp(Wire.encodeOp(Op.Library("x", true))))
        // Folders written before D-040 have none of the new fields.
        val old = Wire.decodeOp(Wire.encodeOp(Op.CreateFolder("y", ROOT, "Old")))
        assertEquals(Op.CreateFolder("y", ROOT, "Old"), old)
        assertEquals(0, (old as Op.CreateFolder).chat)
    }
}

package com.teragram.core.drive

import com.teragram.core.drive.DriveState.Companion.ROOT
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VaultMergeTest {
    private val kdf = VaultKdf(65_536, 3, 1, "c2FsdA==")
    private fun file(id: String, parent: String, k: String = "") =
        Op.CreateFile(id, parent, "$id.bin", 10, "", parts = listOf(PartRef(1, 1, 1, 42)), k = k)

    private fun base(vararg extra: Op) = DriveState.replay(
        (listOf(Op.CreateFolder("v", ROOT, "Vault"), Op.VaultCreate("v", kdf, "p", "r"), Op.CreateFolder("docs", ROOT, "Docs"), file("plain", "docs")) + extra)
            .mapIndexed { i, op -> LoggedOp(i + 1L, op) },
    )

    @Test fun aVaultNeedsAnEmptyPlainFolder() {
        val s = DriveState.replay(
            listOf(Op.CreateFolder("a", ROOT, "A"), file("x", "a"), Op.VaultCreate("a", kdf, "p", "r"), Op.VaultCreate(ROOT, kdf, "p", "r"))
                .mapIndexed { i, op -> LoggedOp(i + 1L, op) },
        )
        assertNull(s["a"]!!.vault)
        assertNull(s[ROOT]!!.vault)
        assertNotNull(base()["v"]!!.vault)
    }

    @Test fun sealedOpsAreKeptOnlyForVaults() {
        val s = base(Op.Sealed("v", "AAA"), Op.Sealed("docs", "BBB"))
        assertEquals(listOf(SealedEntry("v", "AAA")), s.sealed)
    }

    @Test fun openedOpsBuildTheTreeWithKeysInMemory() {
        val s = VaultMerge.merge(base(), "v", listOf(Op.CreateFolder("in", "v", "Inner"), file("f", "in", k = "S0VZ"), Op.Rename("f", "secret.pdf")))
        assertEquals("secret.pdf", s["f"]!!.name)
        assertEquals("S0VZ", s["f"]!!.key)
        assertEquals("v", s.vaultOf("f"))
        assertTrue(s["f"]!!.encrypted)
    }

    @Test fun plainOpsCantCarryAKey() {
        // A plain op carrying a file key is a leak or a forgery: it's refused outright.
        val s = base(file("leak", "docs", k = "S0VZ"))
        assertNull(s["leak"])
    }

    @Test fun openedOpsCantReachOutsideTheVault() {
        val s = VaultMerge.merge(
            base(), "v",
            listOf(
                Op.Rename("plain", "pwned"), Op.Trash("docs", 1), Op.Purge("plain"), Op.Move("plain", "v"),
                Op.CreateFolder("out", ROOT, "Outside"), Op.Rename("v", "renamed vault"), Op.Purge("v"),
                file("ok", "v"), Op.Move("ok", "docs"),
            ),
        )
        assertEquals("plain.bin", s["plain"]!!.name)
        assertNull(s["docs"]!!.trashedAt)
        assertEquals("docs", s["plain"]!!.parent)
        assertNull(s["out"])
        assertEquals("Vault", s["v"]!!.name)
        assertEquals("v", s["ok"]!!.parent)
    }

    @Test fun batchesAreCheckedOpByOp() {
        val s = VaultMerge.merge(base(), "v", listOf(Op.Batch("b", listOf(Op.CreateFolder("a", "v", "A"), file("f", "a"), Op.Rename("plain", "x")))))
        assertNotNull(s["f"])
        assertEquals("plain.bin", s["plain"]!!.name)
    }

    @Test fun aRestoredOrphanStaysInTheVault() {
        val s = VaultMerge.merge(
            base(), "v",
            listOf(Op.CreateFolder("a", "v", "A"), file("f", "a"), Op.Trash("f", 1), Op.Purge("a"), Op.Restore("f")),
        )
        // "f" went with "a" when "a" was purged, so restore finds nothing; nothing leaks out.
        assertNull(s["f"])
        assertTrue(s.nodes.values.none { it.parent == DriveState.RECOVERED && it.key.isNotEmpty() })
    }

    @Test fun purgingTheVaultKeepsItsKeysAndSealedOps() {
        val s = base(Op.Sealed("v", "AAA"), Op.Purge("v"))
        assertEquals(1, s.sealed.size)
        assertNull(s["v"])
        assertNotNull(s.detachedVaults["v"])
    }

    @Test fun plainOpsCantActInsideAVault() {
        val inner = VaultMerge.merge(base(), "v", listOf(Op.CreateFolder("in", "v", "Inner"), file("f", "in", k = "S0VZ")))
        // Applied as plain ops on top of the opened view: all ignored.
        val after = listOf(
            Op.Rename("f", "pwned"), Op.Trash("f", 1), Op.Move("f", "docs"), Op.Move("plain", "in"),
            Op.CreateFile("x", "in", "fake.pdf", 1, "", parts = listOf(PartRef(1, 9, 1, 1))), Op.CreateFolder("y", "v", "Fake"), Op.Purge("in"),
        ).fold(inner) { s, op -> s.applyLocal(op) }
        assertEquals("f.bin", after["f"]!!.name)
        assertNull(after["f"]!!.trashedAt)
        assertEquals("in", after["f"]!!.parent)
        assertEquals("docs", after["plain"]!!.parent)
        assertNull(after["x"]); assertNull(after["y"]); assertNotNull(after["in"])
    }

    @Test fun aForgedSnapshotCantPlantFilesOrKeysInAVault() {
        val forged = base().copy(nodes = base().nodes + ("fake" to Node("fake", false, "v", "fake.pdf", key = "QVRUQUNLRVI=")))
        val restored = Wire.decodeSnapshot(Wire.encodeSnapshot(forged))!!
        assertEquals("", restored["fake"]!!.key, "keys are never read from a snapshot")
        assertNull(restored.withoutVaultContents()["fake"])
    }

    @Test fun aSealedFileWinsOverAPlainSquatterWithItsId() {
        val squatted = base(file("f", "docs"))
        val s = VaultMerge.merge(squatted, "v", listOf(file("f", "v", k = "S0VZ")))
        assertEquals("v", s["f"]!!.parent)
        assertEquals("S0VZ", s["f"]!!.key)
    }
}

class VaultSlotHistoryTest {
    private val kdf = VaultKdf(65_536, 3, 1, "c2FsdA==")

    @Test fun aReplacedSlotIsKeptSoAForgedOneCantLockTheUserOut() {
        val s = DriveState.replay(
            listOf(
                Op.CreateFolder("v", DriveState.ROOT, "Vault"),
                Op.VaultCreate("v", kdf, "p1", "r1"),
                Op.VaultCreate("v", kdf, "forged", "forged"),
            ).mapIndexed { i, op -> LoggedOp(i + 1L, op) },
        )
        val slots = s["v"]!!.vault!!
        assertEquals("forged", slots.pass)
        assertEquals(listOf("p1"), slots.older.map { it.pass })
        assertEquals(listOf("r1"), slots.older.map { it.recovery })
    }

    @Test fun historyIsBounded() {
        val ops = listOf<Op>(Op.CreateFolder("v", DriveState.ROOT, "Vault")) + List(20) { Op.VaultCreate("v", kdf, "p$it", "r$it") }
        val s = DriveState.replay(ops.mapIndexed { i, op -> LoggedOp(i + 1L, op) })
        assertEquals(DriveState.MAX_SLOT_HISTORY, s["v"]!!.vault!!.older.size)
        assertTrue(s["v"]!!.vault!!.older.all { it.older.isEmpty() })
    }
}

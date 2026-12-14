package com.teragram.core.vault

import com.teragram.core.drive.DriveState
import com.teragram.core.drive.DriveState.Companion.ROOT
import com.teragram.core.drive.LoggedOp
import com.teragram.core.drive.Op
import com.teragram.core.drive.PartRef
import com.teragram.core.drive.VaultKdf
import com.teragram.core.drive.VaultMerge
import com.teragram.core.drive.Wire
import com.teragram.core.stream.ByteSource
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The Vault end to end, without Telegram: create, seal ops, sync them as Index messages, save a
 * snapshot, unlock on "another device" with the passphrase or the recovery key, and stream a file.
 */
class VaultFlowTest {
    private val vaultId = "vvvvvvvvvvvvvvvvvvvvvvvvvv"
    private val fileId = "ffffffffffffffffffffffffff"
    private val secretName = "Passport — পরিবার.pdf"

    @Test fun wholeFlow() {
        // Device A creates the Vault.
        val master = VaultCrypto.randomKey()
        val recovery = VaultCrypto.randomKey()
        val params = VaultCrypto.KdfParams(memoryKib = 19_456, passes = 2, salt = VaultCrypto.b64(Random(1).nextBytes(16)))
        val pass = VaultCrypto.passphraseKey("correct horse battery".toCharArray(), params)
        val create = Op.VaultCreate(
            vaultId, VaultKdf(params.memoryKib, params.passes, params.parallelism, params.salt),
            VaultCrypto.wrapSlot(pass, master, vaultId, "pass"),
            VaultCrypto.wrapSlot(VaultCrypto.recoveryKey(recovery, vaultId), master, vaultId, "recovery"),
        )
        val opsKey = VaultCrypto.opsKey(master)
        val fileKey = VaultCrypto.randomKey()
        val plain = Random(2).nextBytes(3 * RecordCipher.RECORD + 99)
        val cipher = ByteArrayOutputStream().also { RecordCipher.encrypt(ByteArrayInputStream(plain), plain.size.toLong(), it, fileKey, fileId) }.toByteArray()
        val put = Op.CreateFile(fileId, vaultId, secretName, plain.size.toLong(), "application/pdf", sha256 = "ab", parts = listOf(PartRef(1, 7, 1, cipher.size.toLong())), k = VaultCrypto.b64(fileKey))
        val sealed = Op.Sealed(vaultId, VaultCrypto.sealOp(opsKey, Wire.opJson(put), vaultId))

        // What Telegram stores: the Index messages and, later, a snapshot.
        val messages = listOf(Op.CreateFolder(vaultId, ROOT, "Vault"), create, sealed).map(Wire::encodeOp)
        messages.forEach { m ->
            assertTrue(secretName !in m && "পরিবার" !in m && VaultCrypto.b64(fileKey) !in m, "leak in $m")
        }
        val synced = DriveState.replay(messages.mapIndexed { i, m -> LoggedOp(i + 1L, Wire.decodeOp(m)!!) })
        val snapshot = Wire.encodeSnapshot(synced)
        assertTrue(secretName !in snapshot && VaultCrypto.b64(fileKey) !in snapshot)
        assertNull(synced[fileId], "locked: the file isn't in the Drive at all")

        // Device B unlocks with the passphrase…
        val onB = Wire.decodeSnapshot(snapshot)!!
        val slots = onB[vaultId]!!.vault!!
        val kek = VaultCrypto.passphraseKey("correct horse battery".toCharArray(), params.copy(salt = slots.kdf.salt))
        val masterB = assertNotNull(VaultCrypto.unwrapSlot(kek, slots.pass, vaultId, "pass"))
        assertNull(VaultCrypto.unwrapSlot(VaultCrypto.passphraseKey("wrong".toCharArray(), params), slots.pass, vaultId, "pass"))
        // …or with the recovery key as typed by a person.
        val typed = VaultCrypto.formatRecovery(recovery).uppercase()
        val masterR = assertNotNull(VaultCrypto.unwrapSlot(VaultCrypto.recoveryKey(VaultCrypto.parseRecovery(typed)!!, vaultId), slots.recovery, vaultId, "recovery"))
        assertContentEquals(masterB, masterR)

        val opened = onB.sealed.filter { it.vault == vaultId }.mapNotNull { VaultCrypto.openOp(VaultCrypto.opsKey(masterB), it.c, vaultId)?.let(Wire::opFromJson) }
        val view = VaultMerge.merge(onB, vaultId, opened)
        val node = assertNotNull(view[fileId])
        assertEquals(secretName, node.name)
        assertEquals(vaultId, view.vaultOf(fileId))

        // Stream it back, seeking around.
        val src = DecryptingSource(Bytes(cipher), VaultCrypto.unb64(node.key), node.id)
        val buf = ByteArray(1000)
        for (p in listOf(0L, RecordCipher.RECORD - 10L, 2L * RecordCipher.RECORD + 5, plain.size - 50L)) {
            val n = src.read(p, buf, 0, buf.size)
            assertContentEquals(plain.copyOfRange(p.toInt(), p.toInt() + n), buf.copyOf(n))
        }
    }

    @Test fun sealedBatchesStayUnderTheMessageLimit() {
        val k = VaultCrypto.opsKey(VaultCrypto.randomKey())
        val ops = List(300) { i ->
            Op.CreateFile(
                "f" + i.toString().padStart(25, '0'), vaultId, "পরিবারের ছবি — দুর্গা পূজা ${"নাম".repeat(10)} $i.jpg", 1, "image/jpeg",
                sha256 = "0".repeat(64), parts = listOf(PartRef(-1001234567890, 123456L + i, 1, 99)), k = VaultCrypto.b64(VaultCrypto.randomKey()),
            )
        }
        val packed = Wire.pack(ops, Wire.SEALED_BUDGET) { it.encodeToByteArray().size }
        assertTrue(packed.size < ops.size, "batching should combine ops")
        for (p in packed) {
            val text = Wire.encodeOp(Op.Sealed(vaultId, VaultCrypto.sealOp(k, Wire.opJson(p), vaultId)))
            assertTrue(text.length <= Wire.MAX_MESSAGE, "sealed batch is ${text.length} chars")
        }
    }

    private class Bytes(private val b: ByteArray) : ByteSource {
        override val size = b.size.toLong()
        override fun read(position: Long, buffer: ByteArray, offset: Int, length: Int): Int {
            if (position >= b.size) return -1
            val n = minOf(length, b.size - position.toInt())
            System.arraycopy(b, position.toInt(), buffer, offset, n)
            return n
        }
        override fun close() {}
    }
}

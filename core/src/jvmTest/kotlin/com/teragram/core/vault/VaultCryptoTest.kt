package com.teragram.core.vault

import com.teragram.core.stream.ByteSource
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VaultCryptoTest {
    private val vaultId = "abcdefghijklmnopqrstuvwxyz"

    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }

    @Test fun argon2idMatchesTheReferenceImplementation() {
        // Argon2 reference test vector (phc-winner-argon2 test.c): argon2id, v=0x13, t=2, m=2^16 KiB, p=1.
        val key = VaultCrypto.passphraseKey(
            "password".toCharArray(),
            VaultCrypto.KdfParams(memoryKib = 65_536, passes = 2, parallelism = 1, salt = VaultCrypto.b64("somesalt".encodeToByteArray())),
        )
        assertEquals("09316115d5cf24ed5a15a31a3ba326e5cf32edc24702987c02b6566f61913cf7", hex(key))
    }

    @Test fun weakKdfSettingsAreRefused() {
        val salt = VaultCrypto.b64(ByteArray(16))
        assertFailsWith<VaultCrypto.VaultException> { VaultCrypto.passphraseKey("x".toCharArray(), VaultCrypto.KdfParams(memoryKib = 1_024, salt = salt)) }
        assertFailsWith<VaultCrypto.VaultException> { VaultCrypto.passphraseKey("x".toCharArray(), VaultCrypto.KdfParams(passes = 1, salt = salt)) }
    }

    @Test fun slotsOpenOnlyWithTheRightKeyVaultAndKind() {
        val master = VaultCrypto.randomKey()
        val kek = VaultCrypto.randomKey()
        val slot = VaultCrypto.wrapSlot(kek, master, vaultId, "pass")
        assertContentEquals(master, VaultCrypto.unwrapSlot(kek, slot, vaultId, "pass"))
        assertNull(VaultCrypto.unwrapSlot(VaultCrypto.randomKey(), slot, vaultId, "pass"))
        assertNull(VaultCrypto.unwrapSlot(kek, slot, "zyxwvutsrqponmlkjihgfedcba", "pass"))
        assertNull(VaultCrypto.unwrapSlot(kek, slot, vaultId, "recovery"))
        val bytes = VaultCrypto.unb64(slot).also { it[20] = (it[20].toInt() xor 1).toByte() }
        assertNull(VaultCrypto.unwrapSlot(kek, VaultCrypto.b64(bytes), vaultId, "pass"))
    }

    @Test fun recoveryKeyRoundTripsAndCatchesTypos() {
        repeat(20) {
            val key = VaultCrypto.randomKey()
            val text = VaultCrypto.formatRecovery(key)
            assertEquals(55, text.count { it != '-' })
            assertContentEquals(key, VaultCrypto.parseRecovery(text))
            assertContentEquals(key, VaultCrypto.parseRecovery(" " + text.uppercase().replace("-", " ") + "\n"))
            val typo = text.toCharArray().also { c -> val i = c.indexOfFirst { it != '-' }; c[i] = if (c[i] == 'a') 'b' else 'a' }.concatToString()
            assertNull(VaultCrypto.parseRecovery(typo))
        }
        assertNull(VaultCrypto.parseRecovery("too-short"))
    }

    @Test fun recoveryKeyIsBoundToItsVault() {
        val r = VaultCrypto.randomKey()
        val a = VaultCrypto.recoveryKey(r, vaultId)
        val b = VaultCrypto.recoveryKey(r, "zyxwvutsrqponmlkjihgfedcba")
        assertTrue(!a.contentEquals(b))
    }

    @Test fun sealedOpsOpenOnlyInTheirVault() {
        val k = VaultCrypto.opsKey(VaultCrypto.randomKey())
        val blob = VaultCrypto.sealOp(k, """{"op":"ren","id":"x","name":"secret.pdf"}""", vaultId)
        assertTrue("secret" !in String(VaultCrypto.unb64(blob), Charsets.ISO_8859_1))
        assertEquals("""{"op":"ren","id":"x","name":"secret.pdf"}""", VaultCrypto.openOp(k, blob, vaultId))
        assertNull(VaultCrypto.openOp(k, blob, "zyxwvutsrqponmlkjihgfedcba"))
        assertNull(VaultCrypto.openOp(VaultCrypto.opsKey(VaultCrypto.randomKey()), blob, vaultId))
        assertNull(VaultCrypto.openOp(k, "AAAA", vaultId))
    }

    @Test fun composedAndDecomposedPassphrasesGiveTheSameKey() {
        val params = VaultCrypto.KdfParams(memoryKib = 19_456, passes = 2, salt = VaultCrypto.b64(ByteArray(16)))
        val composed = VaultCrypto.passphraseKey("caf\u00e9 crème".toCharArray(), params)
        val decomposed = VaultCrypto.passphraseKey("cafe\u0301 cre\u0300me".toCharArray(), params)
        assertContentEquals(composed, decomposed)
    }

    @Test fun onlyTheCommittedMasterKeyIsAccepted() {
        val master = VaultCrypto.randomKey()
        val check = VaultCrypto.masterCheck(master, vaultId)
        assertTrue(VaultCrypto.checksOut(master, vaultId, check))
        assertTrue(!VaultCrypto.checksOut(VaultCrypto.randomKey(), vaultId, check))
        assertTrue(!VaultCrypto.checksOut(master, "zyxwvutsrqponmlkjihgfedcba", check))
        assertTrue(!VaultCrypto.checksOut(master, vaultId, ""))
    }

    @Test fun aSlotMustHoldA32ByteKey() {
        val kek = VaultCrypto.randomKey()
        assertNull(VaultCrypto.unwrapSlot(kek, VaultCrypto.wrapSlot(kek, ByteArray(16), vaultId, "pass"), vaultId, "pass"))
    }

    @Test fun hkdfMatchesRfc5869TestCase1() {
        val ikm = ByteArray(22) { 0x0b }
        val salt = ByteArray(13) { it.toByte() }
        val info = ByteArray(10) { (0xf0 + it).toByte() }
        assertEquals(
            "3cb25f25faacd57a90434f64d0362f2a2d2d0a90cf1a5a4c5db02d56ecc4c5bf34007208d5b887185865",
            hex(VaultCrypto.hkdf(ikm, salt, info, 42)),
        )
    }
}

class RecordCipherTest {
    private val nodeId = "abcdefghijklmnopqrstuvwxyz"
    private val key = VaultCrypto.randomKey()

    private fun encrypt(plain: ByteArray, id: String = nodeId, k: ByteArray = key): ByteArray {
        val out = ByteArrayOutputStream()
        val n = RecordCipher.encrypt(ByteArrayInputStream(plain), plain.size.toLong(), out, k, id)
        assertEquals(n, out.size().toLong())
        return out.toByteArray()
    }

    private fun decrypt(c: ByteArray, id: String = nodeId): ByteArray =
        ByteArrayOutputStream().also { RecordCipher.decrypt(ByteArrayInputStream(c), it, key, id) }.toByteArray()

    private val r = RecordCipher.RECORD

    @Test fun roundTripsEverySizeAroundRecordBoundaries() {
        for (len in listOf(0, 1, 100, r - 1, r, r + 1, 3 * r + 5)) {
            val plain = Random(len).nextBytes(len)
            val c = encrypt(plain)
            assertEquals(RecordCipher.cipherLength(len.toLong()), c.size.toLong(), "length $len")
            assertContentEquals(plain, decrypt(c), "length $len")
        }
    }

    @Test fun anyChangedByteIsCaught() {
        val c = encrypt(Random(1).nextBytes(2 * r + 10))
        for (at in listOf(9, 20, RecordCipher.HEADER + 5, RecordCipher.HEADER + r + 16 + 3, c.size - 1)) {
            val bad = c.copyOf().also { it[at] = (it[at].toInt() xor 0x40).toByte() }
            assertFailsWith<VaultCrypto.VaultException>("byte $at") { decrypt(bad) }
        }
    }

    @Test fun truncationExtensionAndSwapsAreCaught() {
        val c = encrypt(Random(2).nextBytes(2 * r + 10))
        assertFailsWith<VaultCrypto.VaultException> { decrypt(c.copyOf(c.size - 10)) }
        // Dropping the whole last record: the header still says three records.
        assertFailsWith<VaultCrypto.VaultException> { decrypt(c.copyOf(RecordCipher.HEADER + 2 * (r + 16))) }
        assertFailsWith<VaultCrypto.VaultException> { decrypt(c + ByteArray(5)) }
        val rec = r + 16
        val swapped = c.copyOf().also { s ->
            System.arraycopy(c, RecordCipher.HEADER + rec, s, RecordCipher.HEADER, rec)
            System.arraycopy(c, RecordCipher.HEADER, s, RecordCipher.HEADER + rec, rec)
        }
        assertFailsWith<VaultCrypto.VaultException> { decrypt(swapped) }
    }

    @Test fun aFileCantPassAsAnother() {
        val c = encrypt(Random(3).nextBytes(500))
        assertFailsWith<VaultCrypto.VaultException> { decrypt(c, "zyxwvutsrqponmlkjihgfedcba") }
    }

    @Test fun sameFileAndKeyTwiceNeverRepeatARecord() {
        // A retry re-encrypts with the same file key: the records themselves must differ (no GCM nonce reuse).
        val plain = Random(4).nextBytes(1000)
        val a = encrypt(plain).copyOfRange(RecordCipher.HEADER, RecordCipher.HEADER + 1000)
        val b = encrypt(plain).copyOfRange(RecordCipher.HEADER, RecordCipher.HEADER + 1000)
        assertTrue(!a.contentEquals(b))
    }

    private class Bytes(private val b: ByteArray) : ByteSource {
        override val size = b.size.toLong()
        override fun read(position: Long, buffer: ByteArray, offset: Int, length: Int): Int {
            if (position >= b.size) return -1
            // Short reads on purpose, like a stream that is still downloading.
            val n = minOf(length, b.size - position.toInt(), 70_000)
            System.arraycopy(b, position.toInt(), buffer, offset, n)
            return n
        }
        override fun close() {}
    }

    @Test fun decryptingSourceReadsAnyPosition() {
        val plain = Random(5).nextBytes(3 * r + 777)
        val src = DecryptingSource(Bytes(encrypt(plain)), key, nodeId)
        assertEquals(plain.size.toLong(), src.size)
        val rnd = Random(6)
        val positions = listOf(0L, 1L, r - 1L, r.toLong(), r + 1L, 3L * r, plain.size - 1L) + List(40) { rnd.nextLong(plain.size.toLong()) }
        for (p in positions) {
            val buf = ByteArray(4096)
            val n = src.read(p, buf, 0, buf.size)
            assertTrue(n > 0)
            assertContentEquals(plain.copyOfRange(p.toInt(), p.toInt() + n), buf.copyOf(n), "at $p")
        }
        assertEquals(-1, src.read(plain.size.toLong(), ByteArray(1), 0, 1))
        src.close()
    }

    @Test fun decryptingSourceRefusesATamperedRecordAndAWrongSize() {
        val c = encrypt(Random(7).nextBytes(2 * r))
        val bad = c.copyOf().also { it[RecordCipher.HEADER + r + 16 + 9] = 1 }
        val src = DecryptingSource(Bytes(bad), key, nodeId)
        assertEquals(10, src.read(0, ByteArray(10), 0, 10)) // the first record is fine
        assertFailsWith<VaultCrypto.VaultException> { src.read(r + 5L, ByteArray(10), 0, 10) }
        assertFailsWith<VaultCrypto.VaultException> { DecryptingSource(Bytes(c.copyOf(c.size - 1)), key, nodeId) }
    }

    @Test fun keyMustBeRight() {
        val c = encrypt(Random(8).nextBytes(10))
        assertFailsWith<VaultCrypto.VaultException> {
            RecordCipher.decrypt(ByteArrayInputStream(c), ByteArrayOutputStream(), VaultCrypto.randomKey(), nodeId)
        }
        assertNotNull(c)
    }
}

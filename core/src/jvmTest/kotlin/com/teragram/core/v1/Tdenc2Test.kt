package com.teragram.core.v1

import com.teragram.core.v1.Tdenc2.cat
import com.teragram.core.v1.Tdenc2.u16
import com.teragram.core.v1.Tdenc2.u32
import com.teragram.core.v1.Tdenc2.u64
import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The TDENC2 reader against an envelope written here by the same reading of v1's format document.
 * That proves the reader is self-consistent; [publishedVectorsDecrypt] proves compatibility once
 * v1's published vectors are placed in src/jvmTest/resources/tdenc2/ (docs/TESTING.md).
 */
class Tdenc2Test {
    private val uuid = ByteArray(16) { 0x11 }
    private val prefix = ByteArray(16) { 0x13 }
    private val dek = ByteArray(32) { 0x17 }
    private val master = ByteArray(32) { 0x07 }

    private fun argon(pass: String, salt: ByteArray, mem: Int, it: Int, par: Int): ByteArray {
        val g = Argon2BytesGenerator()
        g.init(Argon2Parameters.Builder(Argon2Parameters.ARGON2_id).withVersion(0x13).withMemoryAsKB(mem).withIterations(it).withParallelism(par).withSalt(salt).build())
        return ByteArray(32).also { g.generateBytes(pass.toByteArray(Charsets.UTF_8), it) }
    }

    /** A test writer following the same reading of the document (not v1's code). */
    private fun envelope(plain: ByteArray, pass: String, chunk: Int = 65_536, meta: String? = """{"schema_version":1,"original_name":"Résumé.pdf","mime_type":"application/pdf"}"""): ByteArray {
        val slots = ArrayList<ByteArray>()
        fun slot(kind: Int, id: Int, kdf: Int, mem: Int, it: Int, par: Int, salt: ByteArray, kek: ByteArray): ByteArray {
            val nonce = ByteArray(24) { (0x0d + kind).toByte() }
            val aad = cat("telegram-drive:tdenc2:key-slot".encodeToByteArray(), u16(2), uuid, byteArrayOf(kind.toByte(), id.toByte()), u16(kdf), u32(mem.toLong()), u32(it.toLong()), u32(par.toLong()), salt)
            val wrapped = Tdenc2.xchacha(true, kek, nonce, aad, dek)
            return cat(byteArrayOf(kind.toByte(), id.toByte()), u16(kdf), u32(mem.toLong()), u32(it.toLong()), u32(par.toLong()), salt, nonce, wrapped)
        }
        val passSalt = ByteArray(16) { 0x0b }
        slots += slot(2, 0, 1, 65_536, 3, 1, passSalt, argon(pass, passSalt, 65_536, 3, 1))
        val vaultSalt = ByteArray(16) { 0x0c }
        val vaultKek = Tdenc2.hkdf(master, vaultSalt, cat("telegram-drive:file-wrap:v2".encodeToByteArray(), uuid, byteArrayOf(1, 0)))
        slots += slot(1, 0, 2, 0, 0, 0, vaultSalt, vaultKek)
        val table = cat(*slots.toTypedArray())
        val metaKey = Tdenc2.hkdf(dek, ByteArray(0), "telegram-drive:metadata-enc:v2".encodeToByteArray())
        val headerKey = Tdenc2.hkdf(dek, ByteArray(0), "telegram-drive:header-auth:v2".encodeToByteArray())
        val contentKey = Tdenc2.hkdf(dek, ByteArray(0), "telegram-drive:content-enc:v2".encodeToByteArray())
        fun prefix66(metaLen: Int) = cat(
            "TDENC2".encodeToByteArray(), u16(2), uuid, u16(1), u32((66 + 32 + table.size + metaLen).toLong()), u32(chunk.toLong()),
            u32(table.size.toLong()), u32(metaLen.toLong()), u64(plain.size.toLong()), prefix,
        )
        val metaLen = if (meta == null) 0 else meta.encodeToByteArray().size + 16
        val p66 = prefix66(metaLen)
        val encMeta = if (meta == null) ByteArray(0) else Tdenc2.xchacha(true, metaKey, cat(prefix, ByteArray(8) { -1 }), cat("telegram-drive:tdenc2:metadata".encodeToByteArray(), p66, table), meta.encodeToByteArray())
        val auth = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(headerKey, "HmacSHA256")) }
            .also { it.update("telegram-drive:tdenc2:header-mac".encodeToByteArray()); it.update(p66); it.update(table); it.update(encMeta) }.doFinal()
        val out = ByteArrayOutputStream()
        out.write(p66); out.write(auth); out.write(table); out.write(encMeta)
        var off = 0L
        var i = 0L
        while (off < plain.size) {
            val len = minOf(chunk.toLong(), plain.size - off).toInt()
            val aad = cat("telegram-drive:tdenc2:chunk".encodeToByteArray(), u16(2), uuid, auth, u64(i), u64(off), u32(len.toLong()), u64(plain.size.toLong()))
            out.write(Tdenc2.xchacha(true, contentKey, cat(prefix, u64(i)), aad, plain.copyOfRange(off.toInt(), off.toInt() + len)))
            off += len; i++
        }
        val fin = cat(u32(i), u64(plain.size.toLong()), MessageDigest.getInstance("SHA-256").digest(plain), ByteArray(8))
        out.write(Tdenc2.xchacha(true, contentKey, cat(prefix, u64(-2L)), cat("telegram-drive:tdenc2:final".encodeToByteArray(), u16(2), uuid, auth, u32(i), u64(plain.size.toLong())), fin))
        return out.toByteArray()
    }

    private fun decrypt(env: ByteArray, key: ByteArray): ByteArray {
        val input = ByteArrayInputStream(env)
        val h = Tdenc2.readHeader(input)
        return ByteArrayOutputStream().also { Tdenc2.decryptBody(h, key, input, it) }.toByteArray()
    }

    private val plain = ByteArray(200_003) { (it % 251).toByte() }
    private val env by lazy { envelope(plain, "correct horse") }

    @Test fun passphraseAndVaultSlotsBothOpenIt() {
        val h = Tdenc2.readHeader(ByteArrayInputStream(env))
        assertEquals(env.size.toLong(), h.envelopeLength)
        assertContentEquals(dek, Tdenc2.unlockWithPassphrase(h, "correct horse".toCharArray()))
        assertContentEquals(dek, Tdenc2.unlockWithVaultKey(h, master))
        assertNull(Tdenc2.unlockWithPassphrase(h, "wrong horse".toCharArray()))
        assertNull(Tdenc2.unlockWithVaultKey(h, ByteArray(32) { 9 }))
        assertEquals("Résumé.pdf", Tdenc2.metadata(h, dek)?.originalName)
        assertContentEquals(plain, decrypt(env, dek))
    }

    @Test fun emptyFileAndNoMetadata() {
        val e = envelope(ByteArray(0), "pw-pw-pw-pw", meta = null)
        val h = Tdenc2.readHeader(ByteArrayInputStream(e))
        assertNull(Tdenc2.metadata(h, dek))
        assertEquals(0, decrypt(e, dek).size)
    }

    @Test fun anyChangeIsRefused() {
        for (at in listOf(9, 30, 70, 100, 300, env.size / 2, env.size - 20)) {
            val bad = env.copyOf().also { it[at] = (it[at].toInt() xor 1).toByte() }
            runCatching { decrypt(bad, dek) }.onSuccess { error("byte $at changed but it still decrypted") }
        }
        assertFailsWith<Tdenc2.FormatException> { decrypt(env.copyOf(env.size - 1), dek) }
        assertFailsWith<Tdenc2.FormatException> { decrypt(env + byteArrayOf(0), dek) }
        assertFailsWith<Tdenc2.FormatException> { decrypt(env, ByteArray(32) { 1 }) }
    }

    @Test fun notTdenc2() {
        assertFailsWith<Tdenc2.FormatException> { Tdenc2.readHeader(ByteArrayInputStream("TDENC1".encodeToByteArray() + ByteArray(200))) }
        assertFailsWith<Tdenc2.FormatException> { Tdenc2.readHeader(ByteArrayInputStream(ByteArray(10))) }
    }

    /**
     * v1's published vectors (crypto-vectors/manifest.json): DEK 0x17×32, vault master key 0x07×32,
     * plaintext i % 251 for 1,048,593 bytes, name fixed-answer.bin. Skipped until the files are present.
     */
    @Test fun publishedVectorsDecrypt() {
        val dir = File("src/jvmTest/resources/tdenc2")
        val files = listOf("current-envelope.tdenc", "v3.9.8-envelope.tdenc").map { File(dir, it) }.filter { it.isFile }
        if (files.isEmpty()) { println("TDENC2 vectors not present: compatibility not verified"); return }
        val expected = ByteArray(1_048_593) { (it % 251).toByte() }
        for (f in files) {
            val bytes = f.readBytes()
            val h = Tdenc2.readHeader(ByteArrayInputStream(bytes))
            assertEquals(bytes.size.toLong(), h.envelopeLength, f.name)
            assertTrue(Tdenc2.authenticate(h, dek), "${f.name}: header MAC (header-auth key assumption)")
            assertEquals("fixed-answer.bin", Tdenc2.metadata(h, dek)?.originalName, f.name)
            assertContentEquals(expected, decrypt(bytes, dek), f.name)
            assertContentEquals(dek, Tdenc2.unlockWithVaultKey(h, master), "${f.name}: vault slot (wrapping-key assumption)")
        }
    }
}

class V1SafeNameTest {
    @Test fun namesAreSafeOnEveryPlatform() {
        assertEquals("_NUL.txt", V1Migration.safeName("NUL.txt"))
        assertEquals("_com1", V1Migration.safeName("com1"))
        assertEquals("a_b_c", V1Migration.safeName("a/b\\c"))
        assertEquals("evil_gpj.exe", V1Migration.safeName("evil‮gpj.exe"))
        assertEquals("Recovered file", V1Migration.safeName("../.."))
        val long = V1Migration.safeName("পরিবার".repeat(40) + ".jpg")
        assertTrue(long.toByteArray(Charsets.UTF_8).size <= 150)
        assertTrue(!long.last().isHighSurrogate())
        assertEquals("😀".repeat(37), V1Migration.safeName("😀".repeat(60)))
    }
}

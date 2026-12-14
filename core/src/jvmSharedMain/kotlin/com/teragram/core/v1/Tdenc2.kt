package com.teragram.core.v1

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.modes.XChaCha20Poly1305
import org.bouncycastle.crypto.params.AEADParameters
import org.bouncycastle.crypto.params.Argon2Parameters
import org.bouncycastle.crypto.params.KeyParameter
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * A clean-room reader for Teragram v1's encrypted files ("TDENC2"), used only to migrate them
 * (IMP-4). Written from v1's public format document (Docs/TDENC2_FORMAT.md in
 * kirxndinesh/Teragram), never from its source (RULES.md §1). It only reads; it never writes TDENC2.
 *
 * Three details aren't spelled out in that document and are marked ASSUMED below. They're the
 * natural reading of it; [v1VectorsVerified] stays false until the published test vectors decrypt
 * (docs/TESTING.md, "v1 vectors").
 */
object Tdenc2 {
    const val v1VectorsVerified = false

    private const val MAX_PASSPHRASE_SLOTS = 2
    private const val MAX_MEMORY_KIB = 131_072L
    private const val MAX_ITERATIONS = 10L
    private const val MAX_LANES = 4L

    private val MAGIC = "TDENC2".encodeToByteArray()
    private const val VERSION = 2
    private const val SUITE_XCHACHA = 1
    private const val PREFIX_LEN = 66
    private const val AUTH_LEN = 32
    private const val SLOT_LEN = 104
    private const val FINAL_PLAIN = 52
    private const val TAG = 16

    class FormatException(message: String) : Exception(message)

    enum class SlotKind(val code: Int) { Vault(1), Passphrase(2), Recovery(3) }

    class Slot(
        val kind: Int, val id: Int, val kdf: Int, val memoryKib: Long, val iterations: Long, val parallelism: Long,
        val salt: ByteArray, val wrapNonce: ByteArray, val wrapped: ByteArray,
    )

    @Serializable
    data class Metadata(
        @kotlinx.serialization.SerialName("schema_version") val schemaVersion: Int = 1,
        @kotlinx.serialization.SerialName("original_name") val originalName: String = "",
        @kotlinx.serialization.SerialName("mime_type") val mimeType: String = "",
        @kotlinx.serialization.SerialName("sync_path") val syncPath: String? = null,
    )

    /** A parsed header. Nothing in it is trusted until [authenticate] passes with the file key. */
    class Header(
        val prefix: ByteArray,
        val uuid: ByteArray,
        val headerLength: Long,
        val chunkSize: Int,
        val plaintextLength: Long,
        val noncePrefix: ByteArray,
        val authenticator: ByteArray,
        val slotTable: ByteArray,
        val slots: List<Slot>,
        val encryptedMetadata: ByteArray,
    ) {
        val records: Long get() = if (plaintextLength == 0L) 0 else (plaintextLength + chunkSize - 1) / chunkSize
        /** The whole envelope's size per the format; anything else is damaged or not TDENC2. */
        val envelopeLength: Long get() = headerLength + plaintextLength + TAG * records + FINAL_PLAIN + TAG
    }

    // ---- Parsing ----

    fun readHeader(input: InputStream): Header {
        val prefix = readN(input, PREFIX_LEN)
        val b = le(prefix)
        if (!prefix.copyOf(6).contentEquals(MAGIC)) throw FormatException("Not a TDENC2 file")
        if (b.getShort(6).toInt() and 0xffff != VERSION) throw FormatException("Unsupported TDENC version")
        if (b.getShort(24).toInt() and 0xffff != SUITE_XCHACHA) throw FormatException("Unsupported cipher suite")
        val headerLen = b.getInt(26).toLong() and 0xffffffffL
        val chunk = b.getInt(30).toLong() and 0xffffffffL
        val slotLen = b.getInt(34).toLong() and 0xffffffffL
        val metaLen = b.getInt(38).toLong() and 0xffffffffL
        val total = b.getLong(42)
        if (chunk !in 65_536L..16_777_216L) throw FormatException("Bad chunk size")
        if (slotLen % SLOT_LEN != 0L || slotLen / SLOT_LEN !in 1L..8L) throw FormatException("Bad key-slot table")
        if (metaLen > 65_536) throw FormatException("Metadata too large")
        if (metaLen in 1L..TAG.toLong()) throw FormatException("Bad metadata")
        if (headerLen != PREFIX_LEN + AUTH_LEN + slotLen + metaLen) throw FormatException("Bad header length")
        if (total < 0 || total > (1L shl 46)) throw FormatException("Bad length")
        val auth = readN(input, AUTH_LEN)
        val table = readN(input, slotLen.toInt())
        val meta = readN(input, metaLen.toInt())
        val slots = (0 until (slotLen / SLOT_LEN).toInt()).map { i -> parseSlot(table.copyOfRange(i * SLOT_LEN, (i + 1) * SLOT_LEN)) }
        if (slots.map { it.kind to it.id }.toSet().size != slots.size) throw FormatException("Duplicate key slots")
        return Header(prefix, prefix.copyOfRange(8, 24), headerLen, chunk.toInt(), total, prefix.copyOfRange(50, 66), auth, table, slots, meta)
    }

    private fun parseSlot(s: ByteArray): Slot {
        val b = le(s)
        val kind = s[0].toInt() and 0xff
        val kdf = b.getShort(2).toInt() and 0xffff
        val slot = Slot(
            kind, s[1].toInt() and 0xff, kdf,
            b.getInt(4).toLong() and 0xffffffffL, b.getInt(8).toLong() and 0xffffffffL, b.getInt(12).toLong() and 0xffffffffL,
            s.copyOfRange(16, 32), s.copyOfRange(32, 56), s.copyOfRange(56, 104),
        )
        val pairOk = (kind == 1 && kdf == 2) || (kind == 2 && kdf == 1) || (kind == 3 && kdf == 2)
        if (!pairOk) throw FormatException("Bad key slot")
        if (kdf == 2 && (slot.memoryKib != 0L || slot.iterations != 0L || slot.parallelism != 0L)) throw FormatException("Bad key slot")
        return slot
    }

    // ---- Keys ----

    /** The file key from a passphrase slot, or null if the passphrase doesn't open it. */
    fun unlockWithPassphrase(h: Header, passphrase: CharArray): ByteArray? {
        // The Argon2 cost comes from unauthenticated bytes: try at most two slots, within what v1
        // actually writes (64 MiB, 3 passes, 1 lane) plus headroom, never the document's full range.
        for (slot in h.slots.filter { it.kind == SlotKind.Passphrase.code }.take(MAX_PASSPHRASE_SLOTS)) {
            if (slot.memoryKib !in 65_536L..MAX_MEMORY_KIB || slot.iterations !in 3L..MAX_ITERATIONS || slot.parallelism !in 1L..MAX_LANES) continue
            // v1 uses the passphrase's raw UTF-8 bytes, without Unicode normalisation (per its document).
            // Encoded straight from the char array, so no String copy of the passphrase is left behind.
            val encoded = Charsets.UTF_8.encode(java.nio.CharBuffer.wrap(passphrase))
            val pw = ByteArray(encoded.remaining()).also { encoded.get(it) }
            if (encoded.hasArray()) encoded.array().fill(0)
            val gen = Argon2BytesGenerator()
            gen.init(
                Argon2Parameters.Builder(Argon2Parameters.ARGON2_id).withVersion(Argon2Parameters.ARGON2_VERSION_13)
                    .withMemoryAsKB(slot.memoryKib.toInt()).withIterations(slot.iterations.toInt()).withParallelism(slot.parallelism.toInt())
                    .withSalt(slot.salt).build(),
            )
            val kek = ByteArray(32)
            gen.generateBytes(pw, kek)
            pw.fill(0)
            // ASSUMED: the Argon2id output is the slot's wrapping key, and the wrap is XChaCha20-Poly1305.
            val dek = unwrap(kek, h, slot)
            kek.fill(0)
            if (dek != null) return dek
        }
        return null
    }

    /** The file key from a vault slot, given v1's 32-byte vault master key. */
    fun unlockWithVaultKey(h: Header, master: ByteArray): ByteArray? {
        for (slot in h.slots.filter { it.kind == SlotKind.Vault.code }) {
            // ASSUMED: HKDF-SHA-256(master key, salt = slot salt, info = file-wrap label ‖ UUID ‖ kind ‖ slot id) is the wrapping key.
            val info = cat("telegram-drive:file-wrap:v2".encodeToByteArray(), h.uuid, byteArrayOf(slot.kind.toByte(), slot.id.toByte()))
            val kek = hkdf(master, slot.salt, info)
            val dek = unwrap(kek, h, slot)
            kek.fill(0)
            if (dek != null) return dek
        }
        return null
    }

    private fun unwrap(kek: ByteArray, h: Header, slot: Slot): ByteArray? {
        val aad = cat(
            "telegram-drive:tdenc2:key-slot".encodeToByteArray(), u16(VERSION), h.uuid, byteArrayOf(slot.kind.toByte(), slot.id.toByte()),
            u16(slot.kdf), u32(slot.memoryKib), u32(slot.iterations), u32(slot.parallelism), slot.salt,
        )
        return runCatching { xchacha(false, kek, slot.wrapNonce, aad, slot.wrapped) }.getOrNull()?.takeIf { it.size == 32 }
    }

    // ---- Authentication and decryption ----

    private class Keys(dek: ByteArray) {
        val header = hkdf(dek, ByteArray(0), "telegram-drive:header-auth:v2".encodeToByteArray())
        val metadata = hkdf(dek, ByteArray(0), "telegram-drive:metadata-enc:v2".encodeToByteArray())
        val content = hkdf(dek, ByteArray(0), "telegram-drive:content-enc:v2".encodeToByteArray())
        fun wipe() { header.fill(0); metadata.fill(0); content.fill(0) }
    }

    /** True when the header's authenticator checks out under [dek]. */
    fun authenticate(h: Header, dek: ByteArray): Boolean {
        val k = Keys(dek)
        try {
            // ASSUMED: the header MAC is keyed with the header-auth key (the only key the document names for it).
            val mac = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(k.header, "HmacSHA256")) }
            mac.update("telegram-drive:tdenc2:header-mac".encodeToByteArray())
            mac.update(h.prefix); mac.update(h.slotTable); mac.update(h.encryptedMetadata)
            return MessageDigest.isEqual(mac.doFinal(), h.authenticator)
        } finally {
            k.wipe()
        }
    }

    /** The original name and type, if the file has encrypted metadata. */
    fun metadata(h: Header, dek: ByteArray): Metadata? {
        if (h.encryptedMetadata.isEmpty()) return null
        val k = Keys(dek)
        try {
            val nonce = cat(h.noncePrefix, ByteArray(8) { 0xff.toByte() })
            val aad = cat("telegram-drive:tdenc2:metadata".encodeToByteArray(), h.prefix, h.slotTable)
            val plain = runCatching { xchacha(false, k.metadata, nonce, aad, h.encryptedMetadata) }.getOrNull() ?: throw FormatException("Metadata doesn't authenticate")
            return Json { ignoreUnknownKeys = true }.decodeFromString(Metadata.serializer(), plain.decodeToString())
        } finally {
            k.wipe()
        }
    }

    /**
     * Decrypts the records after the header into [output] and checks the final record (count,
     * length and the SHA-256 of everything). Throws on any mismatch or trailing bytes; the caller
     * must discard [output] then.
     */
    fun decryptBody(h: Header, dek: ByteArray, input: InputStream, output: OutputStream, onProgress: (Long) -> Unit = {}) {
        if (!authenticate(h, dek)) throw FormatException("Header doesn't authenticate")
        val k = Keys(dek)
        try {
            val sha = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(h.chunkSize + TAG)
            var offset = 0L
            for (i in 0 until h.records) {
                val len = minOf(h.chunkSize.toLong(), h.plaintextLength - offset).toInt()
                readFully(input, buf, len + TAG)
                val aad = cat(
                    "telegram-drive:tdenc2:chunk".encodeToByteArray(), u16(VERSION), h.uuid, h.authenticator,
                    u64(i), u64(offset), u32(len.toLong()), u64(h.plaintextLength),
                )
                val plain = runCatching { xchacha(false, k.content, cat(h.noncePrefix, u64(i)), aad, buf.copyOf(len + TAG)) }.getOrNull()
                    ?: throw FormatException("Record $i doesn't authenticate")
                sha.update(plain)
                output.write(plain)
                offset += len
                onProgress(offset)
            }
            val fin = readN(input, FINAL_PLAIN + TAG)
            val aad = cat("telegram-drive:tdenc2:final".encodeToByteArray(), u16(VERSION), h.uuid, h.authenticator, u32(h.records), u64(h.plaintextLength))
            val plain = runCatching { xchacha(false, k.content, cat(h.noncePrefix, u64(-2L)), aad, fin) }.getOrNull()
                ?: throw FormatException("Final record doesn't authenticate")
            val b = le(plain)
            if ((b.getInt(0).toLong() and 0xffffffffL) != h.records || b.getLong(4) != h.plaintextLength) throw FormatException("Final record disagrees")
            if (!MessageDigest.isEqual(plain.copyOfRange(12, 44), sha.digest())) throw FormatException("Content digest disagrees")
            if (plain.copyOfRange(44, 52).any { it != 0.toByte() }) throw FormatException("Final record disagrees")
            if (input.read() != -1) throw FormatException("Trailing bytes")
        } finally {
            k.wipe()
        }
    }

    // ---- Primitives ----

    internal fun xchacha(encrypt: Boolean, key: ByteArray, nonce: ByteArray, aad: ByteArray, data: ByteArray): ByteArray {
        val c = XChaCha20Poly1305()
        c.init(encrypt, AEADParameters(KeyParameter(key), 128, nonce, aad))
        val out = ByteArray(c.getOutputSize(data.size))
        val n = c.processBytes(data, 0, data.size, out, 0)
        val m = c.doFinal(out, n)
        return out.copyOf(n + m)
    }

    internal fun hkdf(ikm: ByteArray, salt: ByteArray, info: ByteArray): ByteArray =
        com.teragram.core.vault.VaultCrypto.hkdf(ikm, salt, info, 32)

    private fun le(b: ByteArray) = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
    internal fun u16(v: Int) = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort(v.toShort()).array()
    internal fun u32(v: Long) = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v.toInt()).array()
    internal fun u64(v: Long) = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(v).array()
    internal fun cat(vararg parts: ByteArray): ByteArray {
        val out = ByteArray(parts.sumOf { it.size })
        var at = 0
        for (p in parts) { System.arraycopy(p, 0, out, at, p.size); at += p.size }
        return out
    }

    private fun readN(input: InputStream, n: Int) = ByteArray(n).also { readFully(input, it, n) }
    private fun readFully(input: InputStream, buf: ByteArray, n: Int) {
        var off = 0
        while (off < n) {
            val r = input.read(buf, off, n - off)
            if (r < 0) throw FormatException("The file ends too early")
            off += r
        }
    }
}

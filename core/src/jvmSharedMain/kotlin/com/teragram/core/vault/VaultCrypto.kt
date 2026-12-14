package com.teragram.core.vault

import kotlinx.serialization.Serializable
import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * The Vault's key handling (docs/VAULT_FORMAT.md §2–3, §5): passphrase and recovery key slots,
 * the recovery key's printable form, and sealing manifest ops. Nothing here logs or stores keys;
 * callers wipe key arrays with [wipe] when they lock.
 */
object VaultCrypto {
    const val KEY_BYTES = 32
    private const val NONCE_BYTES = 12
    private const val TAG_BITS = 128
    private val random = SecureRandom()

    /** Argon2id parameters, stored with the passphrase slot so they can be raised later. */
    @Serializable
    data class KdfParams(val memoryKib: Int = 65_536, val passes: Int = 3, val parallelism: Int = 1, val salt: String) {
        /** Refuses parameters below the floor, so a tampered slot can't make guessing cheap. */
        fun checked(): KdfParams {
            if (memoryKib < MIN_MEMORY_KIB || passes < MIN_PASSES || parallelism !in 1..16 || memoryKib > MAX_MEMORY_KIB || passes > MAX_PASSES) {
                throw VaultException("The Vault's key settings are outside the allowed range.")
            }
            return this
        }

        companion object {
            const val MIN_MEMORY_KIB = 19_456
            const val MIN_PASSES = 2
            const val MAX_PASSES = 10
            /** 256 MiB: higher than any setting we write, low enough that a forged slot can't exhaust a phone. */
            const val MAX_MEMORY_KIB = 262_144
        }
    }

    class VaultException(message: String) : Exception(message)

    fun randomKey(): ByteArray = ByteArray(KEY_BYTES).also(random::nextBytes)

    fun newKdfParams(): KdfParams = KdfParams(salt = b64(ByteArray(16).also(random::nextBytes)))

    /** The passphrase key (Argon2id). [passphrase] is read, not kept; the caller wipes it. */
    fun passphraseKey(passphrase: CharArray, params: KdfParams): ByteArray {
        val p = params.checked()
        val gen = Argon2BytesGenerator()
        gen.init(
            Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                .withMemoryAsKB(p.memoryKib).withIterations(p.passes).withParallelism(p.parallelism)
                .withSalt(unb64(p.salt)).build(),
        )
        // NFC first, so the same passphrase typed on macOS, Windows or Android gives the same bytes; then UTF-8.
        val normalized = java.text.Normalizer.normalize(java.nio.CharBuffer.wrap(passphrase), java.text.Normalizer.Form.NFC)
        val bytes = normalized.toByteArray(Charsets.UTF_8)
        val out = ByteArray(KEY_BYTES)
        gen.generateBytes(bytes, out)
        wipe(bytes)
        return out
    }

    /** The recovery key's own key-encryption key, bound to its Vault. */
    fun recoveryKey(recovery: ByteArray, vaultId: String): ByteArray =
        hkdf(recovery, vaultId.encodeToByteArray(), "teragram/vault/v1/recovery".encodeToByteArray(), KEY_BYTES)

    /** Key for sealing manifest ops, derived from the master key. */
    fun opsKey(master: ByteArray): ByteArray = hkdf(master, ByteArray(0), "teragram/vault/v1/ops".encodeToByteArray(), KEY_BYTES)

    // ---- Key slots ----

    fun wrapSlot(kek: ByteArray, master: ByteArray, vaultId: String, kind: String): String =
        b64(seal(kek, master, slotAad(vaultId, kind)))

    /** The master key from a slot, or null when the key is wrong (or the slot was changed). */
    fun unwrapSlot(kek: ByteArray, slot: String, vaultId: String, kind: String): ByteArray? =
        runCatching { open(kek, unb64(slot), slotAad(vaultId, kind)) }.getOrNull()?.takeIf { it.size == KEY_BYTES }

    /**
     * A commitment to the master key, written when the Vault is created and kept from then on. AES-GCM
     * doesn't commit to its key, so a forged slot could be crafted to open under several guessed
     * passphrases; a master key that doesn't match this value is refused (VAULT_FORMAT.md §3).
     */
    fun masterCheck(master: ByteArray, vaultId: String): String =
        b64(hkdf(master, vaultId.encodeToByteArray(), "teragram/vault/v1/check".encodeToByteArray(), 32))

    fun checksOut(master: ByteArray, vaultId: String, check: String): Boolean =
        check.isNotEmpty() && MessageDigest.isEqual(unb64(masterCheck(master, vaultId)), runCatching { unb64(check) }.getOrDefault(ByteArray(0)))

    private fun slotAad(vaultId: String, kind: String) = "teragram/vault/v1/slot/$kind/$vaultId".encodeToByteArray()

    // ---- Sealed ops ----

    fun sealOp(opsKey: ByteArray, json: String, vaultId: String): String =
        b64(seal(opsKey, json.encodeToByteArray(), "teragram/vault/v1/op/$vaultId".encodeToByteArray()))

    /** The op's JSON, or null when it doesn't open with this key (wrong vault, or tampered). */
    fun openOp(opsKey: ByteArray, blob: String, vaultId: String): String? =
        runCatching { open(opsKey, unb64(blob), "teragram/vault/v1/op/$vaultId".encodeToByteArray()).decodeToString() }.getOrNull()

    // ---- AEAD with a random nonce, for small values ----

    private fun seal(key: ByteArray, plain: ByteArray, aad: ByteArray): ByteArray {
        val nonce = ByteArray(NONCE_BYTES).also(random::nextBytes)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, nonce))
        c.updateAAD(aad)
        return nonce + c.doFinal(plain)
    }

    private fun open(key: ByteArray, blob: ByteArray, aad: ByteArray): ByteArray {
        if (blob.size < NONCE_BYTES + TAG_BITS / 8) throw AEADBadTagException("short")
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, blob, 0, NONCE_BYTES))
        c.updateAAD(aad)
        return c.doFinal(blob, NONCE_BYTES, blob.size - NONCE_BYTES)
    }

    // ---- Recovery key, printable ----

    private const val B32 = "abcdefghijklmnopqrstuvwxyz234567"

    /** 32 bytes + 2-byte checksum in lowercase base32, in groups of 4: "abcd-efgh-…". */
    fun formatRecovery(key: ByteArray): String {
        require(key.size == KEY_BYTES)
        val data = key + sha256(key).copyOf(2)
        val sb = StringBuilder()
        var buffer = 0
        var bits = 0
        for (b in data) {
            buffer = (buffer shl 8) or (b.toInt() and 0xff)
            bits += 8
            while (bits >= 5) { sb.append(B32[(buffer shr (bits - 5)) and 31]); bits -= 5 }
        }
        if (bits > 0) sb.append(B32[(buffer shl (5 - bits)) and 31])
        return sb.chunked(4).joinToString("-")
    }

    /** The key from what the user typed (case, spaces and dashes ignored), or null if mistyped. */
    fun parseRecovery(text: String): ByteArray? {
        val clean = text.lowercase().filter { it != '-' && !it.isWhitespace() }
        if (clean.length != 55 || clean.any { it !in B32 }) return null
        val out = java.io.ByteArrayOutputStream()
        var buffer = 0
        var bits = 0
        for (ch in clean) {
            buffer = (buffer shl 5) or B32.indexOf(ch)
            bits += 5
            if (bits >= 8) { out.write((buffer shr (bits - 8)) and 0xff); bits -= 8 }
        }
        val data = out.toByteArray()
        if (data.size < KEY_BYTES + 2) return null
        val key = data.copyOf(KEY_BYTES)
        val sum = sha256(key)
        return if (data[KEY_BYTES] == sum[0] && data[KEY_BYTES + 1] == sum[1]) key else null
    }

    // ---- Helpers ----

    fun hkdf(ikm: ByteArray, salt: ByteArray, info: ByteArray, length: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(if (salt.isEmpty()) ByteArray(32) else salt, "HmacSHA256"))
        val prk = mac.doFinal(ikm)
        mac.init(SecretKeySpec(prk, "HmacSHA256"))
        val out = java.io.ByteArrayOutputStream()
        var t = ByteArray(0)
        var i = 1
        while (out.size() < length) {
            mac.update(t); mac.update(info); mac.update(i.toByte())
            t = mac.doFinal()
            out.write(t)
            i++
        }
        wipe(prk)
        return out.toByteArray().copyOf(length)
    }

    fun sha256(b: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(b)
    fun b64(b: ByteArray): String = java.util.Base64.getEncoder().encodeToString(b)
    fun unb64(s: String): ByteArray = java.util.Base64.getDecoder().decode(s)

    /** Overwrites key material. The JVM may have copied it; this is best effort, done anyway. */
    fun wipe(vararg keys: ByteArray?) { keys.forEach { it?.fill(0) } }
}

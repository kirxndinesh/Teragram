package com.teragram.core.vault

import com.teragram.core.stream.ByteSource
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Vault file contents (docs/VAULT_FORMAT.md §4): a 32-byte header, then 1 MiB records, each
 * sealed with AES-256-GCM under the file's own key. Any record can be read on its own, which is
 * what streaming and seeking need (VLT-4).
 */
object RecordCipher {
    const val RECORD = 1 shl 20
    const val TAG = 16
    const val HEADER = 32
    private val MAGIC = "TGV1".encodeToByteArray()
    private val random = SecureRandom()

    fun recordCount(plainLength: Long): Long = maxOf(1L, (plainLength + RECORD - 1) / RECORD)

    fun cipherLength(plainLength: Long): Long = HEADER + recordCount(plainLength) * TAG + plainLength

    /** Encrypts [input] (exactly [length] bytes) into [output]. Returns the ciphertext length. */
    fun encrypt(input: InputStream, length: Long, output: OutputStream, fileKey: ByteArray, nodeId: String, onProgress: (Long) -> Unit = {}): Long {
        require(fileKey.size == 32 && nodeId.length == 26) { "Bad key or node id" }
        val prefix = ByteArray(16).also(random::nextBytes)
        val header = header(length, prefix)
        output.write(header)
        // Records use a key derived from the file key and this ciphertext's random prefix, so encrypting
        // the same file again (a retry) never reuses a (key, nonce) pair (VAULT_FORMAT.md §4).
        val recordKey = recordKey(fileKey, prefix)
        val records = recordCount(length)
        val buf = ByteArray(RECORD)
        var done = 0L
        for (i in 0 until records) {
            val n = minOf(RECORD.toLong(), length - done).toInt()
            readFully(input, buf, n)
            output.write(cipher(Cipher.ENCRYPT_MODE, recordKey, i).apply { updateAAD(aad(nodeId, i, i == records - 1, length, prefix)) }.doFinal(buf, 0, n))
            done += n
            onProgress(done)
        }
        VaultCrypto.wipe(recordKey)
        if (input.read() != -1) throw IOException("The file grew while it was being encrypted.")
        return cipherLength(length)
    }

    fun encryptFile(src: File, dst: File, fileKey: ByteArray, nodeId: String, onProgress: (Long) -> Unit = {}): Long =
        src.inputStream().buffered(RECORD).use { i -> dst.outputStream().buffered(RECORD).use { o -> encrypt(i, src.length(), o, fileKey, nodeId, onProgress) } }

    /** Decrypts a whole ciphertext stream into [output]; any change to it throws. */
    fun decrypt(input: InputStream, output: OutputStream, fileKey: ByteArray, nodeId: String, onProgress: (Long) -> Unit = {}): Long {
        val header = ByteArray(HEADER)
        readFully(input, header, HEADER)
        val (length, prefix) = parseHeader(header)
        val records = recordCount(length)
        val recordKey = recordKey(fileKey, prefix)
        val buf = ByteArray(RECORD + TAG)
        var done = 0L
        for (i in 0 until records) {
            val n = minOf(RECORD.toLong(), length - done).toInt()
            readFully(input, buf, n + TAG)
            output.write(openRecord(recordKey, nodeId, i, records, length, prefix, buf, n + TAG))
            done += n
            onProgress(done)
        }
        VaultCrypto.wipe(recordKey)
        if (input.read() != -1) throw VaultCrypto.VaultException("The encrypted file has extra data at the end.")
        return length
    }

    internal fun openRecord(key: ByteArray, nodeId: String, i: Long, records: Long, length: Long, prefix: ByteArray, data: ByteArray, size: Int): ByteArray =
        try {
            cipher(Cipher.DECRYPT_MODE, key, i).apply { updateAAD(aad(nodeId, i, i == records - 1, length, prefix)) }.doFinal(data, 0, size)
        } catch (e: javax.crypto.AEADBadTagException) {
            throw VaultCrypto.VaultException("This Vault file was changed or damaged (record $i).")
        }

    internal fun recordKey(fileKey: ByteArray, prefix: ByteArray): ByteArray {
        require(fileKey.size == 32) { "Bad file key" }
        return VaultCrypto.hkdf(fileKey, prefix, "teragram/vault/v1/records".encodeToByteArray(), 32)
    }

    internal fun parseHeader(h: ByteArray): Pair<Long, ByteArray> {
        if (!h.copyOf(4).contentEquals(MAGIC) || h.copyOfRange(4, 8).any { it != 0.toByte() }) throw VaultCrypto.VaultException("Not a Vault file.")
        val length = ByteBuffer.wrap(h, 8, 8).long
        if (length < 0) throw VaultCrypto.VaultException("Not a Vault file.")
        return length to h.copyOfRange(16, 32)
    }

    private fun header(length: Long, prefix: ByteArray) =
        ByteBuffer.allocate(HEADER).put(MAGIC).putInt(0).putLong(length).put(prefix).array()

    private fun cipher(mode: Int, key: ByteArray, i: Long): Cipher {
        val nonce = ByteBuffer.allocate(12).putInt(0).putLong(i).array()
        return Cipher.getInstance("AES/GCM/NoPadding").apply { init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG * 8, nonce)) }
    }

    private fun aad(nodeId: String, i: Long, last: Boolean, length: Long, prefix: ByteArray): ByteArray =
        ByteBuffer.allocate(4 + 26 + 8 + 1 + 8 + 16).put(MAGIC).put(nodeId.encodeToByteArray()).putLong(i)
            .put(if (last) 1 else 0).putLong(length).put(prefix).array()

    private fun readFully(input: InputStream, buf: ByteArray, n: Int) {
        var off = 0
        while (off < n) {
            val r = input.read(buf, off, n - off)
            if (r < 0) throw VaultCrypto.VaultException("The encrypted file ends too early.")
            off += r
        }
    }
}

/**
 * Plaintext random access over a Vault file's ciphertext (VLT-4): reads the one record that holds
 * a position, checks it, and keeps it for the next read. A changed record fails, never returns
 * wrong bytes. Keeps its own copy of the file key and wipes it on close.
 */
class DecryptingSource(private val cipherSource: ByteSource, fileKey: ByteArray, private val nodeId: String) : ByteSource {
    private val key: ByteArray
    private val length: Long
    private val prefix: ByteArray
    private val records: Long
    private var cachedIndex = -1L
    private var cached = ByteArray(0)

    init {
        val h = ByteArray(RecordCipher.HEADER)
        readExactly(0, h, RecordCipher.HEADER)
        val (len, pre) = RecordCipher.parseHeader(h)
        length = len
        prefix = pre
        key = RecordCipher.recordKey(fileKey, pre)
        records = RecordCipher.recordCount(len)
        if (cipherSource.size != 0L && cipherSource.size != RecordCipher.cipherLength(len)) {
            throw VaultCrypto.VaultException("This Vault file has the wrong size.")
        }
    }

    override val size: Long get() = length

    @Synchronized
    override fun read(position: Long, buffer: ByteArray, offset: Int, length: Int): Int {
        if (position >= this.length) return -1
        if (length == 0) return 0
        val i = position / RecordCipher.RECORD
        if (i != cachedIndex) {
            val plainSize = minOf(RecordCipher.RECORD.toLong(), this.length - i * RecordCipher.RECORD).toInt()
            val data = ByteArray(plainSize + RecordCipher.TAG)
            readExactly(RecordCipher.HEADER + i * (RecordCipher.RECORD + RecordCipher.TAG), data, data.size)
            cached = RecordCipher.openRecord(key, nodeId, i, records, this.length, prefix, data, data.size)
            cachedIndex = i
        }
        val inRecord = (position - i * RecordCipher.RECORD).toInt()
        val n = minOf(length, cached.size - inRecord)
        System.arraycopy(cached, inRecord, buffer, offset, n)
        return n
    }

    private fun readExactly(at: Long, buf: ByteArray, n: Int) {
        var off = 0
        while (off < n) {
            val r = cipherSource.read(at + off, buf, off, n - off)
            if (r < 0) throw VaultCrypto.VaultException("The encrypted file ends too early.")
            off += r
        }
    }

    override fun close() {
        key.fill(0)
        cached.fill(0)
        cipherSource.close()
    }
}

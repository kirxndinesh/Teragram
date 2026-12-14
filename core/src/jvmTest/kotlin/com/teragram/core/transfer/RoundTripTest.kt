package com.teragram.core.transfer

import kotlinx.coroutines.test.runTest
import java.io.File
import java.security.MessageDigest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * RULES.md §2: files must come back byte-for-byte identical. Splits a file into parts exactly as
 * an upload does (TransferQueue.copyRange), reassembles them as a download does, and compares
 * SHA-256 hashes.
 */
class RoundTripTest {
    private fun hex(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun roundTrip(size: Int, partSize: Long) = runTest {
        val dir = createTempDirectory()
        val original = File(dir, "original.bin").apply { writeBytes(Random(size).nextBytes(size)) }
        val sha = TransferQueue.sha256(original) {}
        assertEquals(hex(original.readBytes()), sha, "streaming hash matches a one-shot hash")

        val count = ((original.length() + partSize - 1) / partSize).toInt()
        val parts = (0 until count).map { i ->
            File(dir, "part$i").also { TransferQueue.copyRange(original, it, i * partSize, minOf(partSize, original.length() - i * partSize)) }
        }
        assertEquals(original.length(), parts.sumOf { it.length() })

        val rebuilt = File(dir, "rebuilt.bin")
        rebuilt.outputStream().use { o -> parts.forEach { p -> p.inputStream().use { it.copyTo(o) } } }
        assertEquals(sha, TransferQueue.sha256(rebuilt) {})
        dir.deleteRecursively()
    }

    private fun createTempDirectory(): File = kotlin.io.path.createTempDirectory("teragram-rt").toFile()

    @Test fun singlePart() = roundTrip(size = 3_000_000, partSize = 10_000_000)
    @Test fun exactMultipleOfPartSize() = roundTrip(size = 4_000_000, partSize = 1_000_000)
    @Test fun lastPartShorter() = roundTrip(size = 4_500_123, partSize = 1_000_000)
    @Test fun oneByteOverAPart() = roundTrip(size = 1_000_001, partSize = 1_000_000)
    @Test fun tinyFile() = roundTrip(size = 1, partSize = 1_000_000)
}

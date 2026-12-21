package com.teragram.core.stream

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * The seek matrix, offline: TdFileStream and the loopback server against a fake TDLib that keeps
 * one download per file (docs/TESTING.md §2 S2–S4).
 */
class TdFileStreamTest {
    private val mb = 1024L * 1024
    private lateinit var file: File
    private lateinit var bytes: ByteArray
    private lateinit var scope: CoroutineScope
    private val fakes = mutableListOf<FakeRemoteFiles>()

    @BeforeTest
    fun setUp() {
        bytes = Random(7).nextBytes((24 * mb).toInt())
        file = File.createTempFile("teragram-td", ".bin").apply { writeBytes(bytes); deleteOnExit() }
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        fakes.forEach { it.close() }
        scope.cancel()
    }

    private fun fake(bytesPerTick: Long) = FakeRemoteFiles(file, bytesPerTick).also { fakes += it }

    private fun readAt(s: TdFileStream, position: Long, length: Int, timeoutMs: Long = 5_000): ByteArray {
        val out = ByteArray(length)
        var done = 0
        while (done < length) {
            val n = s.read(position + done, out, done, length - done, timeoutMs)
            if (n < 0) break
            done += n
        }
        return out.copyOf(done)
    }

    @Test
    fun firstReadStartsTheDownload() {
        val td = fake(512 * 1024)
        TdFileStream(td, td.fileId, scope, DownloadOwners()).use { s ->
            assertContentEquals(bytes.copyOfRange(0, 200_000), readAt(s, 0, 200_000))
            assertEquals(1, td.reaims.get())
        }
    }

    @Test
    fun farSeekReaimsOnce() {
        val td = fake(512 * 1024)
        TdFileStream(td, td.fileId, scope, DownloadOwners()).use { s ->
            readAt(s, 0, 100_000)
            val far = 20 * mb
            assertContentEquals(bytes.copyOfRange(far.toInt(), far.toInt() + 300_000), readAt(s, far, 300_000))
            assertEquals(2, td.reaims.get())
        }
    }

    @Test
    fun seekBackIsServedFromDisk() {
        val td = fake(512 * 1024)
        TdFileStream(td, td.fileId, scope, DownloadOwners()).use { s ->
            readAt(s, 0, (2 * mb).toInt())
            readAt(s, 18 * mb, 100_000)
            val before = td.reaims.get()
            assertContentEquals(bytes.copyOfRange(500_000, 900_000), readAt(s, 500_000, 400_000))
            assertEquals(before, td.reaims.get(), "a watched part must not re-aim the download")
        }
    }

    @Test
    fun olderStreamNeverSteersTheDownload() {
        val td = fake(0) // nothing downloads, so a waiting read can only time out
        val owners = DownloadOwners()
        val older = TdFileStream(td, td.fileId, scope, owners)
        val newer = TdFileStream(td, td.fileId, scope, owners)
        try {
            assertFailsWith<IOException> { older.read(10 * mb, ByteArray(10), 0, 10, timeoutMs = 300) }
            assertEquals(0, td.reaims.get())
        } finally {
            older.close(); newer.close()
        }
    }

    @Test
    fun aFinderPreviewReadIsNotStuckBehindALongBackgroundRead() {
        // D-050: Finder holds a long read of a file open (its background copy) and, at the same
        // time, asks for a small piece far away for a preview. The small one must get its bytes.
        val td = fake(16 * 1024) // ~1.6 MB/s: reaching 20 MB from the start would take ~12 s
        val owners = DownloadOwners()
        val preview = TdFileStream(td, td.fileId, scope, owners, claimOnRead = true)
        val background = TdFileStream(td, td.fileId, scope, owners, claimOnRead = true)
        try {
            assertContentEquals(bytes.copyOfRange(0, 64 * 1024), readAt(background, 0, 64 * 1024))
            val far = 20 * mb
            assertContentEquals(bytes.copyOfRange(far.toInt(), far.toInt() + 4096), readAt(preview, far, 4096, timeoutMs = 3_000))
            preview.close()
            // The background read picks up where it left off, with the right bytes.
            val next = 64 * 1024L
            assertContentEquals(bytes.copyOfRange(next.toInt(), next.toInt() + 64 * 1024), readAt(background, next, 64 * 1024, timeoutMs = 5_000))
        } finally {
            preview.close(); background.close()
        }
    }

    @Test
    fun withoutClaimOnReadThePlayerRuleStays() {
        // The same pattern with the player's newest-wins rule: the older stream may not steer.
        val td = fake(0)
        val owners = DownloadOwners()
        val older = TdFileStream(td, td.fileId, scope, owners)
        val newer = TdFileStream(td, td.fileId, scope, owners)
        try {
            assertFailsWith<IOException> { older.read(20 * mb, ByteArray(10), 0, 10, timeoutMs = 300) }
            assertEquals(0, td.reaims.get())
        } finally {
            older.close(); newer.close()
        }
    }

    @Test
    fun survivingStreamTakesOverOnceTheNewestCloses() {
        val td = fake(512 * 1024)
        val owners = DownloadOwners()
        val older = TdFileStream(td, td.fileId, scope, owners)
        TdFileStream(td, td.fileId, scope, owners).close()
        older.use { s -> assertContentEquals(bytes.copyOfRange(0, 1000), readAt(s, 0, 1000)) }
        assertEquals(1, td.reaims.get())
    }

    @Test
    fun closeUnblocksAWaitingRead() {
        val td = fake(0)
        val s = TdFileStream(td, td.fileId, scope, DownloadOwners())
        var error: Throwable? = null
        val reader = Thread { error = runCatching { s.read(0, ByteArray(10), 0, 10, timeoutMs = 30_000) }.exceptionOrNull() }
        reader.start()
        Thread.sleep(200)
        val t0 = System.currentTimeMillis()
        s.close()
        reader.join(2_000)
        assertTrue(!reader.isAlive && System.currentTimeMillis() - t0 < 1_500, "close must wake the reader")
        assertTrue(error is IOException)
    }

    @Test
    fun endOfFile() {
        val td = fake(4 * mb)
        TdFileStream(td, td.fileId, scope, DownloadOwners()).use { s ->
            assertContentEquals(bytes.copyOfRange(bytes.size - 50, bytes.size), readAt(s, bytes.size - 50L, 100))
            assertEquals(-1, s.read(bytes.size.toLong(), ByteArray(1), 0, 1, 1_000))
        }
    }

    /** Seek matrix S4 offline: rapid seeks through the server, each abandoned by the player. */
    @Test
    fun rapidAbandonedSeeksDoNotLockTheServer() {
        val td = fake(64 * 1024) // slow: ~6 MB/s, so abandoned reads would otherwise wait a long time
        val owners = DownloadOwners()
        LoopbackServer { TdFileStream(td, td.fileId, scope, owners) }.use { server ->
            val url = server.urlFor(td.fileId, "video/x-matroska", "mkv")
            val positions = List(LoopbackServer.MAX_CONNECTIONS + 6) { i -> (i % 2) * 12 * mb + (i * 700_000L) }
            for (p in positions) {
                val c = URI(url).toURL().openConnection() as HttpURLConnection
                c.setRequestProperty("Range", "bytes=$p-")
                c.readTimeout = 10_000
                assertEquals(206, c.responseCode, "seek to $p was refused")
                c.inputStream.read(ByteArray(4096))
                c.disconnect() // the player moves on, like a seek
            }
            // The final position plays normally, with the right bytes.
            val last = 3 * mb
            val c = URI(url).toURL().openConnection() as HttpURLConnection
            c.setRequestProperty("Range", "bytes=$last-${last + 299_999}")
            c.readTimeout = 10_000
            assertEquals(206, c.responseCode)
            assertContentEquals(bytes.copyOfRange(last.toInt(), last.toInt() + 300_000), c.inputStream.use { it.readBytes() })
        }
    }
}

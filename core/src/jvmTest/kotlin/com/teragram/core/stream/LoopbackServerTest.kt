package com.teragram.core.stream

import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class LoopbackServerTest {
    private lateinit var file: File
    private lateinit var bytes: ByteArray
    private lateinit var server: LoopbackServer
    private lateinit var url: String

    @BeforeTest
    fun setUp() {
        bytes = Random(42).nextBytes(3 * 1024 * 1024 + 123)
        file = File.createTempFile("teragram-loopback", ".bin").apply { writeBytes(bytes); deleteOnExit() }
        server = LoopbackServer { LocalFileSource(file) }
        url = server.urlFor(7, "video/mp4", "mp4")
    }

    @AfterTest
    fun tearDown() = server.close()

    private fun request(target: String, method: String = "GET", range: String? = null): Pair<HttpURLConnection, ByteArray> {
        val c = URI(target).toURL().openConnection() as HttpURLConnection
        c.requestMethod = method
        range?.let { c.setRequestProperty("Range", it) }
        val body = try { c.inputStream.use { it.readBytes() } } catch (_: Exception) { ByteArray(0) }
        return c to body
    }

    @Test
    fun bindsToLoopbackWithToken() {
        assert(url.startsWith("http://127.0.0.1:${server.port}/"))
        assertEquals(48, url.substringAfter("${server.port}/").substringBefore('/').length)
    }

    @Test
    fun wholeFile() {
        val (c, body) = request(url)
        assertEquals(200, c.responseCode)
        assertEquals("bytes", c.getHeaderField("Accept-Ranges"))
        assertEquals("video/mp4", c.contentType)
        assertContentEquals(bytes, body)
    }

    @Test
    fun rangeInTheMiddle() {
        val (c, body) = request(url, range = "bytes=1000000-1999999")
        assertEquals(206, c.responseCode)
        assertEquals("bytes 1000000-1999999/${bytes.size}", c.getHeaderField("Content-Range"))
        assertContentEquals(bytes.copyOfRange(1_000_000, 2_000_000), body)
    }

    @Test
    fun openEndedRangeToTheEnd() {
        val start = bytes.size - 5000
        val (c, body) = request(url, range = "bytes=$start-")
        assertEquals(206, c.responseCode)
        assertContentEquals(bytes.copyOfRange(start, bytes.size), body)
    }

    @Test
    fun suffixRange() {
        // Players read an MP4's index from the end this way (seek matrix S5).
        val (c, body) = request(url, range = "bytes=-4096")
        assertEquals(206, c.responseCode)
        assertContentEquals(bytes.copyOfRange(bytes.size - 4096, bytes.size), body)
    }

    @Test
    fun unsatisfiableRange() {
        val (c, _) = request(url, range = "bytes=${bytes.size}-")
        assertEquals(416, c.responseCode)
        assertEquals("bytes */${bytes.size}", c.getHeaderField("Content-Range"))
    }

    @Test
    fun headHasNoBody() {
        val (c, body) = request(url, method = "HEAD")
        assertEquals(200, c.responseCode)
        assertEquals(bytes.size.toLong(), c.contentLengthLong)
        assertEquals(0, body.size)
    }

    @Test
    fun wrongTokenIsNotFound() {
        val forged = url.replaceAfter("${server.port}/", "0".repeat(48) + "/f7.mp4")
        assertEquals(404, request(forged).first.responseCode)
    }

    @Test
    fun unregisteredFileIsNotFound() {
        assertEquals(404, request(url.replace("/f7.mp4", "/f8.mp4")).first.responseCode)
    }

    @Test
    fun onlyGetAndHead() {
        assertEquals(405, request(url, method = "DELETE").first.responseCode)
    }

    @Test
    fun mimeTypesFromMessagesCannotInjectHeaders() {
        assertEquals("video/x-matroska", LoopbackServer.safeMime("video/x-matroska"))
        assertEquals("application/octet-stream", LoopbackServer.safeMime("video/mp4\r\nSet-Cookie: a=b"))
        assertEquals("application/octet-stream", LoopbackServer.safeMime(""))
        assertEquals("application/octet-stream", LoopbackServer.safeMime("text/html; charset=utf-8"))
    }

    @Test
    fun idleConnectionsAreDroppedAndServiceRecovers() {
        // Hold every worker with connections that never send a request (TG-P0-02).
        val idle = List(LoopbackServer.MAX_CONNECTIONS + 4) { java.net.Socket("127.0.0.1", server.port) }
        try {
            val started = System.currentTimeMillis()
            idle.forEach { it.soTimeout = 10_000; assertEquals(-1, it.getInputStream().read()) }
            kotlin.test.assertTrue(System.currentTimeMillis() - started < 9_000, "idle sockets should close within the head timeout")
            assertEquals(200, request(url, method = "HEAD").first.responseCode)
        } finally {
            idle.forEach { runCatching { it.close() } }
        }
    }
}

package com.teragram.core.dav

import com.teragram.core.stream.ByteRange
import com.teragram.core.stream.ByteSource
import java.io.BufferedOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** Where the network drive is and how to sign in to it. The password never shows in logs or strings. */
class DriveAddress(val url: String, val user: String, val password: String) {
    override fun toString() = "DriveAddress($url)"
}

/** One item of the drive, as the server needs it. */
data class DavItem(val name: String, val collection: Boolean, val size: Long = 0, val modified: Long = 0, val etag: String = "", val mime: String = "")

/** What the drive behind the server can do. Paths are the decoded segments under the drive's root. */
interface DavBackend {
    /** False while the Drive isn't ready (signing in, first sync): every request gets 503. */
    fun available(): Boolean
    fun stat(path: List<String>): DavItem?
    /** The children of a collection, or null if [path] isn't one. */
    fun list(path: List<String>): List<DavItem>?
    fun open(path: List<String>): ByteSource?
    /** Stores a file's bytes; returns an HTTP status (201, 204, 403, 409, 507…). */
    fun put(path: List<String>, body: InputStream): Int
    fun mkcol(path: List<String>): Int
    fun move(from: List<String>, to: List<String>, overwrite: Boolean): Int
    fun delete(path: List<String>): Int
    /** Finder holds a lock while it writes; the upload waits until it lets go. */
    fun locked(path: List<String>, held: Boolean) {}
}

/**
 * Teragram's network drive (D-050): a small WebDAV server (RFC 4918) on 127.0.0.1 that Finder
 * mounts under Locations, like any network drive. It browses the Drive, opens files by streaming
 * them from Telegram, and takes files in (the backend keeps them in a private cache and uploads
 * them one at a time).
 *
 * Security (RULES.md §3): loopback only, a random port, and a random per-run password that every
 * request must send (HTTP Basic, RFC 7617). The secret is not in the URL: the address is in the
 * mount table, which every account on the Mac can read (security review, 2026-12-15). Paths are
 * decoded and checked by [DavPaths.parse]; names from Telegram never reach the file system here.
 * Connections are bounded; heads and bodies are capped.
 */
class DavServer(private val backend: DavBackend, val volumeName: String = "Teragram") : AutoCloseable {
    val user = "teragram"
    /** Given to the mount tool privately (stdin), never on a command line or in the URL. */
    val password: String = ByteArray(24).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
    private val expectedAuth = "Basic " + java.util.Base64.getEncoder().encodeToString("$user:$password".toByteArray(Charsets.UTF_8))
    private val server = ServerSocket(0, 128, InetAddress.getLoopbackAddress())
    private val threads = AtomicInteger()
    // Requests beyond the workers wait their turn in the queue. Closing them instead broke Finder's
    // copies: while it reads many files for previews, the next PUT found every worker busy, its
    // connection was dropped and Finder stopped the copy with error -8062 (D-050, seen live).
    private val workers = ThreadPoolExecutor(MAX_CONNECTIONS, MAX_CONNECTIONS, 30, TimeUnit.SECONDS, LinkedBlockingQueue(MAX_WAITING)) { r ->
        Thread(r, "teragram-dav-${threads.incrementAndGet()}").apply { isDaemon = true }
    }.apply { allowCoreThreadTimeOut(true) }
    private val acceptor = Thread({ acceptLoop() }, "teragram-dav-accept").apply { isDaemon = true }

    /** Finder's own files (.DS_Store, "._" AppleDouble): kept for this run only, never uploaded. */
    private val clutter = ConcurrentHashMap<String, ByteArray>()
    private val clutterBytes = AtomicInteger()
    private val locks = ConcurrentHashMap<String, Lock>()
    /** The status the current request was answered with (0 = nothing sent yet), for the log and for answering a failure. */
    private val status = ThreadLocal.withInitial { 0 }

    private class Lock(val token: String, val path: List<String>, @Volatile var until: Long)

    val port: Int get() = server.localPort

    val address: DriveAddress get() = DriveAddress(url, user, password)

    /** The address Finder mounts; its last segment names the volume. Holds no secret. */
    val url: String get() = "http://127.0.0.1:$port/${DavPaths.encodeSegment(volumeName)}/"

    init {
        acceptor.start()
    }

    private fun acceptLoop() {
        while (!server.isClosed) {
            val socket = try { server.accept() } catch (_: IOException) { break }
            try { workers.execute { handle(socket) } } catch (_: RejectedExecutionException) {
                com.teragram.core.log.AppLog.warn("dav", "too many requests waiting, one turned away")
                runCatching { socket.close() }
            }
        }
    }

    private class Request(val method: String, val target: String, val headers: Map<String, String>, val input: InputStream) {
        fun header(name: String) = headers[name.lowercase()]
    }

    private fun handle(socket: Socket) {
        socket.use { s ->
            s.soTimeout = HEAD_TIMEOUT_MS
            val input = s.getInputStream().buffered(64 * 1024)
            val out = BufferedOutputStream(s.getOutputStream(), 64 * 1024)
            try {
                val head = readHead(input) ?: return
                s.soTimeout = BODY_TIMEOUT_MS
                val lines = head.split("\r\n")
                val first = lines.first().split(' ')
                if (first.size < 2) return respond(out, 400, "Bad Request")
                val headers = lines.drop(1).mapNotNull { l -> l.indexOf(':').takeIf { it > 0 }?.let { l.substring(0, it).trim().lowercase() to l.substring(it + 1).trim() } }.toMap()
                val started = System.currentTimeMillis()
                val method = first[0].uppercase()
                status.set(0)
                try {
                    route(Request(method, first[1], headers, input), out)
                } finally {
                    // Refused and slow requests only, so a failed Finder copy can be traced: the method,
                    // the status, what kind of name it was and how long it took. Never a path or a name.
                    val took = System.currentTimeMillis() - started
                    val code = status.get()
                    val lookup = code == 404 && (method == "PROPFIND" || method == "GET" || method == "HEAD")
                    if ((code >= 400 && !lookup && code != 401) || took > 1_000 || TRACE) {
                        val kind = DavPaths.parse(first[1])?.lastOrNull()?.let(::nameKind) ?: "none"
                        com.teragram.core.log.AppLog.info("dav", "$method $code $kind ${rangeNote(headers["range"])} ${took}ms")
                    }
                }
            } catch (_: SocketException) {
                // The client went away: nothing to answer.
            } catch (e: IOException) {
                // A file Telegram couldn't give us. Closing without an answer made macOS's WebDAV client
                // ask again at once, thousands of times a minute, and every read and copy waited behind
                // it (Finder error -8062, D-050). Answer instead, when nothing has been sent yet.
                com.teragram.core.log.AppLog.warn("dav", "read failed: ${e.javaClass.simpleName}")
                if (status.get() == 0) runCatching { respond(out, 502, "Bad Gateway") }
            } catch (e: Exception) {
                // Never the path or a name in the log: only what kind of failure it was.
                com.teragram.core.log.AppLog.warn("dav", "request failed: ${e.javaClass.simpleName}")
                runCatching { respond(out, 500, "Internal Server Error") }
            }
        }
    }

    private fun route(r: Request, out: OutputStream) {
        if (!authorized(r.header("authorization"))) {
            // Read a little of what was sent (never a whole upload), so the client sees the 401
            // rather than a reset connection.
            runCatching { body(r).use { b -> b.readNBytes(MAX_IGNORED_BODY.toInt()) } }
            return respond(out, 401, "Unauthorized", "WWW-Authenticate: Basic realm=\"Teragram\", charset=\"UTF-8\"\r\n")
        }
        val segments = DavPaths.parse(r.target) ?: return respond(out, 400, "Bad Request")
        if (segments.isEmpty() || segments[0] != volumeName) return respond(out, 404, "Not Found")
        val path = segments.drop(1)
        if (r.method == "OPTIONS") return respond(out, 200, "OK", OPTIONS_HEADERS)
        if (!backend.available()) { drain(r); return respond(out, 503, "Service Unavailable", "Retry-After: 5\r\n") }
        val name = path.lastOrNull()
        val isClutter = name != null && DavNames.clutter(name)
        when (r.method) {
            "PROPFIND" -> { drain(r); propfind(r, out, path, isClutter) }
            "GET", "HEAD" -> if (isClutter) getClutter(r, out, path) else get(r, out, path)
            "PUT" -> if (r.header("transfer-encoding")?.contains("chunked", true) != true && r.header("content-length")?.trim()?.toLongOrNull()?.takeIf { it >= 0 } == null) {
                respond(out, 411, "Length Required")
            } else if (isClutter) putClutter(r, out, path) else {
                if (r.header("expect")?.equals("100-continue", true) == true) { out.write("HTTP/1.1 100 Continue\r\n\r\n".toByteArray()); out.flush() }
                // Whatever the answer, read what's left of the body so the sender gets it (capped).
                val status = body(r).use { b -> backend.put(path, b).also { runCatching { discard(b) } } }
                respond(out, status, reason(status))
            }
            "MKCOL" -> { drain(r); val st = if (isClutter) 403 else backend.mkcol(path); respond(out, st, reason(st)) }
            "DELETE" -> { drain(r); val st = if (isClutter) { clutter.remove(key(path))?.let { clutterBytes.addAndGet(-it.size) }; 204 } else backend.delete(path); respond(out, st, reason(st)) }
            "MOVE" -> { drain(r); move(r, out, path, isClutter) }
            "COPY" -> { drain(r); respond(out, 403, "Forbidden") } // a copy would share Telegram parts: see D-050
            "LOCK" -> { drain(r); lock(r, out, path) }
            "UNLOCK" -> { drain(r); unlock(r, out) }
            "PROPPATCH" -> { drain(r); xml(out, 207, DavXml.proppatch(DavPaths.href(prefix() + path, false))) }
            else -> { drain(r); respond(out, 405, "Method Not Allowed", "Allow: $ALLOW\r\n") }
        }
    }

    private fun prefix() = listOf(volumeName)

    private fun entry(path: List<String>, item: DavItem) = DavEntry(
        href = DavPaths.href(prefix() + path, item.collection), name = item.name.ifEmpty { volumeName }, collection = item.collection,
        size = item.size, modified = httpDate(item.modified), created = isoDate(item.modified), etag = item.etag, mime = item.mime,
    )

    private fun propfind(r: Request, out: OutputStream, path: List<String>, isClutter: Boolean) {
        if (isClutter) {
            val bytes = clutter[key(path)] ?: return respond(out, 404, "Not Found")
            return xml(out, 207, DavXml.multistatus(listOf(entry(path, DavItem(path.last(), false, bytes.size.toLong(), System.currentTimeMillis())))))
        }
        val item = backend.stat(path) ?: return respond(out, 404, "Not Found")
        val entries = arrayListOf(entry(path, item))
        // Depth "infinity" is answered as 1 (RFC 4918 §9.1 lets servers refuse it; Finder never asks).
        if (item.collection && r.header("depth") != "0") backend.list(path)?.forEach { entries += entry(path + it.name, it) }
        // No quota properties: when a server reports them, macOS asks for the free space while it is
        // still mounting, can't answer itself, and waits out a 90 s kernel timeout on every start
        // (D-050). Without them Finder shows "Zero KB available" but copies normally.
        xml(out, 207, DavXml.multistatus(entries))
    }

    private fun get(r: Request, out: OutputStream, path: List<String>) {
        val item = backend.stat(path) ?: return respond(out, 404, "Not Found")
        if (item.collection) return respond(out, 200, "OK")
        val source = backend.open(path) ?: return respond(out, 404, "Not Found")
        source.use { src ->
            val size = src.size
            if (size <= 0) return respond(out, 200, "OK")
            val rangeHeader = r.header("range")
            val range = ByteRange.parse(rangeHeader, size) ?: return respond(out, 416, "Range Not Satisfiable", "Content-Range: bytes */$size\r\n")
            val partial = rangeHeader != null
            val head = buildString {
                append(if (partial) "HTTP/1.1 206 Partial Content\r\n" else "HTTP/1.1 200 OK\r\n")
                append("Content-Type: ${com.teragram.core.stream.LoopbackServer.safeMime(item.mime)}\r\n")
                append("Accept-Ranges: bytes\r\nContent-Length: ${range.length}\r\n")
                if (partial) append("Content-Range: bytes ${range.first}-${range.last}/$size\r\n")
                append("Last-Modified: ${httpDate(item.modified)}\r\n")
                if (item.etag.isNotEmpty()) append("ETag: \"${item.etag}\"\r\n")
                append("Connection: close\r\n\r\n")
            }
            status.set(if (partial) 206 else 200)
            out.write(head.toByteArray(Charsets.US_ASCII))
            if (r.method == "HEAD") return out.flush()
            val buffer = ByteArray(256 * 1024)
            var position = range.first
            while (position <= range.last) {
                val n = src.read(position, buffer, 0, minOf(buffer.size.toLong(), range.last - position + 1).toInt())
                if (n < 0) break
                out.write(buffer, 0, n)
                position += n
            }
            out.flush()
        }
    }

    private fun getClutter(r: Request, out: OutputStream, path: List<String>) {
        val bytes = clutter[key(path)] ?: return respond(out, 404, "Not Found")
        status.set(200)
        out.write("HTTP/1.1 200 OK\r\nContent-Type: application/octet-stream\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".toByteArray(Charsets.US_ASCII))
        if (r.method == "GET") out.write(bytes)
        out.flush()
    }

    private fun putClutter(r: Request, out: OutputStream, path: List<String>) {
        if (r.header("expect")?.equals("100-continue", true) == true) { out.write("HTTP/1.1 100 Continue\r\n\r\n".toByteArray()); out.flush() }
        // Read what's left too, so the sender gets the answer instead of a broken connection.
        val bytes = body(r).use { b -> b.readNBytes(MAX_CLUTTER_FILE + 1).also { discard(b) } }
        // Never answer "saved" for bytes that weren't kept: over the limit is "no room" (507).
        if (bytes.size > MAX_CLUTTER_FILE || clutterBytes.get() + bytes.size > MAX_CLUTTER_TOTAL) return respond(out, 507, "Insufficient Storage")
        clutter.put(key(path), bytes)?.let { clutterBytes.addAndGet(-it.size) }
        clutterBytes.addAndGet(bytes.size)
        respond(out, 201, "Created")
    }

    private fun move(r: Request, out: OutputStream, path: List<String>, isClutter: Boolean) {
        val dest = r.header("destination")?.let { DavPaths.parse(it) } ?: return respond(out, 400, "Bad Request")
        if (dest.size < 2 || dest[0] != volumeName) return respond(out, 502, "Bad Gateway")
        val to = dest.drop(1)
        val overwrite = r.header("overwrite")?.equals("F", true) != true
        if (isClutter) {
            val bytes = clutter[key(path)] ?: return respond(out, 404, "Not Found")
            if (DavNames.clutter(to.last())) {
                clutter.remove(key(path))
                clutter.put(key(to), bytes)?.let { clutterBytes.addAndGet(-it.size) }
                return respond(out, 201, "Created")
            }
            // A system-named file renamed to a real name becomes a real file: it goes to the cache.
            val status = backend.put(to, bytes.inputStream())
            if (status in 200..299) clutter.remove(key(path))?.let { clutterBytes.addAndGet(-it.size) }
            return respond(out, status, reason(status))
        }
        val status = backend.move(path, to, overwrite)
        respond(out, status, reason(status))
    }

    private fun lock(r: Request, out: OutputStream, path: List<String>) {
        val now = System.currentTimeMillis()
        locks.values.removeIf { it.until < now }
        val seconds = r.header("timeout")?.substringAfter("Second-", "")?.substringBefore(',')?.toIntOrNull()?.coerceIn(1, LOCK_MAX_SECONDS) ?: LOCK_MAX_SECONDS
        // A refresh names its lock in the If header; keep that token.
        val refresh = r.header("if")?.let { h -> locks.values.firstOrNull { h.contains(it.token) } }
        val lock = refresh?.also { it.until = now + seconds * 1000L } ?: Lock("opaquelocktoken:" + java.util.UUID.randomUUID(), path, now + seconds * 1000L).also { locks[it.token] = it }
        if (refresh == null && !DavNames.clutter(path.lastOrNull() ?: "")) backend.locked(path, true)
        val body = DavXml.lock(lock.token, seconds, DavPaths.href(prefix() + path, false)).toByteArray(Charsets.UTF_8)
        status.set(200)
        out.write("HTTP/1.1 200 OK\r\nLock-Token: <${lock.token}>\r\nContent-Type: application/xml; charset=\"utf-8\"\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n".toByteArray(Charsets.US_ASCII))
        out.write(body)
        out.flush()
    }

    private fun unlock(r: Request, out: OutputStream) {
        val token = r.header("lock-token")?.trim()?.removePrefix("<")?.removeSuffix(">")
        locks.remove(token)?.let { if (!DavNames.clutter(it.path.lastOrNull() ?: "")) backend.locked(it.path, false) }
        respond(out, 204, "No Content")
    }

    /** The request body, de-chunked and capped by its declared length; empty when there is none. */
    private fun body(r: Request): InputStream {
        val chunked = r.header("transfer-encoding")?.contains("chunked", true) == true
        if (chunked) return ChunkedInput(r.input)
        val length = r.header("content-length")?.toLongOrNull() ?: 0L
        return BoundedInput(r.input, length.coerceAtLeast(0))
    }

    /** Reads and drops a body nobody needs (PROPFIND's XML, capped), so the reply isn't cut short. */
    private fun drain(r: Request) {
        if (r.method == "PUT") return
        runCatching { body(r).use { b -> var left = MAX_IGNORED_BODY; val buf = ByteArray(8192); while (left > 0) { val n = b.read(buf, 0, minOf(buf.size.toLong(), left).toInt()); if (n < 0) break; left -= n } } }
    }

    /** "whole", or where the range starts (MB) and how long it is (KB), in units the log's number scrubber keeps. */
    private fun rangeNote(header: String?): String {
        val m = header?.let { Regex("""bytes=(\d*)-(\d*)""").find(it) } ?: return "whole"
        val start = m.groupValues[1].toLongOrNull()
        val end = m.groupValues[2].toLongOrNull()
        val at = start?.let { "at ${it / 1_048_576}M" } ?: "last"
        val len = if (start != null && end != null) "len ${(end - start + 1) / 1024}K" else "len open"
        return "$at $len"
    }

    private fun discard(b: InputStream) {
        var left = MAX_DISCARD
        val buf = ByteArray(64 * 1024)
        while (left > 0) { val n = b.read(buf); if (n < 0) break; left -= n }
    }

    private fun xml(out: OutputStream, code: Int, body: String) {
        status.set(code)
        val bytes = body.toByteArray(Charsets.UTF_8)
        out.write("HTTP/1.1 $code ${reason(code)}\r\nContent-Type: application/xml; charset=\"utf-8\"\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".toByteArray(Charsets.US_ASCII))
        out.write(bytes)
        out.flush()
    }

    /** What kind of name a request was for, for the log: never the name itself. */
    private fun nameKind(name: String) = when {
        DavNames.clutter(name) -> "system-file"
        DavNames.temp(name) -> "temp"
        DavNames.hidden(name) -> "hidden"
        else -> "item"
    }

    private fun respond(out: OutputStream, code: Int, reason: String, extra: String = "") {
        status.set(code)
        out.write("HTTP/1.1 $code $reason\r\n${extra}Content-Length: 0\r\nConnection: close\r\n\r\n".toByteArray(Charsets.US_ASCII))
        out.flush()
    }

    private fun readHead(input: InputStream): String? {
        val sb = StringBuilder()
        // One deadline for the whole head, not per read: a client dripping a byte at a time can't hold a worker.
        val deadline = System.currentTimeMillis() + HEAD_TIMEOUT_MS
        while (sb.length < MAX_HEAD && System.currentTimeMillis() < deadline) {
            val b = input.read()
            if (b < 0) return null
            sb.append(b.toChar())
            if (sb.endsWith("\r\n\r\n")) return sb.toString().trimEnd()
        }
        return null
    }

    private fun authorized(header: String?) =
        header != null && MessageDigest.isEqual(header.trim().toByteArray(Charsets.UTF_8), expectedAuth.toByteArray(Charsets.UTF_8))

    private fun key(path: List<String>) = path.joinToString("/")

    /** Stops taking connections and waits (briefly) for requests in flight, so none finishes after sign-out's rescue. */
    override fun close() {
        server.close()
        workers.shutdown()
        if (!workers.awaitTermination(5, TimeUnit.SECONDS)) workers.shutdownNow()
    }

    /** Content-Length bodies: stops at the declared length. */
    private class BoundedInput(private val input: InputStream, private var left: Long) : InputStream() {
        override fun read(): Int {
            if (left <= 0) return -1
            val c = input.read()
            if (c < 0) throw IOException("Body ended early")
            left--
            return c
        }
        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (left <= 0) return -1
            val n = input.read(b, off, minOf(len.toLong(), left).toInt())
            // The sender went away before its declared length: never keep that as a whole file.
            if (n < 0) throw IOException("Body ended early")
            left -= n
            return n
        }
        override fun close() {}
    }

    /** Transfer-Encoding: chunked (RFC 9112 §7.1), which Finder uses for every upload. */
    internal class ChunkedInput(private val input: InputStream) : InputStream() {
        private var left = 0L
        private var done = false

        private fun line(): String {
            val sb = StringBuilder()
            while (sb.length < 1024) {
                val c = input.read()
                if (c < 0) throw IOException("Body ended early")
                if (c == '\n'.code) return sb.toString().trimEnd('\r')
                sb.append(c.toChar())
            }
            throw IOException("Chunk line too long")
        }

        private fun next(): Boolean {
            if (done) return false
            if (left > 0) return true
            val size = line().substringBefore(';').trim().toLongOrNull(16) ?: throw IOException("Bad chunk size")
            if (size < 0) throw IOException("Bad chunk size")
            if (size == 0L) {
                while (line().isNotEmpty()) { /* trailers */ }
                done = true
                return false
            }
            left = size
            return true
        }

        override fun read(): Int {
            val one = ByteArray(1)
            return if (read(one, 0, 1) < 0) -1 else one[0].toInt() and 0xFF
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            if (!next()) return -1
            val n = input.read(b, off, minOf(len.toLong(), left).toInt())
            if (n < 0) throw IOException("Body ended early")
            left -= n
            if (left == 0L) line() // the CRLF after the chunk
            return n
        }

        override fun close() {}
    }

    companion object {
        /** Requests handled at once; Finder reads several files in parallel while it copies. */
        const val MAX_CONNECTIONS = 48
        /** Every request in the log (method, status, kind of name, time; never a name), for debugging. */
        private val TRACE = System.getenv("TERAGRAM_DAV_TRACE") == "1"
        /** Requests that wait for a worker before any is turned away. */
        private const val MAX_WAITING = 512
        private const val MAX_HEAD = 32 * 1024
        private const val HEAD_TIMEOUT_MS = 10_000
        private const val BODY_TIMEOUT_MS = 120_000
        private const val MAX_IGNORED_BODY = 1L shl 20
        private const val MAX_CLUTTER_FILE = 1 shl 20
        private const val MAX_CLUTTER_TOTAL = 32 shl 20
        private const val MAX_DISCARD = 64L shl 20
        private const val LOCK_MAX_SECONDS = 600
        /** Telegram sets no total; Finder needs a figure, so it sees a petabyte. */
        private const val ALLOW = "OPTIONS, GET, HEAD, PUT, DELETE, MKCOL, MOVE, PROPFIND, PROPPATCH, LOCK, UNLOCK"
        // DAV class 2 (locking): without it, macOS mounts the drive read-only.
        private const val OPTIONS_HEADERS = "DAV: 1, 2\r\nMS-Author-Via: DAV\r\nAllow: $ALLOW\r\n"

        private val HTTP_DATE = DateTimeFormatter.RFC_1123_DATE_TIME.withZone(ZoneOffset.UTC)
        fun httpDate(ms: Long): String = HTTP_DATE.format(Instant.ofEpochMilli(if (ms > 0) ms else 0))
        fun isoDate(ms: Long): String = DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(if (ms > 0) ms else 0).truncatedTo(java.time.temporal.ChronoUnit.SECONDS))

        fun reason(code: Int) = when (code) {
            200 -> "OK"; 201 -> "Created"; 204 -> "No Content"; 207 -> "Multi-Status"
            400 -> "Bad Request"; 403 -> "Forbidden"; 404 -> "Not Found"; 405 -> "Method Not Allowed"
            401 -> "Unauthorized"; 409 -> "Conflict"; 411 -> "Length Required"; 412 -> "Precondition Failed"; 423 -> "Locked"; 500 -> "Internal Server Error"
            502 -> "Bad Gateway"; 503 -> "Service Unavailable"; 507 -> "Insufficient Storage"
            else -> "Status"
        }
    }
}

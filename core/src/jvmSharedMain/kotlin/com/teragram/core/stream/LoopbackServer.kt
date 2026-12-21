package com.teragram.core.stream

import com.teragram.core.telegram.TelegramSession
import kotlinx.coroutines.CoroutineScope
import java.io.BufferedOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import java.security.MessageDigest
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.SynchronousQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * A tiny HTTP/1.1 server on 127.0.0.1 that serves Telegram files with Range support, so any
 * player (mpv, ExoPlayer, VLC) can stream and seek them while they download.
 *
 * Security (RULES.md §3): loopback only, a random port, and a random per-run token in every URL.
 * Only files registered with [urlFor] are served, and only GET/HEAD requests.
 */
class LoopbackServer(
    /** Opens a fresh [ByteSource] for a registered file id; closed after each request. */
    private val open: (key: String) -> ByteSource,
) : AutoCloseable {
    private val token: String = ByteArray(24).also { SecureRandom().nextBytes(it) }
        .joinToString("") { "%02x".format(it) }
    private val server = ServerSocket(0, 16, InetAddress.getLoopbackAddress())
    private val threads = AtomicInteger()
    private fun daemon(r: Runnable) = Thread(r, "teragram-loopback-${threads.incrementAndGet()}").apply { isDaemon = true }

    // Bounded: another local process (on Android, any installed app) can connect to loopback
    // without the token, so connections beyond MAX_CONNECTIONS are closed instead of queued
    // (SECURITY.md, finding TG-P0-02).
    private val workers = ThreadPoolExecutor(0, MAX_CONNECTIONS, 30, TimeUnit.SECONDS, SynchronousQueue(), ::daemon)
    private val acceptor = Thread({ acceptLoop() }, "teragram-loopback-accept").apply { isDaemon = true }
    private val served = ConcurrentHashMap<String, String>() // key -> mime type

    val port: Int get() = server.localPort

    init {
        acceptor.start()
    }

    private fun acceptLoop() {
        while (!server.isClosed) {
            val socket = try { server.accept() } catch (_: IOException) { break }
            try {
                workers.execute { handle(socket) }
            } catch (_: RejectedExecutionException) {
                runCatching { socket.close() }
            }
        }
    }

    /** A URL that streams [key] (letters and digits only). [extension] helps players pick a demuxer. */
    fun urlFor(key: String, mimeType: String, extension: String): String {
        require(key.isNotEmpty() && key.length <= 64 && key.all { it.isLetterOrDigit() }) { "Bad stream key" }
        served[key] = safeMime(mimeType)
        val ext = extension.lowercase().filter { it.isLetterOrDigit() }.take(8).ifEmpty { "bin" }
        return "http://127.0.0.1:$port/$token/$key.$ext"
    }

    /** Back-compat for TDLib file ids. */
    fun urlFor(fileId: Int, mimeType: String, extension: String): String = urlFor("f$fileId", mimeType, extension)

    private fun handle(socket: Socket) {
        socket.use { s ->
            // Short deadline for the request head, so idle connections can't hold workers.
            s.soTimeout = HEAD_TIMEOUT_MS
            val input = s.getInputStream()
            val out = BufferedOutputStream(s.getOutputStream(), 64 * 1024)
            try {
                val request = readHead(input) ?: return
                s.soTimeout = STREAM_TIMEOUT_MS
                val lines = request.split("\r\n")
                val parts = lines.first().split(' ')
                if (parts.size < 2) return respond(out, 400, "Bad Request")
                val method = parts[0]
                if (method != "GET" && method != "HEAD") return respond(out, 405, "Method Not Allowed")
                val segments = parts[1].substringBefore('?').trim('/').split('/')
                if (segments.size != 2 || !tokenMatches(segments[0])) return respond(out, 404, "Not Found")
                val key = segments[1].substringBefore('.')
                val mime = served[key] ?: return respond(out, 404, "Not Found")
                val rangeHeader = lines.drop(1).firstOrNull { it.startsWith("range:", ignoreCase = true) }
                    ?.substringAfter(':')?.trim()
                serve(input, out, key, mime, rangeHeader, headOnly = method == "HEAD")
            } catch (_: SocketException) {
                // The player closed the connection (normal on every seek).
            } catch (_: IOException) {
                // Timed out or the stream closed; the player will retry or report it.
            }
        }
    }

    private fun serve(input: InputStream, out: OutputStream, key: String, mime: String, rangeHeader: String?, headOnly: Boolean) {
        open(key).use { stream ->
            // Players drop the connection on every seek. Notice it at once and close the stream,
            // so a read waiting for Telegram stops instead of holding a worker (and the download).
            Thread({ watchClient(input) { stream.close() } }, "teragram-loopback-watch").apply { isDaemon = true }.start()
            val size = stream.size
            if (size <= 0) return respond(out, 503, "Size Unknown")
            val range = ByteRange.parse(rangeHeader, size)
                ?: return respond(out, 416, "Range Not Satisfiable", "Content-Range: bytes */$size\r\n")
            val partial = rangeHeader != null
            // D-045: where the player reads, to see what a film's start waits for. Offsets only.
            com.teragram.core.log.AppLog.info("stream", "read from ${range.first * 1000 / size / 10.0}% (${range.first} of $size)")
            val head = buildString {
                append(if (partial) "HTTP/1.1 206 Partial Content\r\n" else "HTTP/1.1 200 OK\r\n")
                append("Content-Type: $mime\r\n")
                append("Accept-Ranges: bytes\r\n")
                append("Content-Length: ${range.length}\r\n")
                if (partial) append("Content-Range: bytes ${range.first}-${range.last}/$size\r\n")
                append("Cache-Control: no-store\r\n")
                append("Connection: close\r\n\r\n")
            }
            out.write(head.toByteArray(Charsets.US_ASCII))
            if (headOnly) return out.flush()
            val buffer = ByteArray(256 * 1024)
            var position = range.first
            while (position <= range.last) {
                val want = minOf(buffer.size.toLong(), range.last - position + 1).toInt()
                val n = stream.read(position, buffer, 0, want)
                if (n < 0) break
                out.write(buffer, 0, n)
                position += n
                // Flush as bytes arrive so the player starts decoding before the range is complete.
                out.flush()
            }
            out.flush()
        }
    }

    /** Blocks until the client closes its side, then runs [onGone]. Players send nothing after the request. */
    private fun watchClient(input: InputStream, onGone: () -> Unit) {
        while (true) {
            try {
                if (input.read() < 0) break
            } catch (_: java.net.SocketTimeoutException) {
                continue
            } catch (_: IOException) {
                break
            }
        }
        onGone()
    }

    private fun respond(out: OutputStream, code: Int, reason: String, extra: String = "") {
        out.write("HTTP/1.1 $code $reason\r\n${extra}Content-Length: 0\r\nConnection: close\r\n\r\n".toByteArray(Charsets.US_ASCII))
        out.flush()
    }

    /** Reads request headers up to the blank line; null if the client went away. Caps at 16 KB. */
    private fun readHead(input: InputStream): String? {
        val sb = StringBuilder()
        while (sb.length < 16 * 1024) {
            val b = input.read()
            if (b < 0) return null
            sb.append(b.toChar())
            if (sb.endsWith("\r\n\r\n")) return sb.toString().trimEnd()
        }
        return null
    }

    private fun tokenMatches(candidate: String): Boolean =
        MessageDigest.isEqual(candidate.toByteArray(Charsets.US_ASCII), token.toByteArray(Charsets.US_ASCII))

    override fun close() {
        server.close()
        workers.shutdownNow()
    }

    companion object {
        const val MAX_CONNECTIONS = 8
        private const val HEAD_TIMEOUT_MS = 5_000
        private const val STREAM_TIMEOUT_MS = 120_000

        /**
         * MIME types come from Telegram messages, which other people can send. Keep only a plain
         * `type/subtype` so nothing can be injected into the response headers.
         */
        internal fun safeMime(mime: String): String {
            val ok = Regex("^[A-Za-z0-9!#$&^_.+-]{1,64}/[A-Za-z0-9!#$&^_.+-]{1,64}$")
            return mime.trim().takeIf { ok.matches(it) } ?: "application/octet-stream"
        }

        /** A server that streams Telegram files through TDLib. */
        fun forTelegram(session: TelegramSession, scope: CoroutineScope): LoopbackServer {
            val owners = DownloadOwners()
            return LoopbackServer { key ->
                val fileId = key.removePrefix("f").toIntOrNull() ?: throw java.io.IOException("Unknown stream")
                TdFileStream(session, fileId, scope, owners)
            }
        }
    }
}

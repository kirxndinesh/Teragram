package com.teragram.core.dav

import com.teragram.core.drive.DriveState
import com.teragram.core.drive.Node
import com.teragram.core.drive.Op
import com.teragram.core.drive.PartRef
import com.teragram.core.stream.ByteSource
import com.teragram.core.transfer.Transfer
import com.teragram.core.transfer.TransferKind
import com.teragram.core.transfer.TransferStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import java.io.File
import java.net.HttpURLConnection
import java.net.Socket
import java.net.URL
import java.security.MessageDigest
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * D-050: the network drive end to end on 127.0.0.1, over a fake Drive and upload queue.
 * Bytes copied in must come out byte-for-byte (RULES.md §2), and a cached copy may only go
 * once the Drive has the file.
 */
class NetworkDriveTest {
    private val dir = kotlin.io.path.createTempDirectory("dav").toFile()
    private var now = 1_000_000L

    private class FakeDrive(nodes: List<Node>) : DavDrive {
        override val state = MutableStateFlow(DriveState().let { it.copy(nodes = it.nodes + nodes.associateBy { n -> n.id }) })
        override val pending = MutableStateFlow(0)
        val ops = ArrayList<Op>()
        val content = HashMap<String, ByteArray>()
        override fun ready() = true
        override suspend fun submit(op: Op): Boolean {
            ops += op
            val s = state.value
            state.value = when (op) {
                is Op.Trash -> s.copy(nodes = s.nodes + (op.id to s.nodes.getValue(op.id).copy(trashedAt = op.at)))
                is Op.Move -> s.copy(nodes = s.nodes + (op.id to s.nodes.getValue(op.id).copy(parent = op.parent)))
                is Op.Rename -> s.copy(nodes = s.nodes + (op.id to s.nodes.getValue(op.id).copy(name = op.name)))
                else -> s
            }
            return true
        }
        override suspend fun createFolder(parentId: String, name: String): String {
            val id = "f" + (state.value.nodes.size + 1)
            state.value = state.value.copy(nodes = state.value.nodes + (id to Node(id, true, parentId, name)))
            return id
        }
        /** When set, reads wait for it: a file still coming from Telegram. */
        @Volatile var slowReads: java.util.concurrent.CountDownLatch? = null
        /** When true, Telegram can't give the file (a part that isn't available). */
        @Volatile var unavailable = false
        override fun open(node: Node): ByteSource {
            if (unavailable) throw java.io.IOException("Part 1 is not available")
            val bytes = content.getValue(node.id)
            return object : ByteSource {
                override val size = bytes.size.toLong()
                override fun read(position: Long, buffer: ByteArray, offset: Int, length: Int): Int {
                    slowReads?.await()
                    if (position >= size) return -1
                    val n = minOf(length.toLong(), size - position).toInt()
                    System.arraycopy(bytes, position.toInt(), buffer, offset, n)
                    return n
                }
                override fun close() {}
            }
        }
        /** What the queue does when an upload finishes: the file appears in the Drive. */
        fun added(id: String, parent: String, name: String, bytes: ByteArray) {
            content[id] = bytes
            state.value = state.value.copy(nodes = state.value.nodes + (id to Node(id, false, parent, name, bytes.size.toLong(), parts = listOf(PartRef(1, 1, 1, bytes.size.toLong())))))
        }
    }

    private class FakeUploads : DavUploads {
        override val items = MutableStateFlow(emptyList<Transfer>())
        val uploaded = ArrayList<Pair<File, String>>()
        override suspend fun upload(file: File, folderId: String): Transfer {
            uploaded += file to folderId
            val t = Transfer("t${uploaded.size}", TransferKind.Upload, file.name, file.length(), sourcePath = file.path, folderId = folderId, nodeId = "n${uploaded.size}")
            items.value = items.value + t
            return t
        }
        override suspend fun cancel(id: String) { set(id, TransferStatus.Cancelled) }
        fun set(id: String, status: TransferStatus, error: String? = null) {
            items.value = items.value.map { if (it.id == id) it.copy(status = status, error = error) else it }
        }
    }

    private val films = Node("films", true, DriveState.ROOT, "Films")
    private val clip = Node("clip", false, "films", "Clip.mp4", 3, mime = "video/mp4", parts = listOf(PartRef(1, 1, 1, 3)))
    private val vault = Node("v", true, DriveState.ROOT, "Private", vault = com.teragram.core.drive.VaultSlots(com.teragram.core.drive.VaultKdf(1, 1, 1, ""), "", ""))
    private val drive = FakeDrive(listOf(films, clip, vault)).apply { content["clip"] = byteArrayOf(1, 2, 3) }
    private val uploads = FakeUploads()
    private val dav = DriveDav(drive, uploads, dir) { now }
    private val server = DavServer(dav)

    @AfterTest fun cleanup() { server.close(); dir.deleteRecursively() }

    private val auth = "Basic " + java.util.Base64.getEncoder().encodeToString("${server.user}:${server.password}".toByteArray())

    private fun call(method: String, path: String, body: ByteArray? = null, headers: Map<String, String> = emptyMap(), chunked: Boolean = false, authorization: String? = auth): Pair<Int, ByteArray> {
        // HttpURLConnection refuses WebDAV methods, so speak HTTP/1.1 directly, as Finder does.
        Socket("127.0.0.1", server.port).use { s ->
            val target = URL(server.url).path + path
            val head = StringBuilder("$method $target HTTP/1.1\r\nHost: 127.0.0.1\r\n")
            if (authorization != null) head.append("Authorization: $authorization\r\n")
            headers.forEach { (k, v) -> head.append("$k: $v\r\n") }
            if (body != null) head.append(if (chunked) "Transfer-Encoding: chunked\r\n" else "Content-Length: ${body.size}\r\n")
            head.append("\r\n")
            val out = s.getOutputStream()
            out.write(head.toString().toByteArray())
            if (body != null) {
                if (chunked) {
                    var i = 0
                    while (i < body.size) {
                        val n = minOf(Random.nextInt(1, 70_000), body.size - i)
                        out.write("${n.toString(16)}\r\n".toByteArray()); out.write(body, i, n); out.write("\r\n".toByteArray())
                        i += n
                    }
                    out.write("0\r\n\r\n".toByteArray())
                } else out.write(body)
            }
            out.flush()
            val all = s.getInputStream().readBytes()
            val text = String(all, Charsets.ISO_8859_1)
            val split = text.indexOf("\r\n\r\n")
            val code = text.substringAfter(' ').substringBefore(' ').toInt()
            return code to all.copyOfRange(split + 4, all.size)
        }
    }

    private fun sha(b: ByteArray) = MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    @Test fun finderSeesTheDriveButNotVaultsOrOtherPaths() {
        val (code, body) = call("PROPFIND", "", headers = mapOf("Depth" to "1"))
        assertEquals(207, code)
        val xml = body.decodeToString()
        assertTrue(xml.contains("<D:displayname>Films</D:displayname>"))
        assertFalse(xml.contains("Private"), "Vaults stay out of the network drive")
        assertEquals(400, call("PROPFIND", "Films/%2E%2E/%2E%2E").first)
    }

    @Test fun nothingWithoutThePasswordAndNoSecretInTheAddress() {
        assertEquals(401, call("PROPFIND", "", authorization = null).first)
        assertEquals(401, call("OPTIONS", "", authorization = null).first)
        val wrong = "Basic " + java.util.Base64.getEncoder().encodeToString("${server.user}:${"0".repeat(48)}".toByteArray())
        assertEquals(401, call("GET", "Films/Clip.mp4", authorization = wrong).first)
        assertEquals(401, call("PUT", "Films/x.bin", byteArrayOf(1), authorization = null).first)
        assertTrue(uploads.uploaded.isEmpty() && dav.waiting.isEmpty())
        // The mount table shows the address to every account on the Mac: it must not carry the secret.
        assertFalse(server.url.contains(server.password))
        assertFalse(server.address.toString().contains(server.password))
    }

    @Test fun noQuotaSoMacOsMountsAtOnce() {
        // With quota properties macOS asked for the free space mid-mount and waited 90 s (D-050).
        val body = call("PROPFIND", "", headers = mapOf("Depth" to "0")).second.toString(Charsets.UTF_8)
        assertFalse(body.contains("quota"))
    }

    @Test fun macOsMountsItWritable() {
        val s = Socket("127.0.0.1", server.port)
        s.getOutputStream().write("OPTIONS ${URL(server.url).path} HTTP/1.1\r\nAuthorization: $auth\r\n\r\n".toByteArray())
        val reply = String(s.getInputStream().readBytes())
        assertTrue(reply.contains("DAV: 1, 2"), "class 2 or macOS mounts read-only")
        s.close()
    }

    @Test fun aCopyWaitsItsTurnWhileFinderReadsMoreFilesThanThereAreWorkers() {
        // Seen live (D-050): Finder reads many videos for previews while it copies. With every worker
        // busy, the next PUT's connection was closed and Finder stopped the copy with error -8062.
        val gate = java.util.concurrent.CountDownLatch(1)
        drive.slowReads = gate
        val pool = java.util.concurrent.Executors.newCachedThreadPool()
        try {
            val reads = (1..DavServer.MAX_CONNECTIONS + 8).map { pool.submit<Int> { call("GET", "Films/Clip.mp4").first } }
            Thread.sleep(500) // every worker is now waiting on a read
            val bytes = Random.nextBytes(200_000)
            val put = pool.submit<Int> { call("PUT", "Films/New.bin", bytes).first }
            Thread.sleep(300)
            gate.countDown()
            assertEquals(201, put.get(20, java.util.concurrent.TimeUnit.SECONDS))
            reads.forEach { assertEquals(200, it.get(20, java.util.concurrent.TimeUnit.SECONDS)) }
            assertContentEquals(bytes, call("GET", "Films/New.bin").second)
        } finally {
            gate.countDown()
            pool.shutdownNow()
        }
    }

    @Test fun aFileTelegramCantGiveIsAnsweredNotDropped() {
        // Seen live (D-050): the connection was closed without an answer, macOS's WebDAV client asked
        // again at once, thousands of times a minute, and reads and copies hung behind it.
        drive.unavailable = true
        assertEquals(502, call("GET", "Films/Clip.mp4").first)
        drive.unavailable = false
        assertContentEquals(byteArrayOf(1, 2, 3), call("GET", "Films/Clip.mp4").second)
    }

    @Test fun openingAFileStreamsItWithRanges() {
        assertContentEquals(byteArrayOf(1, 2, 3), call("GET", "Films/Clip.mp4").second)
        val (code, part) = call("GET", "Films/Clip.mp4", headers = mapOf("Range" to "bytes=1-"))
        assertEquals(206, code)
        assertContentEquals(byteArrayOf(2, 3), part)
    }

    @Test fun aFinderCopyIsByteForByteAndUploadsOnlyWhenSettled() = runBlocking {
        val original = Random(7).nextBytes(3 * 1024 * 1024 + 17)
        // Finder's order: an empty file, a lock, the bytes (chunked), the AppleDouble file, unlock.
        assertEquals(201, call("PUT", "Films/Holiday.mov", ByteArray(0)).first)
        val lockReply = call("LOCK", "Films/Holiday.mov", "<lockinfo/>".toByteArray(), mapOf("Timeout" to "Second-600"))
        assertEquals(200, lockReply.first)
        val token = Regex("opaquelocktoken:[0-9a-f-]+").find(lockReply.second.decodeToString())!!.value
        assertEquals(204, call("PUT", "Films/Holiday.mov", original, chunked = true).first)
        assertEquals(201, call("PUT", "Films/._Holiday.mov", ByteArray(4096), chunked = true).first)

        // It is in Finder at once, from the cache, with the right bytes.
        assertTrue(call("PROPFIND", "Films", headers = mapOf("Depth" to "1")).second.decodeToString().contains("Holiday.mov"))
        assertEquals(sha(original), sha(call("GET", "Films/Holiday.mov").second))

        dav.step()
        assertTrue(uploads.uploaded.isEmpty(), "not while Finder still holds the lock")
        assertEquals(204, call("UNLOCK", "Films/Holiday.mov", headers = mapOf("Lock-Token" to "<$token>")).first)
        dav.step()
        assertTrue(uploads.uploaded.isEmpty(), "not until the copy has settled")
        now += DriveDav.SETTLE_MS
        dav.step()
        assertEquals(1, uploads.uploaded.size)
        val (cached, folder) = uploads.uploaded.single()
        assertEquals("films", folder)
        assertEquals("Holiday.mov", cached.name)
        assertEquals(sha(original), sha(cached.readBytes()), "the queue gets exactly what Finder sent")
        assertFalse(dav.waiting.isEmpty())
        // The AppleDouble file never reaches the queue.
        assertTrue(uploads.uploaded.none { it.first.name.startsWith("._") })
    }

    @Test fun theCacheCopyGoesOnlyAfterTelegramHasTheFile() = runBlocking {
        val bytes = Random(1).nextBytes(1000)
        call("PUT", "Films/a.bin", bytes)
        now += DriveDav.SETTLE_MS
        dav.step()
        val cached = uploads.uploaded.single().first
        // Done, but only saved locally ("waiting to sync"): keep the copy.
        uploads.set("t1", TransferStatus.Done, error = "Saved; waiting to sync")
        drive.added("n1", "films", "a.bin", bytes)
        drive.pending.value = 1
        dav.step()
        assertTrue(cached.exists())
        drive.pending.value = 0
        dav.step()
        assertFalse(cached.exists())
        assertTrue(dav.waiting.isEmpty())
        assertEquals(sha(bytes), sha(call("GET", "Films/a.bin").second), "now served from the Drive")
    }

    @Test fun oneAtATimeAndAFailureIsNeverResentByItself() = runBlocking {
        call("PUT", "Films/one.bin", byteArrayOf(1))
        call("PUT", "Films/two.bin", byteArrayOf(2))
        now += DriveDav.SETTLE_MS
        dav.step(); dav.step()
        assertEquals(1, uploads.uploaded.size, "the second waits for the first")
        uploads.set("t1", TransferStatus.Failed, error = "network")
        dav.step(); dav.step(); dav.step()
        assertEquals(2, uploads.uploaded.size, "a failure lets the next one go")
        assertEquals(listOf("one.bin", "two.bin"), uploads.uploaded.map { it.first.name }, "and is never queued twice")
        assertTrue(uploads.uploaded[0].first.exists(), "a failed upload keeps its copy for Retry")
    }

    @Test fun aRestartNeitherLosesNorRepeatsAnUpload() = runBlocking {
        call("PUT", "Films/keep.bin", byteArrayOf(9, 9))
        now += DriveDav.SETTLE_MS
        dav.step()
        val again = DriveDav(drive, uploads, dir) { now }
        again.step(); again.step()
        assertEquals(1, uploads.uploaded.size)
        assertEquals(1, again.waiting.size)
    }

    @Test fun deleteGoesToTheTrashAndReplaceTrashesTheOldVersion() = runBlocking {
        assertEquals(204, call("DELETE", "Films/Clip.mp4").first)
        assertTrue(drive.ops.single() is Op.Trash, "never a permanent delete")
        drive.state.value = drive.state.value.copy(nodes = drive.state.value.nodes + ("clip" to clip))
        val v2 = byteArrayOf(4, 5, 6, 7)
        assertEquals(201, call("PUT", "Films/Clip.mp4", v2).first)
        now += DriveDav.SETTLE_MS
        dav.step()
        uploads.set("t1", TransferStatus.Done)
        drive.added("n1", "films", "Clip.mp4", v2)
        dav.step()
        assertTrue(drive.ops.any { it is Op.Trash && it.id == "clip" }, "the old version goes to the Trash")
    }

    @Test fun foldersMoveAndRenameButNeverIntoThemselves() = runBlocking {
        assertEquals(201, call("MKCOL", "Shows").first)
        val shows = drive.state.value.nodes.values.first { it.name == "Shows" }
        val base = URL(server.url).path
        assertEquals(201, call("MOVE", "Films/Clip.mp4", headers = mapOf("Destination" to "http://127.0.0.1:${server.port}${base}Shows/Trailer.mp4")).first)
        assertEquals("Trailer.mp4", drive.state.value["clip"]!!.name)
        assertEquals(shows.id, drive.state.value["clip"]!!.parent)
        assertEquals(403, call("MOVE", "Shows", headers = mapOf("Destination" to "${base}Shows/Inner")).first)
        assertEquals(502, call("MOVE", "Shows", headers = mapOf("Destination" to "/Elsewhere/x")).first)
    }

    @Test fun anAppsSafeSaveKeepsEveryByte() = runBlocking {
        // TextEdit-style: write a hidden temp file, then rename it over the real name.
        val saved = Random(3).nextBytes(3 * 1024 * 1024)
        assertEquals(201, call("PUT", "Films/.sb-1234-notes", saved, chunked = true).first)
        now += DriveDav.SETTLE_MS
        dav.step()
        assertTrue(uploads.uploaded.isEmpty(), "a hidden temp file never uploads by itself")
        assertTrue(dav.waiting.isEmpty())
        assertEquals(201, call("MOVE", "Films/.sb-1234-notes", headers = mapOf("Destination" to "${URL(server.url).path}Films/Notes.txt")).first)
        assertEquals(sha(saved), sha(call("GET", "Films/Notes.txt").second))
        now += DriveDav.SETTLE_MS
        dav.step()
        assertEquals("Notes.txt", uploads.uploaded.single().first.name)
        assertEquals(sha(saved), sha(uploads.uploaded.single().first.readBytes()))
    }

    @Test fun aSafeSaveOverADriveFileKeepsTheOldOneUntilTheNewOneIsUp() = runBlocking {
        val v2 = Random(4).nextBytes(5000)
        call("PUT", "Films/.Clip.mp4.tmp", v2)
        assertEquals(204, call("MOVE", "Films/.Clip.mp4.tmp", headers = mapOf("Destination" to "${URL(server.url).path}Films/Clip.mp4")).first)
        assertTrue(drive.ops.isEmpty(), "nothing trashed yet")
        val listing = call("PROPFIND", "Films", headers = mapOf("Depth" to "1")).second.decodeToString()
        assertEquals(1, Regex("Clip").findAll(listing).count { true }.let { if (it > 0) 1 else 0 })
        assertFalse(listing.contains("Clip (2)"), "Finder never sees both versions")
        assertEquals(sha(v2), sha(call("GET", "Films/Clip.mp4").second))
        now += DriveDav.SETTLE_MS
        dav.step()
        uploads.set("t1", TransferStatus.Done)
        drive.added("n1", "films", "Clip.mp4", v2)
        dav.step()
        assertTrue(drive.ops.single().let { it is Op.Trash && it.id == "clip" })
        assertEquals(sha(v2), sha(call("GET", "Films/Clip.mp4").second))
    }

    @Test fun systemFilesStayInMemoryAndARenameMakesThemReal() {
        assertEquals(201, call("PUT", "Films/.DS_Store", ByteArray(100)).first)
        assertEquals(507, call("PUT", "Films/._big", ByteArray(2 shl 20)).first, "never 'saved' for bytes that weren't kept")
        val bytes = Random(5).nextBytes(777)
        call("PUT", "Films/._keep", bytes)
        assertEquals(201, call("MOVE", "Films/._keep", headers = mapOf("Destination" to "${URL(server.url).path}Films/keep.bin")).first)
        assertEquals(sha(bytes), sha(call("GET", "Films/keep.bin").second))
        assertEquals(403, call("MKCOL", ".TemporaryItems").first)
        assertEquals(403, call("MKCOL", ".hidden-folder").first, "would become a Telegram channel")
    }

    @Test fun aHiddenFolderInsideACopiedFolderIsKept() = runBlocking {
        // Seen live (D-050): a project folder with a hidden folder in it stopped Finder's copy with
        // "you don't have permission to access some of the items" (MKCOL 403).
        assertEquals(201, call("MKCOL", "Films/.cache").first)
        val bytes = Random(9).nextBytes(4_000)
        assertEquals(201, call("PUT", "Films/.cache/index.bin", bytes).first)
        assertEquals(sha(bytes), sha(call("GET", "Films/.cache/index.bin").second))
        assertTrue(call("PROPFIND", "Films", headers = mapOf("Depth" to "1")).second.toString(Charsets.UTF_8).contains(".cache"))
        assertEquals(403, call("MKCOL", "Films/.Trashes").first, "the system's own folders stay out")
    }

    @Test fun hiddenFilesFromAFinderCopyUploadTooOnlyLater() = runBlocking {
        val bytes = Random(8).nextBytes(300)
        call("PUT", "Films/.gitignore", bytes)
        now += DriveDav.SETTLE_MS
        dav.step()
        assertTrue(uploads.uploaded.isEmpty(), "a hidden file waits in case it is a safe save's temp file")
        now += DriveDav.HIDDEN_SETTLE_MS
        dav.step()
        assertEquals(".gitignore", uploads.uploaded.single().first.name)
        // An app's working file is never uploaded and never removed by the cache.
        call("PUT", "Films/~\$Report.docx", bytes)
        now += DriveDav.STALE_MS * 2
        uploads.set("t1", TransferStatus.Failed)
        dav.step()
        assertEquals(1, uploads.uploaded.size)
        assertEquals(200, call("GET", "Films/~%24Report.docx").first)
    }

    @Test fun anUploadCutOffMidwayIsNeverKept() {
        Socket("127.0.0.1", server.port).use { s ->
            // Promises 10,000 bytes, sends 10, then goes away.
            s.getOutputStream().write("PUT ${URL(server.url).path}Films/cut.bin HTTP/1.1\r\nAuthorization: $auth\r\nContent-Length: 10000\r\n\r\n0123456789".toByteArray())
            s.shutdownOutput()
            val reply = String(s.getInputStream().readBytes())
            assertFalse(reply.startsWith("HTTP/1.1 2"), reply.take(40))
        }
        assertTrue(dav.waiting.isEmpty())
        assertEquals(404, call("GET", "Films/cut.bin").first)
        Socket("127.0.0.1", server.port).use { s ->
            s.getOutputStream().write("PUT ${URL(server.url).path}Films/nolength.bin HTTP/1.1\r\nAuthorization: $auth\r\n\r\n".toByteArray())
            assertTrue(String(s.getInputStream().readBytes()).startsWith("HTTP/1.1 411"))
        }
    }

    @Test fun aCachedFileWithoutItsRecordIsRecoveredNotDeleted() = runBlocking {
        val bytes = Random(9).nextBytes(4000)
        call("PUT", "Films/kept.bin", bytes)
        // The record list is lost (a crash, or the file became unreadable).
        File(dir, "drive-inbox.json").writeText("not json")
        val again = DriveDav(drive, uploads, dir) { now }
        assertEquals(1, again.waiting.size)
        now += DriveDav.SETTLE_MS
        again.step()
        val (file, folder) = uploads.uploaded.single()
        assertEquals(sha(bytes), sha(file.readBytes()))
        assertEquals(DriveDav.RECOVERED, drive.state.value[folder]!!.name)
    }

    @Test fun signOutKeepsWhatItCouldNotMove() {
        call("PUT", "Films/a.bin", byteArrayOf(1, 2))
        call("PUT", "Films/b.bin", byteArrayOf(3, 4))
        var calls = 0
        val r = dav.rescue { _, _ -> if (calls++ == 0) throw java.io.IOException("Downloads is full") }
        assertEquals(1, r.moved)
        assertEquals(1, r.failed)
        assertEquals(503, call("PUT", "Films/c.bin", byteArrayOf(5)).first, "nothing is taken in once sign-out began")
    }

    @Test fun aCopyIntoAFolderThatWentAwayLandsInRecovered() = runBlocking {
        call("PUT", "Films/late.bin", byteArrayOf(3))
        drive.submit(Op.Trash("films", now))
        now += DriveDav.SETTLE_MS
        dav.step()
        val folder = uploads.uploaded.single().second
        assertEquals(DriveDav.RECOVERED, drive.state.value[folder]!!.name)
    }
}

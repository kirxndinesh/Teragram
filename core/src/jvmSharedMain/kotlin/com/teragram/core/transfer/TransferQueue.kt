package com.teragram.core.transfer

import com.teragram.core.drive.CaptionTag
import com.teragram.core.drive.DriveService
import com.teragram.core.drive.Node
import com.teragram.core.UserText
import com.teragram.core.drive.NodeIds
import com.teragram.core.drive.Op
import com.teragram.core.drive.PartRef
import com.teragram.core.media.FileKind
import com.teragram.core.media.FileKinds
import com.teragram.core.store.JsonStore
import com.teragram.core.telegram.TelegramFiles
import com.teragram.core.telegram.writeOwnerOnly
import dev.g000sha256.tdl.dto.MessageDocument
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.security.MessageDigest

@Serializable enum class TransferKind { Upload, Download }

@Serializable enum class TransferStatus { Queued, Preparing, Running, Paused, Done, Failed, Cancelled }

/** One upload or download, saved so it survives restarts (TRF-3, TRF-4). */
@Serializable
data class Transfer(
    val id: String,
    val kind: TransferKind,
    val name: String,
    val size: Long = 0,
    val status: TransferStatus = TransferStatus.Queued,
    val done: Long = 0,
    val error: String? = null,
    val createdAt: Long = 0,
    val finishedAt: Long = 0,
    // Upload
    val sourcePath: String = "",
    val deleteSourceAfter: Boolean = false,
    val folderId: String = "",
    val nodeId: String = "",
    val sha256: String = "",
    val mime: String = "",
    val partSize: Long = 0,
    val partCount: Int = 0,
    val parts: List<PartRef> = emptyList(),
    /** The same error, translatable (APP-6); [error] keeps the English text. */
    val errorText: UserText? = null,
    // Download
    val deliveredTo: String = "",
    /** Kept on this device as an offline copy instead of going to Downloads (OFF-2). */
    val offline: Boolean = false,
    /** Vault uploads: the Vault, and the file key sealed with the Vault's key (never stored in the clear). */
    val vaultId: String = "",
    val sealedKey: String = "",
    /** The channel the parts go to, fixed when queued so a retry looks where it sent (D-040); 0 = Storage. */
    val chat: Long = 0,
) {
    val active: Boolean get() = status == TransferStatus.Queued || status == TransferStatus.Preparing || status == TransferStatus.Running
    val fraction: Float get() = if (size <= 0) 0f else (done.toFloat() / size).coerceIn(0f, 1f)
}

/** What the platform does around transfers. */
interface TransferPlatform {
    /** Moves a finished download where the user sees it (Downloads); returns its path or URI. */
    fun deliver(file: File, name: String, mime: String): String

    /** A ≤ 320 px JPEG thumbnail of an image or video, written to [out], or null. */
    fun thumbnail(source: File, kind: FileKind, out: File): TelegramFiles.Thumb? = null
}

/**
 * The durable transfer queue. Runs up to [parallel] transfers at once; everything else waits.
 * Uploads go to the Storage channel as documents (originals, never re-encoded: D-006).
 */
class TransferQueue(
    private val drive: DriveService,
    private val platform: TransferPlatform,
    private val workDir: File,
    private val scope: CoroutineScope,
    var parallel: Int = 3,
) : com.teragram.core.app.TransferApi {
    private val store = JsonStore(File(workDir, "transfers.json"), ListSerializer(Transfer.serializer())) { emptyList() }

    /**
     * What is saved to disk: Vault transfers are left out, because their names and hashes are Vault
     * secrets (VAULT_FORMAT.md §7). They live in memory only and don't resume after a restart.
     */
    private fun saveable(list: List<Transfer>) = list.filter { it.vaultId.isEmpty() }
    private val lock = Mutex()
    private val running = mutableMapOf<String, Job>()
    private val _items = MutableStateFlow(
        store.read().map { if (it.active) it.copy(status = TransferStatus.Queued) else it },
    )
    override val items: StateFlow<List<Transfer>> = _items.asStateFlow()

    private val files get() = drive.files

    init {
        scope.launch { pump() }
    }

    // ---- Public actions ----

    /** Queues uploads of [paths] into [folderId]. Folders are uploaded with their structure (TRF-1). */
    override suspend fun upload(paths: List<File>, folderId: String, deleteSourcesAfter: Boolean) {
        for (f in paths) {
            if (f.isDirectory) uploadFolder(f, folderId, deleteSourcesAfter) else enqueueUpload(f, folderId, deleteSourcesAfter)
        }
        pump()
    }

    private suspend fun uploadFolder(dir: File, parentId: String, deleteAfter: Boolean) {
        val id = drive.createFolder(parentId, dir.name) ?: return
        dir.listFiles()?.sortedBy { it.name.lowercase() }?.forEach { child ->
            if (child.name.startsWith(".")) return@forEach
            if (child.isDirectory) uploadFolder(child, id, deleteAfter) else enqueueUpload(child, id, deleteAfter)
        }
    }

    private suspend fun enqueueUpload(f: File, folderId: String, deleteAfter: Boolean): Transfer {
        val t = Transfer(
            id = NodeIds.new(), kind = TransferKind.Upload, name = f.name, size = f.length(), chat = drive.state.value.uploadChat(folderId),
            createdAt = System.currentTimeMillis(), sourcePath = f.absolutePath, deleteSourceAfter = deleteAfter,
            folderId = folderId, nodeId = NodeIds.new(), mime = FileKinds.mimeFor(f.name),
            // Fixed now: whatever happens later (a lock, a restart), this file is only ever sent encrypted.
            vaultId = drive.state.value.vaultOf(folderId).orEmpty(),
        )
        edit { it + t }
        return t
    }

    /** Queues one file and returns its transfer, whose node id the file will have (folder backup). */
    suspend fun uploadOne(f: File, folderId: String, deleteAfter: Boolean = false): Transfer = enqueueUpload(f, folderId, deleteAfter).also { pump() }

    /** Queues a download of [node] (TRF-7). */
    override suspend fun download(node: Node, offline: Boolean) {
        if (node.folder) return
        edit {
            it + Transfer(
                id = NodeIds.new(), kind = TransferKind.Download, name = node.name, size = node.size,
                createdAt = System.currentTimeMillis(), nodeId = node.id, sha256 = node.sha256, mime = node.mime,
                parts = node.parts.sortedBy { p -> p.n }, offline = offline,
                vaultId = if (node.encrypted) drive.state.value.vaultOf(node.id).orEmpty() else "",
            )
        }
        pump()
    }

    override suspend fun pause(id: String) {
        stopRunning(id)
        update(id) { it.copy(status = TransferStatus.Paused) }
    }

    override suspend fun resume(id: String) {
        update(id) { if (it.status == TransferStatus.Paused || it.status == TransferStatus.Failed) it.copy(status = TransferStatus.Queued, error = null) else it }
        pump()
    }

    override suspend fun cancel(id: String) {
        stopRunning(id)
        update(id) { it.copy(status = TransferStatus.Cancelled, finishedAt = System.currentTimeMillis()) }
        File(workDir, "parts/$id").deleteRecursively()
    }

    /** Removes finished, failed and cancelled items from the list. */
    override suspend fun clearFinished() = edit { list -> list.filter { it.active || it.status == TransferStatus.Paused } }

    // ---- Scheduling ----

    private suspend fun pump() {
        lock.withLock {
            running.entries.removeAll { !it.value.isActive }
            val free = parallel - running.size
            if (free <= 0) return
            _items.value.filter { it.status == TransferStatus.Queued && it.id !in running }.take(free).forEach { t ->
                running[t.id] = scope.launch { run(t.id) }
            }
        }
    }

    private suspend fun stopRunning(id: String) {
        val job = lock.withLock { running.remove(id) }
        job?.cancel()
    }

    private suspend fun run(id: String) {
        val t = _items.value.firstOrNull { it.id == id } ?: return
        try {
            com.teragram.core.log.AppLog.info("transfer", "${t.kind} ${t.id} start, ${t.size} bytes${if (t.offline) ", offline" else ""}")
            when (t.kind) {
                TransferKind.Upload -> runUpload(t)
                TransferKind.Download -> runDownload(t)
            }
            com.teragram.core.log.AppLog.info("transfer", "${t.kind} ${t.id} done")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Error messages can hold the file name: log only what kind of failure it was.
            com.teragram.core.log.AppLog.warn("transfer", "${t.kind} ${t.id} failed: ${e.javaClass.simpleName}")
            val text = (e as? TransferError)?.text ?: UserText("core_transfer_failed", english = e.message ?: e.toString())
            update(id) { it.copy(status = TransferStatus.Failed, error = text.english, errorText = text) }
        } finally {
            withContext(NonCancellable) {
                lock.withLock { running.remove(id) }
                pump()
            }
        }
    }

    // ---- Upload ----

    private suspend fun runUpload(start: Transfer) {
        val plainSrc = File(start.sourcePath)
        if (!plainSrc.isFile) throw TransferError(UserText("core_file_gone", listOf(plainSrc.name), "The file is no longer there: ${plainSrc.name}"))
        val size = plainSrc.length()
        if (size == 0L) throw TransferError(UserText("core_empty_file", english = "Empty files can't be stored in Telegram."))
        var t = start
        // Into a Vault: encrypt first, then upload the ciphertext like any file (VAULT_FORMAT.md §4).
        // A destination we can't see may be inside a locked Vault: never fall back to a plain upload.
        val st = drive.state.value
        if (st[t.folderId] == null) throw TransferError(if (t.vaultId.isNotEmpty()) UserText("core_unlock_to_continue", english = "Unlock the Vault to continue this upload.") else UserText("core_destination_gone", english = "The destination folder isn't there any more."))
        if (st.vaultOf(t.folderId).orEmpty() != t.vaultId) throw TransferError(UserText("core_destination_moved", english = "The destination folder moved. Upload the file again."))
        val vaultId = t.vaultId.ifEmpty { null }
        var fileKey: ByteArray? = null
        var src = plainSrc
        if (vaultId != null) {
            fileKey = vaultFileKey(t, vaultId).also { (key, sealed) -> if (sealed != t.sealedKey || t.vaultId != vaultId) t = update(t.id) { it.copy(vaultId = vaultId, sealedKey = sealed) } }.first
            val cipher = File(workDir, "vault/${t.id}/${t.nodeId}.tgv")
            if (!cipher.isFile || cipher.length() != com.teragram.core.vault.RecordCipher.cipherLength(size) || t.sha256.isEmpty() || t.size != size) {
                // Fresh ciphertext has a fresh random prefix, so parts sent from an earlier one must never be
                // adopted: give the file a new id (the earlier parts stay unused in Telegram, nothing is lost).
                val freshId = if (t.parts.isNotEmpty() || cipher.exists()) NodeIds.new() else t.nodeId
                update(t.id) { it.copy(status = TransferStatus.Preparing, size = size, done = 0) }
                val sha = sha256(plainSrc) { read -> update(t.id) { it.copy(done = read / 2) } }
                // New ciphertext, new key: belt and braces next to the per-ciphertext record key (VAULT_FORMAT.md §4).
                com.teragram.core.vault.VaultCrypto.wipe(fileKey)
                fileKey = com.teragram.core.vault.VaultCrypto.randomKey()
                val resealed = drive.sealFileKey(vaultId, fileKey) ?: throw TransferError(UserText("core_unlock_to_upload", english = "Unlock the Vault to upload into it."))
                t = update(t.id) { it.copy(sealedKey = resealed) }
                val out = File(workDir, "vault/${t.id}/$freshId.tgv").apply { parentFile.deleteRecursively(); parentFile.mkdirs() }
                val k = fileKey
                withContext(Dispatchers.IO) { com.teragram.core.vault.RecordCipher.encryptFile(plainSrc, out, k, freshId) }
                val limit = files.maxFileSize() - TelegramFiles.MIB
                val cLen = out.length()
                val count = ((cLen + limit - 1) / limit).toInt()
                t = update(t.id) { it.copy(nodeId = freshId, sha256 = sha, size = size, partSize = if (count == 1) cLen else limit, partCount = count, parts = emptyList(), done = 0) }
                src = out
            } else src = cipher
        } else if (t.sha256.isEmpty() || t.size != size) {
            update(t.id) { it.copy(status = TransferStatus.Preparing, size = size, done = 0) }
            val sha = sha256(src) { read -> update(t.id) { it.copy(done = read) } }
            val limit = files.maxFileSize() - TelegramFiles.MIB
            val count = ((size + limit - 1) / limit).toInt()
            t = update(t.id) {
                it.copy(sha256 = sha, size = size, partSize = if (count == 1) size else limit, partCount = count, parts = emptyList(), done = 0)
            }
        }
        val srcLength = src.length()
        val storage = target(t)
        if (storage == 0L) throw TransferError(UserText("core_drive_not_set_up", english = "The Drive isn't set up yet."))
        update(t.id) { it.copy(status = TransferStatus.Running) }

        for (index in t.parts.size until t.partCount) {
            val n = index + 1
            val offset = index * t.partSize
            val length = minOf(t.partSize, srcLength - offset)
            val doneBefore = offset
            val adopted = findUploadedPart(storage, t.nodeId, n, t.partCount, length)
            val msgId = adopted ?: sendPart(t, src, n, offset, length, doneBefore)
            t = update(t.id) { it.copy(parts = it.parts + PartRef(storage, msgId, n, length), done = doneBefore + length) }
        }

        val ok = drive.submit(
            Op.CreateFile(
                id = t.nodeId, parent = t.folderId, name = t.name, size = t.size, mime = t.mime,
                sha256 = t.sha256, parts = t.parts, at = System.currentTimeMillis(),
                k = fileKey?.let { com.teragram.core.vault.VaultCrypto.b64(it) }.orEmpty(),
            ),
        )
        fileKey?.let { com.teragram.core.vault.VaultCrypto.wipe(it) }
        if (vaultId != null && !ok) throw TransferError(UserText("core_vault_locked_before_add", english = "Uploaded, but the Vault was locked before the file could be added. Unlock it and retry."))
        // Even when the op couldn't be sent yet, it is saved in the outbox and will sync later.
        if (t.deleteSourceAfter) plainSrc.delete()
        File(workDir, "parts/${t.id}").deleteRecursively()
        File(workDir, "vault/${t.id}").deleteRecursively()
        update(t.id) { it.copy(status = TransferStatus.Done, done = it.size, finishedAt = System.currentTimeMillis(), error = if (ok) null else "Saved; waiting to sync") }
    }

    /** The file key for a Vault upload: new, or reopened from the transfer record after a restart. */
    private fun vaultFileKey(t: Transfer, vaultId: String): Pair<ByteArray, String> {
        if (t.sealedKey.isNotEmpty() && t.vaultId == vaultId) {
            val key = drive.openFileKey(vaultId, t.sealedKey) ?: throw TransferError(UserText("core_unlock_to_continue", english = "Unlock the Vault to continue this upload."))
            return key to t.sealedKey
        }
        val key = com.teragram.core.vault.VaultCrypto.randomKey()
        val sealed = drive.sealFileKey(vaultId, key) ?: throw TransferError(UserText("core_unlock_to_upload", english = "Unlock the Vault to upload into it."))
        return key to sealed
    }

    /** After a restart, a part may already be in Telegram: adopt it instead of sending it again (TRF-5). */
    /** Where [t]'s parts go: the channel chosen when it was queued, else the Storage channel. */
    private fun target(t: Transfer): Long = if (t.chat != 0L) t.chat else drive.storageChatId

    private suspend fun findUploadedPart(storage: Long, nodeId: String, n: Int, count: Int, length: Long): Long? =
        files.search(storage, nodeId).firstOrNull { m ->
            val doc = m.content as? MessageDocument ?: return@firstOrNull false
            val tag = CaptionTag.parse(doc.caption.text)
            // The size must match too: a look-alike message must never stand in for the real part.
            tag != null && tag.fileId == nodeId && tag.part == n && tag.parts == count && m.sendingState == null &&
                doc.document.document.size.toLong() == length
        }?.id

    private suspend fun sendPart(t: Transfer, src: File, n: Int, offset: Long, length: Long, doneBefore: Long): Long {
        val partDir = File(workDir, "parts/${t.id}").apply { mkdirs() }
        val vault = t.vaultId.isNotEmpty()
        // Vault parts are named by node id only: the real name must not reach Telegram (VLT-2).
        val path = if (t.partCount == 1) src.absolutePath else {
            val part = File(partDir, if (vault) "${t.nodeId}.tgv.part$n" else "${t.name}.part$n")
            copyRange(src, part, offset, length)
            part.absolutePath
        }
        val kind = FileKinds.of(t.name, t.mime)
        val thumb = if (!vault && t.partCount == 1 && (kind == FileKind.Image || kind == FileKind.Video)) {
            runCatching { platform.thumbnail(src, kind, File(partDir, "thumb.jpg")) }.getOrNull()
        } else null
        val caption = if (vault) CaptionTag(t.nodeId, n, t.partCount, "", null).encode()
        else CaptionTag(t.nodeId, n, t.partCount, t.sha256.take(16), t.name).encode()
        val pending = files.sendDocument(target(t), path, caption, thumb)
            ?: throw TransferError(UserText("core_upload_refused", english = "Telegram didn't accept the upload."))
        val progress = scope.launch {
            files.states(pending.uploadFileId).collect { s ->
                if (vault) drive.touchVault() // an upload in progress counts as using the Vault
                update(t.id) { it.copy(done = doneBefore + s.uploadedSize.coerceAtMost(length)) }
            }
        }
        try {
            val failed = UserText("core_part_failed", listOf("$n"), "Upload of part $n failed. Retry to continue.")
            val id = files.awaitSent(pending.chatId, pending.tempMessageId) ?: throw TransferError(failed)
            // Look at the message itself before recording it, and before the source may be deleted (D-071).
            if (files.media(pending.chatId, id)?.isPart(t.nodeId, n, length) != true) {
                com.teragram.core.log.AppLog.warn("transfer", "Upload ${t.id}: part $n isn't in the message Telegram confirmed")
                throw TransferError(failed)
            }
            return id
        } catch (e: CancellationException) {
            withContext(NonCancellable) { files.cancelSend(pending.chatId, pending.tempMessageId) }
            throw e
        } finally {
            progress.cancel()
            if (t.partCount > 1) File(path).delete()
        }
    }

    // ---- Download ----

    private suspend fun runDownload(t: Transfer) {
        update(t.id) { it.copy(status = TransferStatus.Running, done = 0) }
        // A Vault file needs its key, which exists only while the Vault is unlocked.
        val node = drive.state.value[t.nodeId]
        val vaultKey = node?.takeIf { it.encrypted }?.let { drive.fileKey(it) ?: throw TransferError(UserText("core_unlock_to_download", listOf(t.name), "Unlock the Vault to download ${t.name}.")) }
        val storedLength = if (vaultKey != null) com.teragram.core.vault.RecordCipher.cipherLength(t.size) else t.size
        try {
            // Already kept offline here: copy from disk instead of Telegram, then the same checks (OFF-2).
            if (!t.offline) drive.offlineStore.fileFor(t.nodeId, storedLength)?.let { local ->
                val out = File(workDir, "downloads/${t.id}").apply { parentFile.mkdirs() }
                try {
                    withContext(Dispatchers.IO) {
                        if (vaultKey != null) local.inputStream().buffered(1 shl 20).use { i -> out.outputStream().use { o -> com.teragram.core.vault.RecordCipher.decrypt(i, o, vaultKey, t.nodeId) } }
                        else local.copyTo(out, overwrite = true)
                    }
                } catch (e: Exception) {
                    out.delete() // no partial plaintext left behind
                    throw TransferError(if (e is com.teragram.core.vault.VaultCrypto.VaultException) UserText("core_offline_damaged", english = "The offline copy is damaged. Remove offline copies and try again.") else UserText("core_offline_unreadable", english = "The offline copy couldn't be read."))
                }
                if (t.sha256.isNotEmpty() && sha256(out) {} != t.sha256) { out.delete(); throw TransferError(UserText("core_offline_mismatch", english = "The offline copy doesn't match the original. Remove offline copies and try again.")) }
                val where = try { platform.deliver(out, t.name, t.mime) } finally { out.delete() }
                update(t.id) { it.copy(status = TransferStatus.Done, done = t.size, deliveredTo = where, finishedAt = System.currentTimeMillis()) }
                return
            }
            downloadParts(t, vaultKey, storedLength)
        } finally {
            vaultKey?.let { com.teragram.core.vault.VaultCrypto.wipe(it) }
        }
    }

    private suspend fun downloadParts(t: Transfer, vaultKey: ByteArray?, storedLength: Long) {
        val paths = ArrayList<String>()
        val fileIds = ArrayList<Int>()
        var before = 0L
        for (part in t.parts) {
            if (files.pointsElsewhere(part)) throw TransferError(UserText("core_points_elsewhere", listOf(t.name), "${t.name} can't be downloaded: its record points to a different file in Telegram."))
            val media = files.media(part) ?: throw TransferError(UserText("core_part_missing", listOf("${part.n}", t.name), "Part ${part.n} of ${t.name} isn't available in Telegram."))
            fileIds += media.fileId
            files.startDownload(media.fileId)
            val progress = scope.launch {
                files.states(media.fileId).collect { s -> update(t.id) { it.copy(done = (before + s.downloadedPrefixSize.coerceAtMost(part.size)).coerceAtMost(t.size)) } }
            }
            try {
                val done = files.state(media.fileId)?.takeIf { it.complete }
                    ?: files.states(media.fileId).first { it.complete }
                if (done.path.isEmpty()) throw TransferError(UserText("core_download_unfinished", listOf(t.name), "Download of ${t.name} didn't finish."))
                paths += done.path
            } catch (e: CancellationException) {
                withContext(NonCancellable) { files.cancelDownload(media.fileId) }
                throw e
            } finally {
                progress.cancel()
            }
            before += part.size
        }
        val assembled = File(workDir, "downloads/${t.id}" + if (vaultKey != null) ".tgv" else "").apply { parentFile.mkdirs() }
        assembled.outputStream().use { o -> paths.forEach { p -> File(p).inputStream().use { it.copyTo(o, 1 shl 20) } } }
        if (assembled.length() != storedLength) { assembled.delete(); throw TransferError(UserText("core_wrong_size", english = "The downloaded file is the wrong size. Try again.")) }
        val where = if (vaultKey == null) {
            if (t.sha256.isNotEmpty() && sha256(assembled) {} != t.sha256) throw TransferError(UserText("core_mismatch", english = "The downloaded file doesn't match the original. Try again."))
            // Same checks either way: an offline copy is byte-for-byte the original too (RULES.md §2).
            if (t.offline) drive.offlineStore.adopt(t.nodeId, assembled).absolutePath else platform.deliver(assembled, t.name, t.mime)
        } else if (t.offline) {
            // A Vault file stays encrypted on disk; it is checked by decrypting into a hash, never to a file.
            val sha = java.security.MessageDigest.getInstance("SHA-256")
            withContext(Dispatchers.IO) {
                assembled.inputStream().buffered(1 shl 20).use { i ->
                    com.teragram.core.vault.RecordCipher.decrypt(i, java.security.DigestOutputStream(java.io.OutputStream.nullOutputStream(), sha), vaultKey, t.nodeId)
                }
            }
            if (t.sha256.isNotEmpty() && sha.digest().joinToString("") { "%02x".format(it) } != t.sha256) { assembled.delete(); throw TransferError(UserText("core_mismatch", english = "The downloaded file doesn't match the original. Try again.")) }
            drive.offlineStore.adopt(t.nodeId, assembled).absolutePath
        } else {
            val plain = File(workDir, "downloads/${t.id}")
            try {
                withContext(Dispatchers.IO) { assembled.inputStream().buffered(1 shl 20).use { i -> plain.outputStream().use { o -> com.teragram.core.vault.RecordCipher.decrypt(i, o, vaultKey, t.nodeId) } } }
            } catch (e: com.teragram.core.vault.VaultCrypto.VaultException) {
                plain.delete(); throw TransferError(UserText("core_vault_file_damaged", english = "This Vault file is damaged."))
            } catch (e: Throwable) {
                plain.delete(); throw e // cancelled or I/O failure: no partial plaintext left behind
            } finally {
                assembled.delete()
            }
            if (plain.length() != t.size || (t.sha256.isNotEmpty() && sha256(plain) {} != t.sha256)) { plain.delete(); throw TransferError(UserText("core_mismatch", english = "The downloaded file doesn't match the original. Try again.")) }
            // Decrypted bytes go only to the user's destination; if handing over fails, they're removed here.
            try { platform.deliver(plain, t.name, t.mime) } finally { plain.delete() }
        }
        assembled.delete()
        fileIds.forEach { runCatching { files.deleteCached(it) } }
        update(t.id) { it.copy(status = TransferStatus.Done, done = t.size, deliveredTo = where, finishedAt = System.currentTimeMillis()) }
    }

    // ---- State ----

    private suspend fun edit(change: (List<Transfer>) -> List<Transfer>) {
        lock.withLock {
            _items.value = change(_items.value)
            store.write(saveable(_items.value))
        }
    }

    private suspend fun update(id: String, change: (Transfer) -> Transfer): Transfer {
        var result: Transfer? = null
        lock.withLock {
            _items.value = _items.value.map { if (it.id == id) change(it).also { n -> result = n } else it }
            store.write(saveable(_items.value))
        }
        return result ?: throw CancellationException("Transfer removed")
    }

    class TransferError(val text: UserText) : Exception(text.english)

    companion object {
        suspend fun sha256(file: File, onProgress: suspend (Long) -> Unit): String {
            val md = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(1 shl 20)
            var read = 0L
            var lastReport = 0L
            FileInputStream(file).use { input ->
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    md.update(buf, 0, n)
                    read += n
                    if (read - lastReport > 32L shl 20) { onProgress(read); lastReport = read }
                }
            }
            return md.digest().joinToString("") { "%02x".format(it) }
        }

        fun copyRange(src: File, dst: File, offset: Long, length: Long) {
            dst.parentFile?.mkdirs()
            dst.writeOwnerOnly(ByteArray(0))
            RandomAccessFile(src, "r").use { input ->
                input.seek(offset)
                dst.outputStream().use { out ->
                    val buf = ByteArray(1 shl 20)
                    var left = length
                    while (left > 0) {
                        val n = input.read(buf, 0, minOf(buf.size.toLong(), left).toInt())
                        if (n < 0) break
                        out.write(buf, 0, n)
                        left -= n
                    }
                }
            }
        }
    }
}

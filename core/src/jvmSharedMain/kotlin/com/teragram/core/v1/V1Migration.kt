package com.teragram.core.v1

import com.teragram.core.drive.DriveService
import com.teragram.core.log.AppLog
import com.teragram.core.store.JsonStore
import com.teragram.core.telegram.restrictToOwner
import com.teragram.core.transfer.TransferQueue
import com.teragram.core.transfer.TransferStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.builtins.serializer
import java.io.File

/** What a v1 decryption run did (IMP-4). */
@Serializable
data class V1DecryptResult(val decrypted: Int, val wrongPassphrase: Int, val failed: Int, val alreadyDone: Int)

/**
 * Brings Teragram v1's encrypted files across (IMP-4): each TDENC2 file is downloaded, decrypted
 * with the v1 passphrase, checked against its own digest, and uploaded again as a normal file
 * into "Teragram v1/<folder>". One file at a time, end to end: a file counts as done only once its
 * upload has finished, and its decrypted copy is removed whatever happens. The v1 originals are
 * never changed or deleted (RULES.md §2).
 */
class V1Migration(private val drive: DriveService, private val transfers: TransferQueue, accountDir: File) {
    private val dir = File(accountDir, "v1-decrypt").restrictToOwner()
    private val doneStore = JsonStore(File(dir, "done.json"), SetSerializer(String.serializer())) { emptySet() }

    suspend fun run(passphrase: CharArray, onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }): V1DecryptResult {
        sweepLeftovers()
        val all = drive.v1EncryptedFiles()
        var done = doneStore.read()
        var ok = 0
        var wrong = 0
        var failed = 0
        var skipped = 0
        all.forEachIndexed { index, (folderId, media) ->
            currentCoroutineContext().ensureActive()
            onProgress(index, all.size)
            // Message ids repeat across v1's folders (each is its own channel): key by both.
            val key = "${media.chatId}:${media.messageId}"
            if (key in done) { skipped++; return@forEachIndexed }
            val path = drive.files.downloadSmall(media.fileId)
            if (path == null) { failed++; return@forEachIndexed }
            val work = File(dir, "${media.chatId}_${media.messageId}".replace('-', 'n')).apply { deleteRecursively(); mkdirs() }
            try {
                val outcome = withContext(Dispatchers.IO) { decryptOne(File(path), work, media.name, passphrase) }
                runCatching { drive.files.deleteCached(media.fileId) }
                when (outcome) {
                    is Outcome.Ok -> {
                        val queued = transfers.uploadOne(outcome.file, folderId)
                        val end = transfers.items.first { list ->
                            list.firstOrNull { it.id == queued.id }?.status.let { it == null || it == TransferStatus.Done || it == TransferStatus.Failed || it == TransferStatus.Cancelled }
                        }.firstOrNull { it.id == queued.id }?.status
                        if (end == TransferStatus.Done) {
                            done = done + key
                            doneStore.write(done)
                            ok++
                        } else failed++
                    }
                    Outcome.WrongPassphrase -> wrong++
                    Outcome.Damaged -> failed++
                }
            } finally {
                // The decrypted copy never outlives its run, uploaded or not.
                work.deleteRecursively()
            }
        }
        onProgress(all.size, all.size)
        AppLog.info("v1", "decrypt run: $ok decrypted, $wrong wrong passphrase, $failed failed, $skipped already done")
        return V1DecryptResult(ok, wrong, failed, skipped)
    }

    /** Decrypted copies left by a run that was killed: removed unless a transfer still reads one. */
    private fun sweepLeftovers() {
        val inUse = transfers.items.value.filter { it.active || it.status == TransferStatus.Paused }.map { it.sourcePath }
        dir.listFiles()?.filter { it.isDirectory }?.forEach { d -> if (inUse.none { it.startsWith(d.absolutePath) }) d.deleteRecursively() }
    }

    private sealed interface Outcome {
        class Ok(val file: File) : Outcome
        data object WrongPassphrase : Outcome
        data object Damaged : Outcome
    }

    private fun decryptOne(envelope: File, work: File, fallbackName: String, passphrase: CharArray): Outcome {
        var dek: ByteArray? = null
        var out: File? = null
        return try {
            envelope.inputStream().buffered(1 shl 20).use { input ->
                val h = Tdenc2.readHeader(input)
                if (h.envelopeLength != envelope.length()) return Outcome.Damaged
                dek = Tdenc2.unlockWithPassphrase(h, passphrase) ?: return Outcome.WrongPassphrase
                val name = safeName(Tdenc2.metadata(h, dek!!)?.originalName?.takeIf { it.isNotBlank() } ?: fallbackName.removeSuffix(".tdenc"))
                out = File(work, name)
                out!!.outputStream().buffered(1 shl 20).use { o -> Tdenc2.decryptBody(h, dek!!, input, o) }
                Outcome.Ok(out!!)
            }
        } catch (e: Throwable) {
            // Out of memory on a hostile key slot counts as unreadable, not as a crash of the whole run.
            if (e is VirtualMachineError && e !is OutOfMemoryError) throw e
            out?.delete() // no partial plaintext left behind
            AppLog.warn("v1", "decrypt failed: ${e.javaClass.simpleName}")
            Outcome.Damaged
        } finally {
            dek?.fill(0)
        }
    }

    companion object {
        private val reserved = Regex("^(con|prn|aux|nul|com[0-9]|lpt[0-9])(\\..*)?$", RegexOption.IGNORE_CASE)

        /**
         * A name from v1's (decrypted, but still v1-supplied) metadata, made safe as a file name on
         * every platform: no separators or control or bidi characters, no Windows device names,
         * at most 150 bytes of UTF-8 without splitting a character.
         */
        fun safeName(raw: String): String {
            var s = raw.replace(Regex("""[\\/:*?"<>|\u0000-\u001f\u007f‎‏‪-‮⁦-⁩]"""), "_").trim().trimStart('.').trimEnd('.', ' ')
            if (s.all { it == '_' || it == '.' || it == ' ' }) return "Recovered file" // nothing left of the name
            if (reserved.matches(s)) s = "_$s"
            val sb = StringBuilder()
            var bytes = 0
            var i = 0
            while (i < s.length) {
                val cp = s.codePointAt(i)
                val n = String(Character.toChars(cp)).toByteArray(Charsets.UTF_8).size
                if (bytes + n > 150) break
                sb.appendCodePoint(cp); bytes += n; i += Character.charCount(cp)
            }
            return sb.toString().ifEmpty { "Recovered file" }
        }
    }
}

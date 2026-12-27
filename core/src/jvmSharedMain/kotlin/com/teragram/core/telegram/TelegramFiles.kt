package com.teragram.core.telegram

import com.teragram.core.drive.CaptionTag
import com.teragram.core.drive.PartRef
import com.teragram.core.stream.FileState
import dev.g000sha256.tdl.TdlResult
import dev.g000sha256.tdl.dto.Document
import dev.g000sha256.tdl.dto.File
import dev.g000sha256.tdl.dto.FormattedText
import dev.g000sha256.tdl.dto.InputDocument
import dev.g000sha256.tdl.dto.InputFileLocal
import dev.g000sha256.tdl.dto.InputMessageDocument
import dev.g000sha256.tdl.dto.InputThumbnail
import dev.g000sha256.tdl.dto.Message
import dev.g000sha256.tdl.dto.MessageAudio
import dev.g000sha256.tdl.dto.MessageDocument
import dev.g000sha256.tdl.dto.MessagePhoto
import dev.g000sha256.tdl.dto.MessageVideo
import dev.g000sha256.tdl.dto.SearchMessagesFilter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/** The file inside a message, as Teragram needs it. */
data class MessageMedia(
    val chatId: Long,
    val messageId: Long,
    val fileId: Int,
    val size: Long,
    val name: String,
    val mime: String,
    val date: Long,
    val width: Int = 0,
    val height: Int = 0,
    val durationSec: Int = 0,
    /** A tiny blurry JPEG Telegram sends inline (instant placeholder). */
    val miniThumbnail: ByteArray? = null,
    /** A real thumbnail file to download, when there is one. */
    val thumbnailFileId: Int? = null,
    val caption: String = "",
) {
    /** Whether this is part [n] of [nodeId], [length] bytes long, going by Teragram's own caption. */
    fun isPart(nodeId: String, n: Int, length: Long): Boolean =
        CaptionTag.parse(caption)?.let { it.fileId == nodeId && it.part == n } == true && size == length

    /** A Teragram message whose size isn't [part]'s: the record points at another file's message (D-071). */
    fun contradicts(part: PartRef): Boolean = size != part.size && CaptionTag.parse(caption) != null
}

/** A document message on its way: the temporary message and the file being uploaded. */
data class PendingSend(val chatId: Long, val tempMessageId: Long, val uploadFileId: Int)

/**
 * Telegram file operations for the Drive: resolve stored parts to TDLib files, upload documents
 * into the Storage channel, download, thumbnails, cache limits. One instance per signed-in client.
 */
class TelegramFiles(private val session: TelegramSession, scope: CoroutineScope) {
    private val td get() = session.td
    private val fileIds = ConcurrentHashMap<Pair<Long, Long>, MessageMedia>()

    // Recorded from the moment this object exists, because a confirmation can arrive before sendMessage returns.
    private val outcomes = SendOutcomes()

    init {
        val client = td
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            merge(
                client.messageSendSucceededUpdates.let { f -> kotlinx.coroutines.flow.flow { f.collect { emit(Triple(it.message.chatId, it.oldMessageId, it.message.id)) } } },
                client.messageSendFailedUpdates.let { f -> kotlinx.coroutines.flow.flow { f.collect { emit(Triple(it.message.chatId, it.oldMessageId, null)) } } },
            ).collect { (chat, old, real) -> outcomes.record(chat, old, real) }
        }
    }

    suspend fun isPremium(): Boolean = (td.getMe() as? TdlResult.Success)?.result?.isPremium == true

    /** Telegram's per-file upload limit for this account (TRF-2): 2000 MiB, or 4000 MiB with Premium. */
    suspend fun maxFileSize(): Long = if (isPremium()) 4000L * MIB else 2000L * MIB

    /** The Saved Messages chat id. */
    suspend fun savedMessagesChatId(): Long? {
        val me = (td.getMe() as? TdlResult.Success)?.result ?: return null
        return (td.createPrivateChat(userId = me.id, force = false) as? TdlResult.Success)?.result?.id
    }

    suspend fun media(chatId: Long, messageId: Long): MessageMedia? {
        fileIds[chatId to messageId]?.let { return it }
        val m = (td.getMessage(chatId = chatId, messageId = messageId) as? TdlResult.Success)?.result ?: return null
        return mediaOf(m)?.also { fileIds[chatId to messageId] = it }
    }

    /** The file behind [part], or null when it is gone or the message holds another file (see [pointsElsewhere]). */
    suspend fun media(part: PartRef): MessageMedia? = media(part.chat, part.msg)?.takeUnless { it.contradicts(part) }

    /** Whether [part]'s message exists but belongs to another file (D-071). */
    suspend fun pointsElsewhere(part: PartRef): Boolean = media(part.chat, part.msg)?.contradicts(part) == true

    fun mediaOf(m: Message): MessageMedia? {
        val date = m.date * 1000L
        return when (val c = m.content) {
            is MessageDocument -> c.document.let { d -> doc(m, d, date, c.caption) }
            is MessageVideo -> c.video.let { v ->
                MessageMedia(
                    m.chatId, m.id, v.video.id, sizeOf(v.video), v.fileName.ifBlank { "Video ${m.id}.mp4" }, v.mimeType.ifBlank { "video/mp4" },
                    date, v.width, v.height, v.duration, v.minithumbnail?.data, v.thumbnail?.file?.id, c.caption.text,
                )
            }
            is MessageAudio -> c.audio.let { a ->
                MessageMedia(m.chatId, m.id, a.audio.id, sizeOf(a.audio), a.fileName.ifBlank { "Audio ${m.id}.mp3" }, a.mimeType, date, durationSec = a.duration, caption = c.caption.text)
            }
            is MessagePhoto -> c.photo.sizes.maxByOrNull { it.width * it.height }?.let { p ->
                MessageMedia(
                    m.chatId, m.id, p.photo.id, sizeOf(p.photo), "Photo ${m.id}.jpg", "image/jpeg", date, p.width, p.height,
                    miniThumbnail = c.photo.minithumbnail?.data,
                    thumbnailFileId = c.photo.sizes.filter { it.width >= 160 }.minByOrNull { it.width }?.photo?.id,
                    caption = c.caption.text,
                )
            }
            else -> null
        }
    }

    private fun doc(m: Message, d: Document, date: Long, caption: FormattedText) = MessageMedia(
        m.chatId, m.id, d.document.id, sizeOf(d.document), d.fileName.ifBlank { "File ${m.id}" }, d.mimeType, date,
        d.thumbnail?.width ?: 0, d.thumbnail?.height ?: 0, 0, d.minithumbnail?.data, d.thumbnail?.file?.id, caption.text,
    )

    private fun sizeOf(f: File) = if (f.size > 0) f.size else f.expectedSize

    /** Downloads a small file (a thumbnail) completely and returns its local path. */
    suspend fun downloadSmall(fileId: Int): String? {
        val r = td.downloadFile(fileId = fileId, priority = 8, offset = 0, limit = 0, synchronous = true)
        val f = (r as? TdlResult.Success)?.result ?: return null
        return f.local.path.takeIf { f.local.isDownloadingCompleted && it.isNotEmpty() }
    }

    /** Starts (or resumes) a full download; progress arrives through [states]. */
    suspend fun startDownload(fileId: Int, priority: Int = 1): FileState? {
        td.downloadFile(fileId = fileId, priority = priority, offset = 0, limit = 0, synchronous = false)
        return session.fileState(fileId)
    }

    suspend fun cancelDownload(fileId: Int) {
        td.cancelDownloadFile(fileId = fileId, onlyIfPending = false)
    }

    /** Removes TDLib's cached copy of a file (it stays in Telegram). */
    suspend fun deleteCached(fileId: Int) {
        td.deleteFile(fileId = fileId)
    }

    fun states(fileId: Int): Flow<FileState> = session.fileStates(fileId)

    suspend fun state(fileId: Int): FileState? = session.fileState(fileId)

    /**
     * Sends [path] as a document (never re-encoded, D-006) with [caption]. Returns the temporary
     * message and the uploading file, or null if Telegram refused it at once.
     */
    suspend fun sendDocument(chatId: Long, path: String, caption: String, thumbnail: Thumb? = null): PendingSend? {
        val r = td.sendMessage(
            chatId = chatId, topicId = null, replyTo = null, options = null, replyMarkup = null,
            inputMessageContent = InputMessageDocument(
                document = InputDocument(
                    document = InputFileLocal(path = path),
                    thumbnail = thumbnail?.let { InputThumbnail(thumbnail = InputFileLocal(it.path), width = it.width, height = it.height) },
                    disableContentTypeDetection = true,
                ),
                caption = FormattedText(text = caption, entities = emptyArray()),
            ),
        )
        val m = (r as? TdlResult.Success)?.result ?: return null
        val fileId = (m.content as? MessageDocument)?.document?.document?.id ?: return null
        if (m.sendingState == null) outcomes.record(chatId, m.id, m.id)
        return PendingSend(chatId, m.id, fileId)
    }

    /** Waits until a send finishes: the real message id, or null if it failed or timed out. */
    suspend fun awaitSent(chatId: Long, tempMessageId: Long, timeoutMs: Long = 6 * 60 * 60 * 1000L): Long? =
        outcomes.await(chatId, tempMessageId, timeoutMs)

    /** Cancels a send in progress (deleting the pending message stops its upload). */
    suspend fun cancelSend(chatId: Long, tempMessageId: Long) {
        td.deleteMessages(chatId = chatId, messageIds = longArrayOf(tempMessageId), revoke = true)
        outcomes.forget(chatId, tempMessageId)
    }

    /**
     * A chat's whole history, oldest first, or null if any page failed. TDLib may answer with fewer
     * messages than asked (often one, or only what it has cached), so it pages until a call comes back empty.
     */
    suspend fun history(chatId: Long, maxPages: Int = 2_000): List<Message>? {
        val out = ArrayList<Message>()
        var from = 0L
        repeat(maxPages) {
            val page = (td.getChatHistory(chatId = chatId, fromMessageId = from, offset = 0, limit = 100, onlyLocal = false) as? TdlResult.Success)
                ?.result?.messages?.filterNotNull() ?: return null
            val older = if (from == 0L) page else page.filter { it.id < from }
            if (older.isEmpty()) return out.sortedBy { it.id }
            out += older
            from = older.minOf { it.id }
        }
        return null
    }

    /**
     * Forwards [messageIds] from [fromChat] to [toChat] (the same files, never re-encoded), 100 at a
     * time, and waits for each to land. Returns false if any message wasn't forwarded.
     */
    suspend fun forward(toChat: Long, fromChat: Long, messageIds: List<Long>, onBatch: suspend (List<Long>) -> Unit = {}): Boolean {
        for (batch in messageIds.chunked(100)) {
            val r = td.forwardMessages(
                chatId = toChat, topicId = null, fromChatId = fromChat, messageIds = batch.toLongArray(),
                options = null, sendCopy = false, removeCaption = false,
            )
            val sent = (r as? TdlResult.Success)?.result?.messages ?: return false
            if (sent.size != batch.size || sent.any { it == null }) return false
            for (m in sent.filterNotNull()) {
                if (m.sendingState == null) continue
                awaitSent(toChat, m.id, timeoutMs = 30 * 60_000L) ?: return false
            }
            onBatch(batch)
        }
        return true
    }

    /** Deletes messages for good (used only by explicit user actions: Delete forever, RULES.md §2). */
    suspend fun deleteMessages(chatId: Long, messageIds: List<Long>): Boolean {
        if (messageIds.isEmpty()) return true
        return messageIds.chunked(100).all { batch ->
            td.deleteMessages(chatId = chatId, messageIds = batch.toLongArray(), revoke = true) is TdlResult.Success
        }
    }

    /** Telegram's own notices (channel created, title changed, a pin) rather than something someone posted. */
    fun isService(m: Message): Boolean = m.content.let {
        it is dev.g000sha256.tdl.dto.MessageSupergroupChatCreate || it is dev.g000sha256.tdl.dto.MessageChatChangeTitle ||
            it is dev.g000sha256.tdl.dto.MessageChatChangePhoto || it is dev.g000sha256.tdl.dto.MessageChatDeletePhoto ||
            it is dev.g000sha256.tdl.dto.MessagePinMessage
    }

    /** Messages in [chatId] whose text or caption contains [query] (finds parts by their #tgr1 tag). */
    suspend fun search(chatId: Long, query: String, filter: SearchMessagesFilter? = null, limit: Int = 100): List<Message> {
        val r = td.searchChatMessages(chatId = chatId, topicId = null, query = query, senderId = null, fromMessageId = 0, offset = 0, limit = limit, filter = filter)
        return (r as? TdlResult.Success)?.result?.messages?.toList().orEmpty()
    }

    /**
     * Every message in [chatId] matching [filter], newest first, paging through the history.
     * With [after], paging stops at messages at or below that ID (only newer ones are wanted).
     */
    suspend fun searchAll(chatId: Long, filter: SearchMessagesFilter, max: Int = 100_000, after: Long = 0): List<Message> {
        val out = ArrayList<Message>()
        var from = 0L
        while (out.size < max) {
            val r = td.searchChatMessages(chatId = chatId, topicId = null, query = "", senderId = null, fromMessageId = from, offset = 0, limit = 100, filter = filter)
            val page = (r as? TdlResult.Success)?.result ?: break
            if (page.messages.isEmpty()) break
            out += page.messages
            if (after > 0 && page.messages.minOf { it.id } <= after) break
            if (page.nextFromMessageId == 0L || page.nextFromMessageId == from) break
            from = page.nextFromMessageId
        }
        return out
    }

    /** Keeps Telegram's file cache under [limitBytes] by removing the least recently used files (OFF-1). */
    suspend fun trimCache(limitBytes: Long) {
        td.optimizeStorage(
            size = limitBytes, ttl = -1, count = -1, immunityDelay = 60, fileTypes = emptyArray(),
            chatIds = LongArray(0), excludeChatIds = LongArray(0), returnDeletedFileStatistics = false, chatLimit = 0,
        )
    }

    suspend fun cacheSize(): Long = (td.getStorageStatisticsFast() as? TdlResult.Success)?.result?.filesSize ?: 0

    /** A JPEG thumbnail for an upload (≤ 320 px), made by the platform. */
    data class Thumb(val path: String, val width: Int, val height: Int)

    companion object {
        const val MIB = 1024L * 1024
    }
}

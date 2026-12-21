package com.teragram.core.telegram

import com.teragram.core.drive.IndexChannel
import com.teragram.core.drive.IndexMessage
import dev.g000sha256.tdl.TdlResult
import dev.g000sha256.tdl.dto.ChatListMain
import dev.g000sha256.tdl.dto.ChatMemberStatusCreator
import dev.g000sha256.tdl.dto.ChatTypeSupergroup
import dev.g000sha256.tdl.dto.FormattedText
import dev.g000sha256.tdl.dto.InputMessageText
import dev.g000sha256.tdl.dto.Message
import dev.g000sha256.tdl.dto.MessageText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** The private channels Teragram keeps in the user's account (ARCHITECTURE.md §4.1, D-040). */
enum class DriveChannelKind(val title: String, val marker: String) {
    Storage("Teragram Storage", "teragram:storage:v1"),
    Index("Teragram Index", "teragram:index:v1"),
    /** The Media library's own channel, made at setup (D-040). */
    Movies("Movies ${ChannelNames.SUFFIX}", "teragram:movies:v1"),
    /** Where a deleted folder's channel goes before the channel itself is deleted (D-042). */
    Bin("Teragram Recycle Bin", "teragram:bin:v1"),
}

/** A channel the user could show as a folder (D-040). */
data class ChannelInfo(val chatId: Long, val title: String, val members: Int, val creator: Boolean, val v1: Boolean = false)

/** How Teragram names the channels it makes for folders: "Name [TG]" (D-040). */
object ChannelNames {
    const val SUFFIX = "[TG]"
    const val FOLDER_MARKER = "teragram:folder:v1"
    /** Telegram allows 128 characters in a title. */
    private const val MAX_TITLE = 128

    fun title(folderName: String): String =
        "${folderName.trim().take(MAX_TITLE - SUFFIX.length - 1).trim()} $SUFFIX"

    /** The folder name for a channel title: "Movies [TG]" → "Movies", and v1's "Films [TD]" → "Films". */
    fun folderName(title: String): String =
        title.replace(Regex("""\s*\[t[gd]]\s*""", RegexOption.IGNORE_CASE), " ").trim().ifEmpty { title.trim() }.ifEmpty { "Channel" }
}

/**
 * Finds Teragram's channels in the user's account, or creates them.
 *
 * A channel counts only if the user created it and its description is exactly the marker,
 * so a channel someone else made with the same name is never used.
 */
class DriveChannels(private val session: TelegramSession) {

    /** The chat ID of [kind]'s channel, creating the channel if [create] and none exists. */
    suspend fun find(kind: DriveChannelKind, create: Boolean): Long? {
        val td = session.td
        candidates(kind.title).firstOrNull { isOurs(it, kind) }?.let { return it }
        // Not found by title (renamed?): check every channel in the main list.
        td.loadChats(chatList = ChatListMain(), limit = 500)
        val all = (td.getChats(chatList = ChatListMain(), limit = 1000) as? TdlResult.Success)?.result?.chatIds ?: LongArray(0)
        all.firstOrNull { isOurs(it, kind) }?.let { return it }
        if (!create) return null
        val r = td.createNewSupergroupChat(
            title = kind.title, isForum = false, isChannel = true, description = kind.marker,
            location = null, messageAutoDeleteTime = 0, forImport = false,
        )
        return (r as? TdlResult.Success)?.result?.id
    }

    /**
     * Teragram v1 / Telegram-Drive folders in this account (IMP-1): channels the user created whose
     * title carries "[TD]" or whose description is "[telegram-drive-folder]". Returns chat id and
     * the folder name without the marker.
     */
    suspend fun findV1Folders(): List<Pair<Long, String>> {
        val td = session.td
        td.loadChats(chatList = ChatListMain(), limit = 1000)
        val ids = (td.getChats(chatList = ChatListMain(), limit = 2000) as? TdlResult.Success)?.result?.chatIds ?: return emptyList()
        val out = ArrayList<Pair<Long, String>>()
        for (id in ids) {
            val chat = (td.getChat(chatId = id) as? TdlResult.Success)?.result ?: continue
            val type = chat.type as? ChatTypeSupergroup ?: continue
            val titled = chat.title.contains("[td]", ignoreCase = true)
            if (!titled && !type.isChannel) continue
            val group = (td.getSupergroup(supergroupId = type.supergroupId) as? TdlResult.Success)?.result ?: continue
            if (group.status !is ChatMemberStatusCreator) continue
            val marked = titled || ((td.getSupergroupFullInfo(supergroupId = type.supergroupId) as? TdlResult.Success)?.result
                ?.description?.contains("[telegram-drive-folder]") == true)
            if (!marked) continue
            if (DriveChannelKind.entries.any { chat.title == it.title }) continue
            out += id to chat.title.replace(Regex("""\s*\[td]\s*""", RegexOption.IGNORE_CASE), " ").trim().ifEmpty { "Folder" }
        }
        return out
    }

    /** Makes a "Name [TG]" channel for a new folder; null if Telegram refused (limits, offline). */
    suspend fun createFolderChannel(folderName: String): Long? {
        val r = session.td.createNewSupergroupChat(
            title = ChannelNames.title(folderName), isForum = false, isChannel = true,
            description = ChannelNames.FOLDER_MARKER, location = null, messageAutoDeleteTime = 0, forImport = false,
        )
        if (r !is TdlResult.Success) com.teragram.core.log.AppLog.info("drive", "folder channel not created: ${(r as? TdlResult.Failure)?.code}")
        return (r as? TdlResult.Success)?.result?.id
    }

    /** True when the user created [chatId] and Teragram made it (folder or Movies marker). */
    suspend fun isTeragramFolder(chatId: Long): Boolean =
        isMarked(chatId, ChannelNames.FOLDER_MARKER) || isMarked(chatId, DriveChannelKind.Movies.marker)

    /** True when the user created channel [chatId] (only then may Teragram post to it or delete in it). */
    suspend fun isCreator(chatId: Long): Boolean {
        val td = session.td
        val chat = (td.getChat(chatId = chatId) as? TdlResult.Success)?.result ?: return false
        val type = chat.type as? ChatTypeSupergroup ?: return false
        if (!type.isChannel) return false
        val group = (td.getSupergroup(supergroupId = type.supergroupId) as? TdlResult.Success)?.result ?: return false
        return group.status is ChatMemberStatusCreator
    }

    /**
     * Whether uploads into a folder bound to [chatId] may be sent there: only a channel the user
     * created that is a Teragram folder channel or private. A public channel would broadcast every
     * upload to its subscribers, so those stay read-only and uploads go to the Storage channel.
     */
    suspend fun canPost(chatId: Long): Boolean {
        if (isTeragramFolder(chatId)) return true
        val td = session.td
        val chat = (td.getChat(chatId = chatId) as? TdlResult.Success)?.result ?: return false
        val type = chat.type as? ChatTypeSupergroup ?: return false
        if (!type.isChannel) return false
        val group = (td.getSupergroup(supergroupId = type.supergroupId) as? TdlResult.Success)?.result ?: return false
        return group.status is ChatMemberStatusCreator && group.usernames?.activeUsernames.isNullOrEmpty()
    }

    /** Deletes a channel Teragram made for a folder; only after its posts are safe in the Recycle Bin (D-042). */
    suspend fun deleteFolderChannel(chatId: Long): Boolean =
        isTeragramFolder(chatId) && session.td.deleteChat(chatId = chatId) is TdlResult.Success

    /** Renames a channel Teragram made, to follow its folder. Other channels are left alone. */
    suspend fun renameFolderChannel(chatId: Long, folderName: String) {
        if (!isTeragramFolder(chatId)) return
        session.td.setChatTitle(chatId = chatId, title = ChannelNames.title(folderName))
    }

    /** A channel's title, or null if it can't be read. */
    suspend fun title(chatId: Long): String? = (session.td.getChat(chatId = chatId) as? TdlResult.Success)?.result?.title

    /**
     * Channels in the main chat list that could become folders: every broadcast channel the user
     * is in, except Teragram's own Storage and Index channels.
     */
    suspend fun linkable(): List<ChannelInfo> {
        val td = session.td
        td.loadChats(chatList = ChatListMain(), limit = 1000)
        val ids = (td.getChats(chatList = ChatListMain(), limit = 2000) as? TdlResult.Success)?.result?.chatIds ?: return emptyList()
        val out = ArrayList<ChannelInfo>()
        for (id in ids) {
            val chat = (td.getChat(chatId = id) as? TdlResult.Success)?.result ?: continue
            val type = chat.type as? ChatTypeSupergroup ?: continue
            if (!type.isChannel) continue
            if (chat.title == DriveChannelKind.Storage.title || chat.title == DriveChannelKind.Index.title || chat.title == DriveChannelKind.Bin.title) {
                if (isMarked(id, DriveChannelKind.Storage.marker) || isMarked(id, DriveChannelKind.Index.marker) || isMarked(id, DriveChannelKind.Bin.marker)) continue
            }
            val group = (td.getSupergroup(supergroupId = type.supergroupId) as? TdlResult.Success)?.result ?: continue
            val creator = group.status is ChatMemberStatusCreator
            // Teragram v1 / Telegram-Drive folders: "[TD]" in the title, or v1's description marker.
            val v1 = chat.title.contains("[td]", ignoreCase = true) || (creator &&
                (td.getSupergroupFullInfo(supergroupId = type.supergroupId) as? TdlResult.Success)?.result?.description?.contains("[telegram-drive-folder]") == true)
            out += ChannelInfo(id, chat.title, group.memberCount, creator, v1)
        }
        return out
    }

    private suspend fun candidates(title: String): List<Long> =
        (session.td.searchChats(query = title, typeFilter = null, limit = 20) as? TdlResult.Success)?.result?.chatIds?.toList().orEmpty()

    private suspend fun isOurs(chatId: Long, kind: DriveChannelKind): Boolean = isMarked(chatId, kind.marker)

    /** True when the user created channel [chatId] and its description is exactly [marker]. */
    private suspend fun isMarked(chatId: Long, marker: String): Boolean {
        val td = session.td
        val chat = (td.getChat(chatId = chatId) as? TdlResult.Success)?.result ?: return false
        val type = chat.type as? ChatTypeSupergroup ?: return false
        if (!type.isChannel) return false
        val group = (td.getSupergroup(supergroupId = type.supergroupId) as? TdlResult.Success)?.result ?: return false
        if (group.status !is ChatMemberStatusCreator) return false
        val info = (td.getSupergroupFullInfo(supergroupId = type.supergroupId) as? TdlResult.Success)?.result ?: return false
        return info.description.trim() == marker
    }
}

/** The Index channel over TDLib: ops are plain text messages (DriveSync, ARCHITECTURE.md §4.3). */
class TdIndexChannel(
    private val session: TelegramSession,
    private val chatId: Long,
    private val scope: CoroutineScope,
) : IndexChannel {

    override suspend fun send(text: String): Long? {
        val td = session.td
        // Every confirmation for this chat, by temporary ID. Recorded from before the send, because
        // the confirmation can arrive before sendMessage returns the temporary ID.
        val outcomes = java.util.concurrent.ConcurrentHashMap<Long, Long>() // temp id -> real id (0 = failed)
        val changed = kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)
        val watch = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            merge(
                td.messageSendSucceededUpdates.mapNotNull { u -> (u.oldMessageId to u.message.id).takeIf { u.message.chatId == chatId } },
                td.messageSendFailedUpdates.mapNotNull { u -> (u.oldMessageId to 0L).takeIf { u.message.chatId == chatId } },
            ).collect { (old, real) ->
                outcomes[old] = real
                changed.trySend(Unit)
            }
        }
        try {
            val r = td.sendMessage(
                chatId = chatId, topicId = null, replyTo = null, options = null, replyMarkup = null,
                inputMessageContent = InputMessageText(
                    text = FormattedText(text = text, entities = emptyArray()),
                    linkPreviewOptions = null,
                    clearDraft = false,
                ),
            )
            val temp = (r as? TdlResult.Success)?.result ?: return null
            if (temp.sendingState == null) return temp.id // already confirmed
            return withTimeoutOrNull(SEND_TIMEOUT_MS) {
                while (true) {
                    outcomes[temp.id]?.let { return@withTimeoutOrNull it.takeIf { id -> id != 0L } }
                    changed.receive()
                }
                @Suppress("UNREACHABLE_CODE") null
            }
        } finally {
            watch.cancel()
        }
    }

    override suspend fun history(afterId: Long): List<IndexMessage> {
        val td = session.td
        val out = ArrayList<IndexMessage>()
        var from = 0L
        while (true) {
            val page = (td.getChatHistory(chatId = chatId, fromMessageId = from, offset = 0, limit = 100, onlyLocal = false)
                as? TdlResult.Success)?.result?.messages?.filterNotNull().orEmpty()
            if (page.isEmpty()) break
            var reachedOld = false
            for (m in page) {
                if (m.id <= afterId) { reachedOld = true; break }
                textOf(m)?.let { out += IndexMessage(m.id, it) }
            }
            if (reachedOld) break
            val oldest = page.minOf { it.id }
            if (oldest == from) break
            from = oldest
        }
        return out.sortedBy { it.id }
    }

    override fun incoming(): Flow<IndexMessage> {
        val td = session.td
        return merge(
            td.newMessageUpdates.mapNotNull { it.message },
            td.messageSendSucceededUpdates.mapNotNull { it.message },
        )
            .filter { it.chatId == chatId && it.sendingState == null }
            .mapNotNull { m -> textOf(m)?.let { IndexMessage(m.id, it) } }
    }

    private fun textOf(m: Message): String? = (m.content as? MessageText)?.text?.text

    private companion object {
        const val SEND_TIMEOUT_MS = 60_000L
    }
}

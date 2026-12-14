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

/** The two private channels Teragram keeps in the user's account (ARCHITECTURE.md §4.1). */
enum class DriveChannelKind(val title: String, val marker: String) {
    Storage("Teragram Storage", "teragram:storage:v1"),
    Index("Teragram Index", "teragram:index:v1"),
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

    private suspend fun candidates(title: String): List<Long> =
        (session.td.searchChats(query = title, typeFilter = null, limit = 20) as? TdlResult.Success)?.result?.chatIds?.toList().orEmpty()

    private suspend fun isOurs(chatId: Long, kind: DriveChannelKind): Boolean {
        val td = session.td
        val chat = (td.getChat(chatId = chatId) as? TdlResult.Success)?.result ?: return false
        val type = chat.type as? ChatTypeSupergroup ?: return false
        if (!type.isChannel) return false
        val group = (td.getSupergroup(supergroupId = type.supergroupId) as? TdlResult.Success)?.result ?: return false
        if (group.status !is ChatMemberStatusCreator) return false
        val info = (td.getSupergroupFullInfo(supergroupId = type.supergroupId) as? TdlResult.Success)?.result ?: return false
        return info.description.trim() == kind.marker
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

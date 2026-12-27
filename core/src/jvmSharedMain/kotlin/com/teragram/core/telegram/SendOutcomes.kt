package com.teragram.core.telegram

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap

/**
 * How each message on its way ended: its real ID, or that it failed (D-071).
 *
 * TDLib numbers messages being sent per chat, so two chats can use the same temporary ID. Every
 * outcome is therefore kept by chat and temporary ID, and is used up by the first [await]: an old
 * outcome must never stand in for a new send, or a file's record points at another file's message.
 */
internal class SendOutcomes {
    private val outcomes = ConcurrentHashMap<Pair<Long, Long>, Long>()
    private val tick = MutableStateFlow(0L)

    /** Records an end: [realId], or null when the send failed. It may come before anyone awaits it. */
    fun record(chatId: Long, tempId: Long, realId: Long?) {
        outcomes[chatId to tempId] = realId ?: FAILED
        tick.update { it + 1 }
    }

    /** Waits for the send to end: the real ID, or null if it failed or timed out. */
    suspend fun await(chatId: Long, tempId: Long, timeoutMs: Long): Long? = withTimeoutOrNull(timeoutMs) {
        val key = chatId to tempId
        tick.first { outcomes.containsKey(key) }
        outcomes.remove(key)?.takeIf { it != FAILED }
    }

    fun forget(chatId: Long, tempId: Long) { outcomes.remove(chatId to tempId) }

    private companion object { const val FAILED = 0L }
}

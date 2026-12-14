package com.teragram.core.drive

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** A text message in the Index channel, with its server-assigned ID. */
data class IndexMessage(val id: Long, val text: String)

/**
 * The Index channel as the sync engine needs it (ARCHITECTURE.md §4.3). The Telegram
 * implementation lives in jvmShared; tests use an in-memory fake shared by several "devices".
 */
interface IndexChannel {
    /** Sends [text]; returns the server message ID once Telegram confirmed it, or null on failure. */
    suspend fun send(text: String): Long?

    /** Messages with ID greater than [afterId], oldest first. */
    suspend fun history(afterId: Long): List<IndexMessage>

    /** New messages as they arrive (including this device's own, once sent). No replay. */
    fun incoming(): Flow<IndexMessage>
}

/**
 * Keeps one device's view of the Drive in step with the Index channel.
 *
 * - **Confirmed** state is the replay of every op the server has given an ID, in ID order.
 *   An op that arrives late (lower ID than one already applied) triggers a full replay, so every
 *   device ends with the same Drive regardless of arrival order (D-005).
 * - **Pending** ops (sent, not yet confirmed, or failed to send) are applied on top, so the UI
 *   updates at once. Failed sends stay pending and are retried by [flush].
 */
class DriveSync(
    private val channel: IndexChannel,
    private val scope: CoroutineScope,
    private val snapshot: DriveState = DriveState(),
    /** Ops that weren't confirmed when the app last quit (persisted by the caller). */
    initialOutbox: List<Op> = emptyList(),
) {
    private val lock = Mutex()
    private val confirmed = mutableMapOf<Long, Op>()
    private var confirmedState = snapshot
    private val outbox = initialOutbox.toMutableList()
    private var listener: Job? = null

    private val _state = MutableStateFlow(outbox.fold(snapshot) { s, op -> s.applyLocal(op) })
    /** Confirmed ops plus this device's pending ones. */
    val state: StateFlow<DriveState> = _state.asStateFlow()

    private val _pending = MutableStateFlow(outbox.size)
    /** Ops not yet confirmed by Telegram (0 = fully synced). */
    val pending: StateFlow<Int> = _pending.asStateFlow()

    /** Subscribes to new messages, then loads everything after the snapshot. */
    suspend fun start() {
        listener?.cancel()
        listener = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            channel.incoming().collect { absorb(listOf(it)) }
        }
        absorb(channel.history(afterId = snapshot.lastOpId))
    }

    fun stop() {
        listener?.cancel()
    }

    /** Applies [op] locally at once and sends it. Returns true when Telegram confirmed it. */
    suspend fun submit(op: Op): Boolean {
        lock.withLock {
            outbox += op
            publish()
        }
        return sendOne(op)
    }

    /** Retries every op that failed to send. Returns how many are still pending. */
    suspend fun flush(): Int {
        val waiting = lock.withLock { outbox.toList() }
        for (op in waiting) if (!sendOne(op)) break
        return lock.withLock { outbox.size }
    }

    private suspend fun sendOne(op: Op): Boolean {
        val id = channel.send(Wire.encodeOp(op)) ?: return false
        lock.withLock {
            outbox.remove(op)
            addConfirmed(id, op)
            publish()
        }
        return true
    }

    private suspend fun absorb(messages: List<IndexMessage>) {
        if (messages.isEmpty()) return
        lock.withLock {
            for (m in messages) {
                val op = Wire.decodeOp(m.text) ?: continue // not an op: ignore, never fail
                addConfirmed(m.id, op)
            }
            publish()
        }
    }

    /** Must hold [lock]. */
    private fun addConfirmed(id: Long, op: Op) {
        if (id <= snapshot.lastOpId || confirmed.containsKey(id)) return
        confirmed[id] = op
        confirmedState = if (id > confirmedState.lastOpId) {
            confirmedState.apply(LoggedOp(id, op))
        } else {
            DriveState.replay(confirmed.map { (k, v) -> LoggedOp(k, v) }, snapshot)
        }
    }

    /** Must hold [lock]. */
    private fun publish() {
        _state.value = outbox.fold(confirmedState) { s, op -> s.applyLocal(op) }
        _pending.value = outbox.size
    }

    /** Ops confirmed since the snapshot; a snapshot is due when this grows large (ARCHITECTURE.md §4.3). */
    val opsSinceSnapshot: Int get() = confirmed.size

    /** What to save locally: the confirmed Drive (a snapshot to resume from) and the unsent ops. */
    suspend fun persistable(): Pair<DriveState, List<Op>> = lock.withLock { confirmedState to outbox.toList() }
}

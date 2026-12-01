package com.teragram.core.drive

import kotlinx.serialization.Serializable

/** A file or folder in the Drive. Immutable; [DriveState] replaces nodes as ops apply. */
@Serializable
data class Node(
    val id: String,
    val folder: Boolean,
    /** Parent folder id; null only for the root. */
    val parent: String?,
    val name: String,
    val size: Long = 0,
    val mime: String = "",
    val sha256: String = "",
    val parts: List<PartRef> = emptyList(),
    val linked: Boolean = false,
    val addedAt: Long = 0,
    val starred: Boolean = false,
    val tags: List<String> = emptyList(),
    /** Set when this node itself was trashed (its children are hidden with it). */
    val trashedAt: Long? = null,
)

/**
 * The whole Drive as a pure value: build it by replaying ops in message-ID order (D-005).
 *
 * Rules that keep every device identical and never lose data silently:
 * - Each field takes the value from the latest op (ops are applied in order).
 * - Ops on unknown or purged nodes are ignored.
 * - A move into the node itself or one of its descendants is ignored (no cycles).
 * - A node whose parent no longer exists goes to the "Recovered" folder.
 * - Trash hides a node and everything under it; Restore brings it back. Purge is final and
 *   removes the node and everything under it.
 */
@Serializable
data class DriveState(
    val nodes: Map<String, Node> = mapOf(ROOT to Node(ROOT, folder = true, parent = null, name = "")),
    /** Highest Index-channel message ID applied; a snapshot resumes after it. */
    val lastOpId: Long = 0,
) {
    operator fun get(id: String): Node? = nodes[id]

    fun children(folderId: String): List<Node> =
        nodes.values.filter { it.parent == folderId }.sortedWith(compareBy({ !it.folder }, { it.name.lowercase() }, { it.id }))

    /** True when the node or any ancestor is in the Trash. */
    fun isTrashed(id: String): Boolean {
        var cur = nodes[id]
        var guard = 0
        while (cur != null && guard++ < MAX_DEPTH) {
            if (cur.trashedAt != null) return true
            cur = cur.parent?.let(nodes::get)
        }
        return false
    }

    /** Nodes trashed directly (what the Trash view lists). */
    fun trash(): List<Node> = nodes.values.filter { it.trashedAt != null }.sortedByDescending { it.trashedAt }

    /** "Holidays/2024/clip.mp4" style path, for search and display. */
    fun path(id: String): String {
        val names = ArrayDeque<String>()
        var cur = nodes[id]
        var guard = 0
        while (cur != null && cur.id != ROOT && guard++ < MAX_DEPTH) {
            names.addFirst(cur.name)
            cur = cur.parent?.let(nodes::get)
        }
        return names.joinToString("/")
    }

    fun isAncestorOrSelf(ancestor: String, id: String): Boolean {
        var cur: String? = id
        var guard = 0
        while (cur != null && guard++ < MAX_DEPTH) {
            if (cur == ancestor) return true
            cur = nodes[cur]?.parent
        }
        return false
    }

    fun apply(logged: LoggedOp): DriveState {
        if (logged.messageId <= lastOpId) return this // already applied (replay is idempotent)
        return applyOp(logged.op).copy(lastOpId = logged.messageId)
    }

    /** Applies an op that has no message ID yet (optimistic local change, ARCHITECTURE.md §4.3). */
    fun applyLocal(op: Op): DriveState = applyOp(op)

    private fun applyOp(op: Op): DriveState {
        val existing = nodes[op.id]
        if (op.id == ROOT) return this // the root can't be renamed, moved, trashed or purged
        return when (op) {
            is Op.CreateFolder -> if (existing != null) this else put(Node(op.id, true, parentOrRecovered(op.parent), cleanName(op.name)))
            is Op.CreateFile -> if (existing != null) this else put(
                Node(
                    id = op.id, folder = false, parent = parentOrRecovered(op.parent), name = cleanName(op.name),
                    size = op.size, mime = op.mime, sha256 = op.sha256, parts = op.parts, linked = op.linked, addedAt = op.at,
                ),
            )
            is Op.Rename -> existing?.let { put(it.copy(name = cleanName(op.name))) } ?: this
            is Op.Move -> when {
                existing == null -> this
                isAncestorOrSelf(op.id, op.parent) -> this // would create a cycle
                else -> put(existing.copy(parent = parentOrRecovered(op.parent)))
            }
            is Op.Star -> existing?.let { put(it.copy(starred = op.on)) } ?: this
            is Op.SetTags -> existing?.let { put(it.copy(tags = op.tags.map(String::trim).filter(String::isNotEmpty).distinct())) } ?: this
            is Op.Trash -> existing?.let { put(it.copy(trashedAt = op.at.coerceAtLeast(1))) } ?: this
            is Op.Restore -> existing?.let { node ->
                val parentGone = node.parent == null || nodes[node.parent] == null
                put(node.copy(trashedAt = null, parent = if (parentGone) recoveredId() else node.parent)).withRecovered()
            } ?: this
            is Op.Purge -> if (existing == null) this else copy(nodes = nodes.filterKeys { !isAncestorOrSelf(op.id, it) })
        }
    }

    private fun parentOrRecovered(parent: String): String {
        val p = nodes[parent]
        return if (p != null && p.folder) parent else recoveredId()
    }

    private fun recoveredId(): String = RECOVERED

    private fun put(node: Node): DriveState {
        val next = copy(nodes = nodes + (node.id to node))
        return if (node.parent == RECOVERED) next.withRecovered() else next
    }

    private fun withRecovered(): DriveState =
        if (nodes.containsKey(RECOVERED)) this
        else copy(nodes = nodes + (RECOVERED to Node(RECOVERED, folder = true, parent = ROOT, name = "Recovered")))

    companion object {
        const val ROOT = "root"
        const val RECOVERED = "recovered"
        private const val MAX_DEPTH = 1000
        const val MAX_NAME = 255

        /** Names are display text: strip control characters and path separators; never empty. */
        fun cleanName(raw: String): String {
            val cleaned = raw.filter { !it.isISOControl() && it != '/' && it != '\\' }.trim().take(MAX_NAME)
            return cleaned.ifEmpty { "Untitled" }
        }

        /** Replays [ops] on top of [snapshot]; ops are sorted by message ID first, so arrival order doesn't matter. */
        fun replay(ops: Iterable<LoggedOp>, snapshot: DriveState = DriveState()): DriveState =
            ops.sortedBy { it.messageId }.fold(snapshot) { s, op -> s.apply(op) }
    }
}

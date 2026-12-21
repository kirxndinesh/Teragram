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
    /** Playback position and duration in ms, and when it was saved (videos only). */
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val positionAt: Long = 0,
    /** Set on a Vault folder: how to unlock it (VLT-1, VAULT_FORMAT.md §3). */
    val vault: VaultSlots? = null,
    /**
     * Vault files only, and only in memory while the Vault is unlocked: the file key, base64.
     * Never serialised, so a cache or a (forged) snapshot can neither hold nor supply one.
     */
    @kotlinx.serialization.Transient
    val key: String = "",
    /** Folders only: the Telegram channel behind this folder, or 0 (D-040). */
    val chat: Long = 0,
    /** Folders only: uploads into this folder go to [chat]. */
    val post: Boolean = false,
    /** Folders only: this folder's videos show in the Media library. */
    val library: Boolean = false,
    /** Display rotation for photos, clockwise degrees (D-044). */
    val rotation: Int = 0,
) {
    val encrypted: Boolean get() = key.isNotEmpty()
}

@Serializable
data class VaultSlots(
    val kdf: VaultKdf,
    val pass: String,
    val recovery: String,
    /**
     * Earlier slot versions, newest first. A replacement can't be checked while the Vault is locked,
     * so an injected one must never lock the user out: unlocking tries every version (VAULT_FORMAT.md §3).
     */
    val older: List<VaultSlots> = emptyList(),
    /** The master-key commitment from the Vault's first `vault` op; later ops can't change it. */
    val check: String = "",
)

/** A sealed op as kept in the Drive (ciphertext; opened only in memory). */
@Serializable
data class SealedEntry(val vault: String, val c: String)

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
    /** Every Vault op, still sealed, in replay order (VAULT_FORMAT.md §5). */
    val sealed: List<SealedEntry> = emptyList(),
    /**
     * Vaults whose folder was deleted for good, with their slots: kept (with their sealed ops) so a
     * forged or mistaken purge can never make a Vault's keys unreachable (RULES.md §2).
     */
    val detachedVaults: Map<String, VaultSlots> = emptyMap(),
) {
    /** True when [id] is strictly inside some Vault (not the Vault folder itself). */
    fun insideVault(id: String): Boolean = vaultOf(id).let { it != null && it != id }

    /**
     * This state without nodes that sit inside a Vault. Plain ops and snapshots can't legitimately
     * create those (only opened sealed ops can), so anything there was forged: drop it before merging.
     */
    fun withoutVaultContents(): DriveState {
        val vaults = nodes.values.filter { it.vault != null }.map { it.id }.toSet()
        if (vaults.isEmpty()) return this
        val inside = nodes.keys.filter { insideVault(it) }.toSet()
        return if (inside.isEmpty()) this else copy(nodes = nodes - inside)
    }

    /** The Vault folder [id] is in (itself included), or null. */
    fun vaultOf(id: String): String? {
        var cur = nodes[id]
        var guard = 0
        while (cur != null && guard++ < MAX_DEPTH) {
            if (cur.vault != null) return cur.id
            cur = cur.parent?.let(nodes::get)
        }
        return null
    }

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

    /** The nearest folder (from [id] up) that is backed by a Telegram channel, or null (D-040). */
    fun channelFolder(id: String): Node? {
        var cur = nodes[id]
        var guard = 0
        while (cur != null && guard++ < MAX_DEPTH) {
            if (cur.vault != null) return null
            if (cur.chat != 0L) return cur
            cur = cur.parent?.let(nodes::get)
        }
        return null
    }

    /** Where an upload into [folderId] goes: a channel's chat ID, or 0 for the Storage channel. */
    fun uploadChat(folderId: String): Long =
        if (vaultOf(folderId) != null) 0 else channelFolder(folderId)?.takeIf { it.post }?.chat ?: 0

    /** True when [id] is in (or is) a folder whose videos show in the Media library. */
    fun inLibrary(id: String): Boolean {
        var cur = nodes[id]
        var guard = 0
        while (cur != null && guard++ < MAX_DEPTH) {
            if (cur.vault != null) return false
            if (cur.folder && cur.library) return true
            cur = cur.parent?.let(nodes::get)
        }
        return false
    }

    /**
     * Each channel the Drive shows as a folder, with that folder (not in the Trash). If two folders
     * name the same channel (linked on two devices at once), the one with the smallest ID wins.
     */
    fun boundChats(): Map<Long, String> =
        nodes.values.filter { it.folder && it.chat != 0L && !isTrashed(it.id) }
            .sortedBy { it.id }
            .groupBy { it.chat }
            .mapValues { it.value.first().id }

    fun apply(logged: LoggedOp): DriveState {
        if (logged.messageId <= lastOpId) return this // already applied (replay is idempotent)
        return applyOp(logged.op).copy(lastOpId = logged.messageId)
    }

    /** Applies an op that has no message ID yet (optimistic local change, ARCHITECTURE.md §4.3). */
    fun applyLocal(op: Op): DriveState = applyOp(op)

    /** Applies an op opened from a Vault; only here may a file carry its key (see [VaultMerge]). */
    internal fun applyOpened(op: Op): DriveState = applyOp(op, keepKey = true)

    private fun applyOp(op: Op, keepKey: Boolean = false): DriveState {
        val existing = nodes[op.id]
        if (op is Op.Batch) return op.ops.filter { it !is Op.Batch }.fold(this) { s, inner -> s.applyOp(inner, keepKey) }
        if (op.id == ROOT) return this // the root can't be renamed, moved, trashed or purged
        // A plain op can't reach inside a Vault: there, only sealed ops (opened with the key) may act.
        if (!keepKey && plainCrossesIntoVault(op)) return this
        return when (op) {
            is Op.CreateFolder -> if (existing != null) this else {
                // Channel folders live outside Vaults: a Vault's files never go to a plain channel.
                val bound = op.chat != 0L && vaultOf(op.parent) == null
                put(
                    Node(
                        op.id, true, parentOrRecovered(op.parent), cleanName(op.name),
                        chat = if (bound) op.chat else 0, post = bound && op.post, library = op.lib,
                    ),
                )
            }
            is Op.Library -> existing?.takeIf { it.folder && it.id != ROOT }?.let { put(it.copy(library = op.on)) } ?: this
            is Op.Rotate -> existing?.takeIf { !it.folder }?.let { put(it.copy(rotation = Math.floorMod(op.degrees / 90 * 90, 360))) } ?: this
            is Op.CreateFile -> if (existing != null) this else put(
                Node(
                    id = op.id, folder = false, parent = parentOrRecovered(op.parent), name = cleanName(op.name),
                    size = op.size, mime = op.mime, sha256 = op.sha256, parts = op.parts, linked = op.linked, addedAt = op.at,
                    key = if (keepKey) op.k else "",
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
            is Op.Position -> existing?.takeIf { !it.folder }?.let {
                put(it.copy(positionMs = op.ms.coerceAtLeast(0), durationMs = op.dur.coerceAtLeast(0), positionAt = op.at))
            } ?: this
            is Op.Restore -> existing?.let { node ->
                val parentGone = node.parent == null || nodes[node.parent] == null
                put(node.copy(trashedAt = null, parent = if (parentGone) recoveredId() else node.parent)).withRecovered()
            } ?: this
            is Op.Purge -> if (existing == null) this else {
                val gone = nodes.keys.filter { isAncestorOrSelf(op.id, it) }.toSet()
                val vaults = gone.mapNotNull { id -> nodes[id]?.vault?.let { id to it } }.toMap()
                copy(nodes = nodes - gone, detachedVaults = detachedVaults + vaults)
            }
            is Op.Batch -> this // handled above
            // Only a plain, empty folder outside any Vault can become one; an existing Vault may replace its slots.
            is Op.VaultCreate -> when {
                existing == null || !existing.folder || op.id == RECOVERED || existing.chat != 0L -> this
                existing.vault != null -> put(
                    existing.copy(
                        vault = VaultSlots(
                            op.kdf, op.pass, op.recovery,
                            (listOf(existing.vault.copy(older = emptyList())) + existing.vault.older).take(MAX_SLOT_HISTORY),
                            check = existing.vault.check, // the first commitment stays; a later op can't change it
                        ),
                    ),
                )
                vaultOf(op.id) != null || nodes.values.any { it.parent == op.id } -> this
                else -> put(existing.copy(vault = VaultSlots(op.kdf, op.pass, op.recovery, check = op.check)))
            }
            is Op.Sealed -> if (existing?.vault != null) copy(sealed = sealed + SealedEntry(op.id, op.c)) else this
        }
    }

    private fun plainCrossesIntoVault(op: Op): Boolean = when (op) {
        is Op.CreateFolder -> vaultOf(op.parent) != null
        is Op.CreateFile -> vaultOf(op.parent) != null || op.k.isNotEmpty()
        is Op.Move -> insideVault(op.id) || vaultOf(op.parent) != null
        is Op.VaultCreate, is Op.Sealed, is Op.Batch -> false
        else -> insideVault(op.id)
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
        const val MAX_SLOT_HISTORY = 8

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

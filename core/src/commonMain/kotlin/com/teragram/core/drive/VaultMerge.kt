package com.teragram.core.drive

/**
 * Puts an unlocked Vault's contents into the Drive, in memory only (VAULT_FORMAT.md §5).
 *
 * The ops come from sealed messages that only key holders can write, but they are still kept
 * inside their Vault: an op may only create or change nodes under the Vault folder, and may only
 * move them within it. Anything else is ignored, so a buggy or hostile client with the key can't
 * rename, move or delete files outside the Vault.
 */
object VaultMerge {
    fun merge(base: DriveState, vaultId: String, opened: List<Op>): DriveState {
        if (base[vaultId]?.vault == null) return base
        val ours = HashSet<String>()
        // Authenticated ops win over plain ones: a forged plain node that took a Vault file's id
        // (ids are visible in captions) is removed, so the real file shows and the fake can't be acted on.
        val claimed = HashSet<String>().also { set -> opened.forEach { collectCreated(it, set) } }
        val squatters = claimed.filter { id -> base[id] != null && !base.isAncestorOrSelf(vaultId, id) && id != vaultId && base[id]?.vault == null }
        var s = if (squatters.isEmpty()) base else base.copy(nodes = base.nodes.filterKeys { k -> squatters.none { base.isAncestorOrSelf(it, k) } })
        for (op in opened) {
            val allowed = allow(s, vaultId, ours, op) ?: continue
            s = s.applyOpened(allowed)
            collectCreated(allowed, ours)
        }
        // A restore whose parent is gone lands in Recovered, which is outside: keep it in the Vault.
        val strays = ours.mapNotNull { s[it] }.filter { n -> n.parent == null || !s.isAncestorOrSelf(vaultId, n.parent) }
        if (strays.isNotEmpty()) s = s.copy(nodes = s.nodes + strays.associate { it.id to it.copy(parent = vaultId) })
        return s
    }

    private fun inside(s: DriveState, vaultId: String, id: String) = id != vaultId && s[id] != null && s.isAncestorOrSelf(vaultId, id)
    private fun underOrAt(s: DriveState, vaultId: String, id: String) = s[id]?.folder == true && s.isAncestorOrSelf(vaultId, id)

    private fun allow(s: DriveState, vaultId: String, ours: Set<String>, op: Op): Op? = when (op) {
        // A folder inside a Vault is never backed by a channel (D-040).
        is Op.CreateFolder -> op.takeIf { s[it.id] == null && underOrAt(s, vaultId, it.parent) }?.copy(chat = 0, post = false)
        is Op.CreateFile -> op.takeIf { s[it.id] == null && underOrAt(s, vaultId, it.parent) }
        is Op.Move -> op.takeIf { inside(s, vaultId, it.id) && underOrAt(s, vaultId, it.parent) }
        is Op.Rename, is Op.Star, is Op.SetTags, is Op.Trash, is Op.Restore, is Op.Position, is Op.Purge, is Op.Library, is Op.Rotate ->
            op.takeIf { inside(s, vaultId, it.id) }
        is Op.Batch -> {
            // Check inner ops one by one against the state as it grows.
            var t = s
            val kept = ArrayList<Op>()
            val seen = HashSet(ours)
            for (inner in op.ops) {
                if (inner is Op.Batch) continue
                val a = allow(t, vaultId, seen, inner) ?: continue
                kept += a
                t = t.applyOpened(a)
                collectCreated(a, seen)
            }
            if (kept.isEmpty()) null else Op.Batch(op.id, kept)
        }
        is Op.VaultCreate, is Op.Sealed -> null
    }

    private fun collectCreated(op: Op, into: MutableSet<String>) {
        when (op) {
            is Op.CreateFolder, is Op.CreateFile -> into += op.id
            is Op.Batch -> op.ops.forEach { collectCreated(it, into) }
            else -> {}
        }
    }
}

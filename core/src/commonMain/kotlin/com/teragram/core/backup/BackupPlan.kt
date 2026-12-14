package com.teragram.core.backup

import kotlinx.serialization.Serializable

/** A file seen in the local folder: path relative to the backup root, with "/" separators. */
data class LocalEntry(val path: String, val size: Long, val modified: Long)

/** What the last finished pass uploaded for a path. */
@Serializable
data class BackedUp(val size: Long, val modified: Long, val nodeId: String)

/**
 * One-way folder backup (SYN-1, SYN-3): what to upload and what to move to the Drive's Trash so
 * the Drive folder matches the local one. Never deletes anything for good: removals go to the
 * Trash, and a pass that would remove more than half of the backed-up files stops instead.
 */
object BackupPlan {
    data class Plan(
        /** New or changed local files to upload. */
        val upload: List<LocalEntry>,
        /** Node ids of earlier versions to move to the Trash: replaced (after their new upload) or removed locally. */
        val replaced: Map<String, String>,
        val removed: List<String>,
        /** True when the removals tripped the mass-delete guard; nothing should be removed then. */
        val guardTripped: Boolean,
    )

    /** At most this share of backed-up files may be removed in one pass (SYN-3). */
    const val GUARD_SHARE = 0.5

    /** Small backups aren't guarded: removing 2 of 3 files is normal use. */
    const val GUARD_MIN_FILES = 10

    fun diff(local: List<LocalEntry>, previous: Map<String, BackedUp>, liveNodeIds: Set<String>): Plan {
        val byPath = local.associateBy { it.path }
        val upload = ArrayList<LocalEntry>()
        val replaced = LinkedHashMap<String, String>()
        for (e in local.sortedBy { it.path }) {
            val before = previous[e.path]
            when {
                before == null -> upload += e
                // Gone from the Drive (trashed or deleted there): upload again, so the backup is whole.
                before.nodeId !in liveNodeIds -> upload += e
                before.size != e.size || before.modified != e.modified -> { upload += e; replaced[e.path] = before.nodeId }
            }
        }
        val removed = previous.filter { (path, b) -> path !in byPath && b.nodeId in liveNodeIds }.map { it.value.nodeId }
        val known = previous.count { it.value.nodeId in liveNodeIds }
        val tripped = known >= GUARD_MIN_FILES && removed.size > known * GUARD_SHARE
        return Plan(upload, replaced, if (tripped) emptyList() else removed, tripped)
    }

    /** Folders to create, parents first, for the files to upload ("a/b/c.txt" → "a", "a/b"). */
    fun folders(paths: List<String>): List<String> =
        paths.flatMap { p -> p.split('/').dropLast(1).runningReduce { a, b -> "$a/$b" } }.distinct().sortedBy { it.count { c -> c == '/' } }

    /** Files a backup leaves out: hidden files, system clutter and partial downloads. */
    fun ignored(name: String): Boolean =
        name.startsWith(".") || name.equals("Thumbs.db", true) || name.equals("desktop.ini", true) ||
            name.endsWith(".crdownload") || name.endsWith(".part") || name.endsWith(".tmp") || name.startsWith("~$")
}

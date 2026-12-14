package com.teragram.core.offline

import com.teragram.core.drive.DriveState

/**
 * Offline pins (OFF-2): the user pins files or whole folders on one device, and those files are
 * kept there in full, outside Telegram's cache, so cache trimming never evicts them.
 */
object OfflinePins {
    /**
     * The files that must be on this device for [pins]: pinned files, plus every file under a
     * pinned folder (new files included, as they arrive). Trashed items and anything under a
     * trashed folder are left out; a pin on a node that no longer exists does nothing.
     */
    fun expand(state: DriveState, pins: Set<String>, limit: Int = 100_000): Set<String> {
        val out = LinkedHashSet<String>()
        val queue = ArrayDeque<String>()
        for (id in pins) {
            val n = state[id] ?: continue
            if (state.isTrashed(id)) continue
            if (n.folder) queue.add(id) else if (n.parts.isNotEmpty()) out.add(id)
        }
        val seen = HashSet<String>()
        while (queue.isNotEmpty() && out.size < limit) {
            val folder = queue.removeFirst()
            if (!seen.add(folder)) continue
            for (child in state.children(folder)) {
                if (child.trashedAt != null) continue
                if (child.folder) queue.add(child.id) else if (child.parts.isNotEmpty()) out.add(child.id)
            }
        }
        return out
    }

    /** What to fetch and what to drop, given what is [present] on disk now. */
    data class Plan(val fetch: Set<String>, val drop: Set<String>)

    fun plan(expected: Set<String>, present: Set<String>, inFlight: Set<String>): Plan =
        Plan(fetch = expected - present - inFlight, drop = present - expected)
}

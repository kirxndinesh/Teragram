package com.teragram.core.drive

import com.teragram.core.media.FileKind
import com.teragram.core.media.FileKinds

/** One search hit: the node, its path, and how well it matched (higher is better). */
data class SearchHit(val node: Node, val path: String, val score: Int)

/**
 * Instant local search (SRC-1, SRC-2): every word must appear in the name, path or tags,
 * ignoring case and accents; exact and prefix matches rank first. Trashed items are left out.
 */
object DriveSearch {
    fun search(state: DriveState, query: String, kind: FileKind? = null, limit: Int = 200): List<SearchHit> {
        val words = normalize(query).split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        val whole = normalize(query).trim()
        val hits = ArrayList<SearchHit>()
        for (node in state.nodes.values) {
            if (node.id == DriveState.ROOT || state.isTrashed(node.id)) continue
            if (kind != null && FileKinds.of(node.name, node.mime, node.folder) != kind) continue
            val name = normalize(node.name)
            val path = state.path(node.id)
            val hay = name + " " + normalize(path) + " " + node.tags.joinToString(" ") { normalize(it) }
            if (!words.all { hay.contains(it) }) continue
            var score = 0
            if (name == whole) score += 100
            if (name.startsWith(whole)) score += 50
            score += words.count { w -> name.split(' ').any { it.startsWith(w) } } * 10
            if (node.folder) score += 5
            hits += SearchHit(node, path, score)
        }
        return hits.sortedWith(compareByDescending<SearchHit> { it.score }.thenBy { it.node.name.lowercase() }).take(limit)
    }

    /** Lowercase, accents removed (é → e), punctuation as spaces. */
    fun normalize(s: String): String {
        val sb = StringBuilder(s.length)
        for (c in s.lowercase()) sb.append(if (c == '.' || c == '_' || c == '-') ' ' else ACCENTS[c] ?: c)
        return sb.toString()
    }

    private val ACCENTS: Map<Char, Char> = buildMap {
        listOf("àáâãäåā" to 'a', "çćč" to 'c', "èéêëēėę" to 'e', "ìíîïī" to 'i', "ñń" to 'n', "òóôõöøō" to 'o', "ùúûüū" to 'u', "ýÿ" to 'y', "šś" to 's', "žźż" to 'z', "ł" to 'l')
            .forEach { (from, to) -> from.forEach { put(it, to) } }
    }
}

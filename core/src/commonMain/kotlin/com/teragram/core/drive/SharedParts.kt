package com.teragram.core.drive

/**
 * Copies share Telegram messages (D-058): Copy and Paste makes a second Drive entry over the same
 * stored parts instead of uploading the bytes again, so the copy is byte-for-byte the original.
 * Deleting forever must then only delete a message no other entry still uses (RULES.md §2).
 */
object SharedParts {
    /**
     * The parts of [doomed] whose messages may be deleted: those of non-linked files that no entry
     * outside [doomed] (live or in the Trash, which can still be restored) points at.
     */
    fun releasable(all: Collection<Node>, doomed: Collection<Node>): List<PartRef> {
        val doomedIds = doomed.mapTo(HashSet()) { it.id }
        val kept = all.asSequence().filter { it.id !in doomedIds }.flatMap { it.parts.asSequence() }.mapTo(HashSet()) { it.chat to it.msg }
        return doomed.filter { !it.linked }.flatMap { it.parts }.filter { (it.chat to it.msg) !in kept }.distinctBy { it.chat to it.msg }
    }

    /**
     * The op that copies [source] into [parent] under [name]: a new entry over the same parts.
     * Folders and Vault files are not copied this way (a Vault file's key lives in a sealed op).
     */
    fun copyOp(source: Node, parent: String, name: String, id: String, at: Long): Op.CreateFile? {
        if (source.folder || source.encrypted || source.parts.isEmpty()) return null
        return Op.CreateFile(id, parent, name, source.size, source.mime, source.sha256, source.parts, linked = source.linked, at = at)
    }

    /** "report.pdf" pasted beside itself becomes "report copy.pdf", then "report copy 2.pdf". */
    fun copyName(name: String, taken: Set<String>, copyWord: String): String {
        if (name !in taken) return name
        val dot = name.lastIndexOf('.').takeIf { it > 0 } ?: name.length
        val base = name.substring(0, dot)
        val ext = name.substring(dot)
        var candidate = "$base $copyWord$ext"
        var n = 2
        while (candidate in taken) candidate = "$base $copyWord ${n++}$ext"
        return candidate
    }
}

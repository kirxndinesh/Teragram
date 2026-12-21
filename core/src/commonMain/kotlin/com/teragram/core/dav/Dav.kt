package com.teragram.core.dav

import com.teragram.core.drive.Node

/**
 * The pure parts of Teragram's network drive (D-050): how Drive names become names in Finder,
 * how request paths are read, and the WebDAV XML. Everything here is unit-tested; the server
 * around it only moves bytes.
 */
object DavNames {
    /** Finder and Explorer cap a name at 255 bytes; leave room for " (2)" and the extension. */
    private const val MAX_NAME_CHARS = 200

    /**
     * A Drive name as a file name on a disk: no "/" or control characters, never "." or "..".
     * Names come from Telegram (other people can name channels and files), so this is a safety
     * boundary as well as a tidy-up.
     */
    fun safe(name: String): String {
        val cleaned = buildString(name.length) {
            for (c in name) append(if (c == '/' || c == '\\' || c.code < 0x20 || c.code == 0x7F) '_' else c)
        }.trim()
        val short = if (cleaned.length <= MAX_NAME_CHARS) cleaned else {
            val ext = cleaned.substringAfterLast('.', "").takeIf { it.isNotEmpty() && it.length <= 12 && '.' in cleaned }
            if (ext == null) cleaned.take(MAX_NAME_CHARS).trimEnd()
            else cleaned.dropLast(ext.length + 1).take(MAX_NAME_CHARS - ext.length - 1).trimEnd() + "." + ext
        }
        return if (short.isEmpty() || short == "." || short == "..") "_" else short
    }

    /**
     * The children of one folder as Finder shows them: each with a unique, safe name. Two Drive
     * items with the same name become "Name" and "Name (2)", the older id first, so the same
     * folder always lists the same way.
     */
    fun listing(children: List<Node>): List<Pair<String, Node>> {
        val used = HashSet<String>()
        val out = ArrayList<Pair<String, Node>>(children.size)
        for (n in children.sortedWith(compareBy({ !it.folder }, { safe(it.name).lowercase() }, { it.id }))) {
            val base = safe(n.name)
            var name = base
            var i = 2
            while (!used.add(name.lowercase())) {
                name = numbered(base, i++, n.folder)
            }
            out += name to n
        }
        return out
    }

    private fun numbered(name: String, i: Int, folder: Boolean): String {
        val dot = name.lastIndexOf('.')
        return if (folder || dot <= 0) "$name ($i)" else "${name.substring(0, dot)} ($i)${name.substring(dot)}"
    }

    private val SYSTEM = setOf(".ds_store", ".localized", ".hidden", ".spotlight-v100", ".trashes", ".fseventsd", ".temporaryitems", ".volumeicon.icns", "thumbs.db", "desktop.ini")

    /**
     * Files the system writes for itself: Finder's .DS_Store and "._" AppleDouble companions,
     * Spotlight markers, Windows' Thumbs.db. They are kept in memory for the session so Finder is
     * happy, and never uploaded. Only these: an app's own hidden temp file (a safe-save's ".sb-…")
     * is real data and goes to the cache like any file (see [hidden]).
     */
    fun clutter(name: String): Boolean =
        name.lowercase() in SYSTEM || name.startsWith("._") || name.startsWith(".metadata_never_index") || name == "Icon\r"

    /** Hidden names (".gitignore", ".sb-…"): files like any other, but they wait longer before uploading. */
    fun hidden(name: String): Boolean = name.startsWith(".") || name.startsWith("~$")

    /**
     * An app's working file: a safe save's ".sb-…" temp, an Office "~${'$'}" owner file, a LibreOffice
     * ".~lock." file. Kept in the cache while the app needs it and never uploaded; nothing deletes
     * it but the app (or the user) that made it.
     */
    fun temp(name: String): Boolean = name.startsWith("~$") || name.startsWith(".sb-") || name.startsWith(".~lock.")
}

/** Reading and writing paths in WebDAV requests (RFC 4918 §8.3). */
object DavPaths {
    private const val HEX = "0123456789ABCDEF"

    /** One path segment, percent-encoded (UTF-8); only RFC 3986 unreserved characters stay as they are. */
    fun encodeSegment(segment: String): String = buildString {
        for (b in segment.encodeToByteArray()) {
            val c = b.toInt() and 0xFF
            if ((c in 'A'.code..'Z'.code) || (c in 'a'.code..'z'.code) || (c in '0'.code..'9'.code) || c == '-'.code || c == '.'.code || c == '_'.code || c == '~'.code) append(c.toChar())
            else { append('%'); append(HEX[c shr 4]); append(HEX[c and 0xF]) }
        }
    }

    fun href(segments: List<String>, collection: Boolean): String =
        "/" + segments.joinToString("/") { encodeSegment(it) } + if (collection && segments.isNotEmpty()) "/" else ""

    /**
     * The decoded segments of a request target, or null when it is malformed: bad percent
     * escapes, invalid UTF-8, or a segment that would climb ("." "..") or hide a separator or NUL.
     * An absolute URL (a MOVE's Destination header) is reduced to its path first.
     */
    fun parse(target: String): List<String>? {
        var path = target.trim()
        val scheme = path.indexOf("://")
        if (scheme in 1..10) {
            val slash = path.indexOf('/', scheme + 3)
            path = if (slash < 0) "/" else path.substring(slash)
        }
        path = path.substringBefore('?').substringBefore('#')
        if (!path.startsWith("/")) return null
        val out = ArrayList<String>()
        for (raw in path.split('/')) {
            if (raw.isEmpty()) continue
            val seg = decode(raw) ?: return null
            if (seg == "." || seg == ".." || '/' in seg || '\u0000' in seg) return null
            out += seg
        }
        return out
    }

    private fun decode(raw: String): String? {
        if ('%' !in raw) return raw
        val bytes = ArrayList<Byte>(raw.length)
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c == '%') {
                if (i + 2 >= raw.length) return null
                val hi = HEX.indexOf(raw[i + 1].uppercaseChar())
                val lo = HEX.indexOf(raw[i + 2].uppercaseChar())
                if (hi < 0 || lo < 0) return null
                bytes += ((hi shl 4) or lo).toByte()
                i += 3
            } else {
                c.toString().encodeToByteArray().forEach { bytes += it }
                i++
            }
        }
        return try { bytes.toByteArray().decodeToString(throwOnInvalidSequence = true) } catch (_: CharacterCodingException) { null }
    }
}

/** One row of a PROPFIND answer. Dates are already formatted as HTTP dates (RFC 9110 §5.6.7). */
data class DavEntry(
    val href: String,
    val name: String,
    val collection: Boolean,
    val size: Long = 0,
    val modified: String,
    val created: String,
    val etag: String = "",
    val mime: String = "",
)

object DavXml {
    fun escape(s: String): String = buildString(s.length) {
        for (c in s) when (c) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            '\'' -> append("&apos;")
            // Characters XML 1.0 can't carry at all.
            else -> if ((c.code < 0x20 && c != '\t' && c != '\n' && c != '\r') || c == '\uFFFE' || c == '\uFFFF') append('_') else append(c)
        }
    }

    /** A 207 Multi-Status body for PROPFIND; [quota] (used, available) goes on the first entry. */
    fun multistatus(entries: List<DavEntry>, quota: Pair<Long, Long>? = null): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<D:multistatus xmlns:D=\"DAV:\">\n")
        entries.forEachIndexed { i, e ->
            append("<D:response><D:href>").append(escape(e.href)).append("</D:href><D:propstat><D:prop>")
            append("<D:displayname>").append(escape(e.name)).append("</D:displayname>")
            if (e.collection) append("<D:resourcetype><D:collection/></D:resourcetype>")
            else {
                append("<D:resourcetype/>")
                append("<D:getcontentlength>").append(e.size).append("</D:getcontentlength>")
                if (e.mime.isNotEmpty()) append("<D:getcontenttype>").append(escape(e.mime)).append("</D:getcontenttype>")
            }
            append("<D:getlastmodified>").append(escape(e.modified)).append("</D:getlastmodified>")
            append("<D:creationdate>").append(escape(e.created)).append("</D:creationdate>")
            if (e.etag.isNotEmpty()) append("<D:getetag>\"").append(escape(e.etag)).append("\"</D:getetag>")
            append("<D:supportedlock><D:lockentry><D:lockscope><D:exclusive/></D:lockscope><D:locktype><D:write/></D:locktype></D:lockentry></D:supportedlock>")
            if (i == 0 && quota != null) {
                append("<D:quota-used-bytes>").append(quota.first).append("</D:quota-used-bytes>")
                append("<D:quota-available-bytes>").append(quota.second).append("</D:quota-available-bytes>")
            }
            append("</D:prop><D:status>HTTP/1.1 200 OK</D:status></D:propstat></D:response>\n")
        }
        append("</D:multistatus>\n")
    }

    /** The answer to LOCK: an exclusive write lock with [token], held for [seconds]. */
    fun lock(token: String, seconds: Int, href: String): String =
        "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<D:prop xmlns:D=\"DAV:\"><D:lockdiscovery><D:activelock>" +
            "<D:locktype><D:write/></D:locktype><D:lockscope><D:exclusive/></D:lockscope><D:depth>0</D:depth>" +
            "<D:timeout>Second-$seconds</D:timeout><D:locktoken><D:href>${escape(token)}</D:href></D:locktoken>" +
            "<D:lockroot><D:href>${escape(href)}</D:href></D:lockroot></D:activelock></D:lockdiscovery></D:prop>\n"

    /** PROPPATCH is accepted and its properties ignored: Teragram keeps no dead properties. */
    fun proppatch(href: String): String =
        "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<D:multistatus xmlns:D=\"DAV:\"><D:response><D:href>${escape(href)}</D:href>" +
            "<D:propstat><D:prop/><D:status>HTTP/1.1 200 OK</D:status></D:propstat></D:response></D:multistatus>\n"
}

package com.teragram.core.media

/** What a file is, for icons, filters, the Media and Photos views and previews. */
enum class FileKind { Folder, Video, Image, Audio, Pdf, Text, Archive, Document, Other }

object FileKinds {
    /** Pictures the app can draw itself; RAW and HEIC files stay in the Drive but not in Photos (D-044). */
    private val drawable = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp")

    fun previewable(name: String, mime: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return if (ext.isNotEmpty() && '.' in name) ext in drawable else mime.lowercase() in setOf("image/jpeg", "image/png", "image/gif", "image/webp", "image/bmp")
    }

    private val video = setOf("mp4", "m4v", "mov", "mkv", "webm", "avi", "ts", "m2ts", "wmv", "flv", "mpg", "mpeg", "3gp", "ogv")
    private val image = setOf("jpg", "jpeg", "png", "gif", "webp", "heic", "heif", "bmp", "tif", "tiff", "avif", "dng", "cr2", "nef", "arw", "raw")
    private val audio = setOf("mp3", "m4a", "aac", "flac", "wav", "ogg", "opus", "wma", "aiff")
    private val text = setOf("txt", "md", "csv", "json", "xml", "yaml", "yml", "log", "kt", "java", "js", "ts", "py", "html", "css", "sh", "toml", "ini", "srt", "ass", "vtt")
    private val archive = setOf("zip", "7z", "rar", "tar", "gz", "bz2", "xz", "zst", "dmg", "iso")
    private val document = setOf("doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "odp", "pages", "numbers", "key", "rtf", "epub")

    fun extension(name: String): String = name.substringAfterLast('.', "").lowercase().take(8)

    /** Formats whose tile shows a picture made from the file, with a type tag in a corner (D-064). */
    private val tagged = setOf("heic", "heif", "psd", "psb", "pdf", "ai", "svg")

    /** The tag a tile shows over this file's picture ("PSD"), or null for files without one. */
    fun typeTag(name: String): String? = extension(name).takeIf { '.' in name && it in tagged }?.uppercase()

    /** Files a tile tries to show a picture for: photos, videos, and the tagged formats (D-064). */
    fun thumbnailable(name: String, mime: String): Boolean =
        of(name, mime).let { it == FileKind.Image || it == FileKind.Video || it == FileKind.Pdf } || typeTag(name) != null

    fun of(name: String, mime: String, folder: Boolean = false): FileKind {
        if (folder) return FileKind.Folder
        val m = mime.lowercase()
        val ext = extension(name)
        return when {
            m.startsWith("video/") || ext in video -> FileKind.Video
            m.startsWith("image/") || ext in image -> FileKind.Image
            m.startsWith("audio/") || ext in audio -> FileKind.Audio
            m == "application/pdf" || ext == "pdf" -> FileKind.Pdf
            m.startsWith("text/") || ext in text -> FileKind.Text
            ext in archive -> FileKind.Archive
            ext in document -> FileKind.Document
            else -> FileKind.Other
        }
    }

    /** A best-effort MIME type for uploads, from the extension. */
    fun mimeFor(name: String): String = when (val ext = extension(name)) {
        "mp4", "m4v" -> "video/mp4"
        "mov" -> "video/quicktime"
        "mkv" -> "video/x-matroska"
        "webm" -> "video/webm"
        "avi" -> "video/x-msvideo"
        "ts", "m2ts" -> "video/mp2t"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "heic", "heif" -> "image/heic"
        "mp3" -> "audio/mpeg"
        "m4a", "aac" -> "audio/aac"
        "flac" -> "audio/flac"
        "wav" -> "audio/wav"
        "pdf" -> "application/pdf"
        "zip" -> "application/zip"
        "txt", "log", "md" -> "text/plain"
        "json" -> "application/json"
        else -> if (ext in text) "text/plain" else "application/octet-stream"
    }
}

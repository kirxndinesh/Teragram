package com.teragram.core.media

/** A playable video found in a Telegram chat (Phase 0: Saved Messages only). */
data class VideoItem(
    val chatId: Long,
    val messageId: Long,
    /** TDLib file id, valid for this session only. */
    val fileId: Int,
    val name: String,
    val sizeBytes: Long,
    val mimeType: String,
    val durationSeconds: Int,
    val width: Int,
    val height: Int,
)

/** "1.4 GB", "820 MB", "12 KB". */
fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble() / 1024
    var unit = 0
    while (value >= 1024 && unit < units.lastIndex) {
        value /= 1024
        unit++
    }
    val rounded = if (value >= 100) kotlin.math.round(value).toLong().toString() else (kotlin.math.round(value * 10) / 10.0).toString()
    return "$rounded ${units[unit]}"
}

/** "1:02:05" or "4:07". */
fun formatDuration(seconds: Int): String {
    if (seconds <= 0) return ""
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    val ss = s.toString().padStart(2, '0')
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:$ss" else "$m:$ss"
}

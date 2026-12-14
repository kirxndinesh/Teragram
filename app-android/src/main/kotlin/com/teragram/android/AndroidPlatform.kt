package com.teragram.android

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.teragram.core.media.FileKind
import com.teragram.core.telegram.TelegramFiles
import com.teragram.core.transfer.TransferPlatform
import java.io.File
import java.io.FileOutputStream

/** Android file handling for transfers: MediaStore Downloads and upload thumbnails. */
class AndroidTransferPlatform(private val context: Context) : TransferPlatform {

    /** Saves to Downloads/Teragram (TRF-7). Returns a content:// URI (or a path on Android 8–9). */
    override fun deliver(file: File, name: String, mime: String): String {
        // Names come from Telegram messages: no path separators, no leading dots ("..").
        val safe = name.replace(Regex("""[\\/:*?"<>|\u0000-\u001f]"""), "_").trim().trimStart('.').ifEmpty { "download" }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safe)
                put(MediaStore.Downloads.MIME_TYPE, mime.ifBlank { "application/octet-stream" })
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Teragram")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: error("Couldn't create the download")
            resolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out, 1 shl 20) } }
            resolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
            file.delete()
            return uri.toString()
        }
        @Suppress("DEPRECATION")
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Teragram").apply { mkdirs() }
        var target = File(dir, safe)
        var i = 1
        while (target.exists()) target = File(dir, "${safe.substringBeforeLast('.')} (${i++}).${safe.substringAfterLast('.', "")}".trimEnd('.'))
        file.copyTo(target)
        file.delete()
        return target.absolutePath
    }

    override fun thumbnail(source: File, kind: FileKind, out: File): TelegramFiles.Thumb? {
        val bitmap: Bitmap = when (kind) {
            FileKind.Image -> {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(source.path, bounds)
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 320) sample *= 2
                BitmapFactory.decodeFile(source.path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
            }
            FileKind.Video -> MediaMetadataRetriever().run {
                try {
                    setDataSource(source.path)
                    getFrameAtTime(2_000_000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } finally {
                    release()
                }
            } ?: return null
            else -> return null
        }
        val scale = minOf(1f, 320f / maxOf(bitmap.width, bitmap.height))
        val scaled = Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1), (bitmap.height * scale).toInt().coerceAtLeast(1), true)
        out.parentFile?.mkdirs()
        FileOutputStream(out).use { scaled.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        return TelegramFiles.Thumb(out.absolutePath, scaled.width, scaled.height)
    }

    companion object {
        /** Copies a picked document into the app's cache so TDLib can read it by path (spike answer: cache copy). */
        fun copyToCache(context: Context, uri: Uri): File? {
            val name = context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            } ?: uri.lastPathSegment ?: "file"
            val safe = name.replace(Regex("""[\\/:*?"<>|\u0000-\u001f]"""), "_")
            val dir = File(context.cacheDir, "uploads/${System.nanoTime()}").apply { mkdirs() }
            val target = File(dir, safe)
            return runCatching {
                context.contentResolver.openInputStream(uri)?.use { input -> target.outputStream().use { input.copyTo(it, 1 shl 20) } } ?: return null
                target
            }.getOrNull()
        }
    }
}

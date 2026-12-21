package com.teragram.ui.app

import androidx.compose.runtime.produceState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.teragram.core.app.DriveApi
import com.teragram.core.drive.Node
import com.teragram.core.media.FileKind
import com.teragram.core.media.FileKinds
import com.teragram.ui.platform.decodeImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.teragram.core.media.EmbeddedPreview
import com.teragram.ui.platform.decodeSvgBitmap
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File
import java.util.Collections

/**
 * Thumbnails for Drive items: Telegram's inline mini thumbnail at once (blurred), then the real
 * thumbnail once downloaded. Small images are decoded from the file itself. Cached in memory.
 */
object ThumbnailCache {
    private val cache: MutableMap<String, ImageBitmap> = Collections.synchronizedMap(
        object : LinkedHashMap<String, ImageBitmap>(256, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>) = size > 400
        },
    )
    private val missing: MutableSet<String> = Collections.synchronizedSet(HashSet())

    fun peek(key: String): ImageBitmap? = cache[key]

    /** Decrypted Vault photos held in memory; dropped when a Vault locks (VAULT_FORMAT.md §7). */
    private val vaultImages: MutableSet<String> = Collections.synchronizedSet(HashSet())

    fun forgetVaultImages() {
        synchronized(vaultImages) { vaultImages.forEach { cache.remove(it) }; vaultImages.clear() }
    }

    suspend fun mini(drive: DriveApi, node: Node): ImageBitmap? {
        val key = "m:${node.id}"
        cache[key]?.let { return it }
        val bytes = drive.media(node)?.miniThumbnail ?: return null
        return withContext(Dispatchers.Default) { decodeImageBitmap(bytes, 64) }?.also { cache[key] = it }
    }

    suspend fun full(drive: DriveApi, node: Node, maxDimension: Int, platform: AppPlatform? = null): ImageBitmap? {
        val key = "t:${node.id}:$maxDimension"
        cache[key]?.let { return it }
        if (key in missing) return null
        // A Vault photo has no thumbnail in Telegram: decrypt it in memory, if it's small enough.
        if (node.encrypted) {
            // PSD and Illustrator previews come from the file's start, decrypted in memory (D-064).
            if (FileKinds.extension(node.name) in EMBEDDED || FileKinds.extension(node.name) == "svg") {
                return made(drive, node, maxDimension, platform, key)?.also { cache[key] = it; vaultImages += key }
            }
            if (FileKinds.of(node.name, node.mime) != FileKind.Image) { missing += key; return null }
            val bytes = drive.readSmall(node, SMALL_IMAGE) ?: return null.also { missing += key }
            return withContext(Dispatchers.Default) { decodeImageBitmap(bytes, maxDimension) }?.also { cache[key] = it; vaultImages += key } ?: null.also { missing += key }
        }
        // A photo kept offline is decoded from the device, connection or not (OFF-2).
        if (FileKinds.of(node.name, node.mime) == FileKind.Image && node.size <= OFFLINE_DECODE_LIMIT) {
            drive.offlinePath(node)?.let { p ->
                withContext(Dispatchers.IO) { decodeImageBitmap(File(p).readBytes(), maxDimension) }?.let { cache[key] = it; return it }
            }
        }
        val media = drive.media(node)
        val fileId = media?.thumbnailFileId
            ?: if (FileKinds.of(node.name, node.mime) == FileKind.Image && node.size <= SMALL_IMAGE && node.parts.size == 1) media?.fileId else null
        if (fileId == null) {
            // No thumbnail in Telegram: make one from the file for PDF, PSD, AI and HEIC (D-064).
            return made(drive, node, maxDimension, platform, key)?.also { cache[key] = it }
        }
        val path = drive.downloadSmall(fileId) ?: return null
        return withContext(Dispatchers.IO) {
            decodeImageBitmap(File(path).readBytes(), maxDimension)
                // HEIC: Skia can't decode it on desktop; the system's tools can (D-064).
                ?: if (fileId == media?.fileId && FileKinds.extension(node.name) in SYSTEM_DECODED) gate.withPermit { platform?.systemPicture(path, maxDimension) } else null
        }?.also { cache[key] = it } ?: null.also { missing += key }
    }

    /**
     * A picture made from the file itself (D-064), two at a time so a folder of PDFs doesn't start a
     * hundred downloads at once. A file that can't give one is remembered; a read that failed (no
     * connection) is tried again next time.
     */
    private suspend fun made(drive: DriveApi, node: Node, maxDimension: Int, platform: AppPlatform?, key: String): ImageBitmap? = gate.withPermit {
        val ext = FileKinds.extension(node.name)
        val decode = { jpeg: ByteArray -> decodeImageBitmap(jpeg, maxDimension) }
        when {
            // SVG: drawn from the file itself, read whole (decrypted in memory for a Vault).
            ext == "svg" -> {
                val bytes = drive.readSmall(node, SVG_LIMIT) ?: return@withPermit null.also { if (node.size > SVG_LIMIT) missing += key }
                withContext(Dispatchers.Default) { decodeSvgBitmap(bytes, maxDimension) } ?: null.also { missing += key }
            }
            ext in EMBEDDED -> {
                val head = drive.readHead(node, EmbeddedPreview.HEAD_BYTES) ?: return@withPermit null
                val embedded = if (ext == "ai") EmbeddedPreview.xmp(head) else EmbeddedPreview.psd(head)
                withContext(Dispatchers.Default) { embedded?.let(decode) }
                    // An Illustrator file saved PDF-compatible draws as a PDF when it has no XMP preview.
                    ?: when {
                        // An Illustrator file saved PDF-compatible draws as a PDF when it has no XMP preview.
                        node.encrypted -> null.also { missing += key }
                        ext == "ai" && EmbeddedPreview.looksLikePdf(head) -> pdfPage(drive, node, maxDimension, platform, key)
                        // A PSD saved without its preview: the system's tools, when the file is small enough to fetch.
                        ext != "ai" -> systemPicture(drive, node, maxDimension, platform, key)
                        else -> null.also { missing += key }
                    }
            }
            FileKinds.of(node.name, node.mime) == FileKind.Pdf -> if (node.encrypted) null.also { missing += key } else pdfPage(drive, node, maxDimension, platform, key)
            ext in SYSTEM_DECODED && !node.encrypted -> systemPicture(drive, node, maxDimension, platform, key)
            else -> null.also { missing += key }
        }
    }

    private suspend fun systemPicture(drive: DriveApi, node: Node, maxDimension: Int, platform: AppPlatform?, key: String): ImageBitmap? {
        val path = wholeFile(drive, node) ?: return null.also { if (node.size > MADE_LIMIT || node.parts.size != 1) missing += key }
        return withContext(Dispatchers.IO) { decodeImageBitmap(File(path).readBytes(), maxDimension) ?: platform?.systemPicture(path, maxDimension) } ?: null.also { missing += key }
    }

    private suspend fun pdfPage(drive: DriveApi, node: Node, maxDimension: Int, platform: AppPlatform?, key: String): ImageBitmap? {
        if (platform == null) return null
        val path = wholeFile(drive, node) ?: return null.also { if (node.size > MADE_LIMIT || node.parts.size != 1) missing += key }
        return withContext(Dispatchers.IO) { runCatching { platform.openPdf(path)?.use { it.render(0, maxDimension) } }.getOrNull() } ?: null.also { missing += key }
    }

    /** The whole file on this device, for formats read in full; only single-part files up to [MADE_LIMIT]. */
    private suspend fun wholeFile(drive: DriveApi, node: Node): String? {
        drive.offlinePath(node)?.let { return it }
        if (node.size > MADE_LIMIT || node.parts.size != 1) return null
        return drive.media(node)?.fileId?.let { drive.downloadSmall(it) }
    }

    private val gate = Semaphore(2)
    private val EMBEDDED = setOf("psd", "psb", "ai")
    private val SYSTEM_DECODED = setOf("heic", "heif")

    /** PDFs and HEIC photos are read whole for a tile only up to this size; larger ones keep the icon. */
    private const val MADE_LIMIT = 40L * 1024 * 1024

    /** SVGs past this keep their icon: a tile isn't worth parsing a huge drawing for. */
    private const val SVG_LIMIT = 4L * 1024 * 1024

    private const val SMALL_IMAGE = 12L * 1024 * 1024
}

/**
 * TMDB pictures for Media (MED-11, D-043): a film's or show's backdrop, when the user turned posters
 * on and TMDB knows the title. Kept in memory here and on disk in core.
 */
object TmdbArtCache {
    private val cache: MutableMap<String, ImageBitmap> = Collections.synchronizedMap(
        object : LinkedHashMap<String, ImageBitmap>(64, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>) = size > 120
        },
    )

    fun key(node: Node, size: String) = "${com.teragram.core.media.EpisodeParser.parse(node.name)?.show ?: com.teragram.core.media.EpisodeParser.filmTitle(node.name)}|$size"

    fun peek(node: Node, size: String): ImageBitmap? = cache[key(node, size)]

    suspend fun backdrop(app: com.teragram.core.app.AppApi, node: Node, size: String, maxDimension: Int): ImageBitmap? {
        val key = key(node, size)
        cache[key]?.let { return it }
        val ep = com.teragram.core.media.EpisodeParser.parse(node.name)
        val title = ep?.show ?: com.teragram.core.media.EpisodeParser.filmTitle(node.name)
        val year = if (ep == null) com.teragram.core.media.EpisodeParser.year(node.name) else null
        val art = app.tmdbArt(title, year, show = ep != null) ?: return null
        val path = art.backdrop ?: art.poster ?: return null
        val bytes = app.tmdbImage(path, size) ?: return null
        return withContext(Dispatchers.Default) { decodeImageBitmap(bytes, maxDimension) }?.also { cache[key] = it }
    }
}

/** The TMDB backdrop for [node] when there is one, else [fallback] (the video's own frame). */
@Composable
fun MediaArt(app: com.teragram.core.app.AppApi, node: Node, size: String, maxDimension: Int, modifier: Modifier = Modifier, fallback: @Composable () -> Unit) {
    val keyOn = app.settings.collectAsState().value.let { it.tmdbPosters && app.tmdbBuiltIn }
    var art by remember(node.id, keyOn) { mutableStateOf(if (keyOn) TmdbArtCache.peek(node, size) else null) }
    LaunchedEffect(node.id, keyOn) { if (keyOn && art == null) art = runCatching { TmdbArtCache.backdrop(app, node, size, maxDimension) }.getOrNull() }
    val a = art
    if (a != null) Image(a, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier) else fallback()
}

/**
 * This picture turned clockwise by [degrees] (a photo's display rotation, D-044). The file itself is
 * never changed; only what's drawn.
 */
fun ImageBitmap.rotated(degrees: Int): ImageBitmap {
    val d = Math.floorMod(degrees, 360)
    if (d == 0) return this
    val swap = d == 90 || d == 270
    val out = ImageBitmap(if (swap) height else width, if (swap) width else height)
    androidx.compose.ui.graphics.Canvas(out).apply {
        translate(out.width / 2f, out.height / 2f)
        rotate(d.toFloat())
        drawImage(this@rotated, androidx.compose.ui.geometry.Offset(-width / 2f, -height / 2f), androidx.compose.ui.graphics.Paint())
    }
    return out
}

/** A thumbnail for [node], or [fallback] while there is none. */
@Composable
fun NodeThumbnail(drive: DriveApi, node: Node, modifier: Modifier = Modifier, maxDimension: Int = 320, focus: Boolean = false, fallback: @Composable () -> Unit) {
    val platform = LocalAppPlatform.current
    var full by remember(node.id, node.rotation) { mutableStateOf(ThumbnailCache.peek("t:${node.id}:$maxDimension")?.rotated(node.rotation)) }
    var mini by remember(node.id, node.rotation) { mutableStateOf(ThumbnailCache.peek("m:${node.id}")?.rotated(node.rotation)) }
    LaunchedEffect(node.id, node.rotation) {
        if (full == null) {
            mini = runCatching { ThumbnailCache.mini(drive, node) }.getOrNull()?.rotated(node.rotation)
            full = runCatching { ThumbnailCache.full(drive, node, maxDimension, platform) }.getOrNull()?.rotated(node.rotation)
        }
    }
    Box(modifier, contentAlignment = androidx.compose.ui.Alignment.Center) {
        when {
            full != null -> {
                val picture = full!!
                // Crop on the subject rather than the middle (D-049), worked out once per picture.
                val point by produceState(if (focus) FocusCache.peek(picture) else null, picture, focus) {
                    if (focus && value == null) value = withContext(Dispatchers.Default) { FocusCache.of(picture) }
                }
                Image(picture, contentDescription = null, contentScale = ContentScale.Crop, alignment = point?.let { FocusAlignment(it.first, it.second) } ?: androidx.compose.ui.Alignment.Center, modifier = Modifier.fillMaxSize())
            }
            mini != null -> Image(mini!!, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().blur(com.teragram.ui.theme.Tg.space.space8))
            else -> fallback()
        }
    }
}

/** Offline photos up to this size are decoded straight from disk for the lightbox. */
private const val OFFLINE_DECODE_LIMIT = 60L * 1024 * 1024

/** Where each picture's subject is (D-049), so crops keep faces in view. Keyed by the decoded picture. */
private object FocusCache {
    private const val SAMPLE = 64
    private val cache = Collections.synchronizedMap(java.util.WeakHashMap<ImageBitmap, Pair<Float, Float>>())

    fun peek(picture: ImageBitmap): Pair<Float, Float>? = cache[picture]

    fun of(picture: ImageBitmap): Pair<Float, Float> = cache.getOrPut(picture) {
        val scale = SAMPLE.toFloat() / maxOf(picture.width, picture.height)
        val w = (picture.width * scale).toInt().coerceAtLeast(3)
        val h = (picture.height * scale).toInt().coerceAtLeast(3)
        val small = ImageBitmap(w, h)
        androidx.compose.ui.graphics.Canvas(small).drawImageRect(
            picture, dstSize = androidx.compose.ui.unit.IntSize(w, h),
            srcSize = androidx.compose.ui.unit.IntSize(picture.width, picture.height),
            paint = androidx.compose.ui.graphics.Paint().apply { filterQuality = androidx.compose.ui.graphics.FilterQuality.Low },
        )
        val px = IntArray(w * h)
        small.readPixels(px, 0, 0, w, h)
        com.teragram.core.media.FocalPoint.of(px, w, h)
    }
}

/** Places a cropped picture so the point (fx, fy) of it sits as near the middle as the edges allow. */
private class FocusAlignment(private val fx: Float, private val fy: Float) : androidx.compose.ui.Alignment {
    override fun align(size: androidx.compose.ui.unit.IntSize, space: androidx.compose.ui.unit.IntSize, layoutDirection: androidx.compose.ui.unit.LayoutDirection): androidx.compose.ui.unit.IntOffset {
        fun axis(content: Int, room: Int, f: Float): Int =
            if (content <= room) (room - content) / 2 else (room / 2f - f * content).toInt().coerceIn(room - content, 0)
        return androidx.compose.ui.unit.IntOffset(axis(size.width, space.width, fx), axis(size.height, space.height, fy))
    }
}

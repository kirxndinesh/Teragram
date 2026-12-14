package com.teragram.ui.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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

    suspend fun full(drive: DriveApi, node: Node, maxDimension: Int): ImageBitmap? {
        val key = "t:${node.id}:$maxDimension"
        cache[key]?.let { return it }
        if (key in missing) return null
        // A Vault photo has no thumbnail in Telegram: decrypt it in memory, if it's small enough.
        if (node.encrypted) {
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
            missing += key
            return null
        }
        val path = drive.downloadSmall(fileId) ?: return null
        return withContext(Dispatchers.IO) { decodeImageBitmap(File(path).readBytes(), maxDimension) }?.also { cache[key] = it }
            ?: null.also { missing += key }
    }

    private const val SMALL_IMAGE = 12L * 1024 * 1024
}

/** A thumbnail for [node], or [fallback] while there is none. */
@Composable
fun NodeThumbnail(drive: DriveApi, node: Node, modifier: Modifier = Modifier, maxDimension: Int = 320, fallback: @Composable () -> Unit) {
    var full by remember(node.id) { mutableStateOf(ThumbnailCache.peek("t:${node.id}:$maxDimension")) }
    var mini by remember(node.id) { mutableStateOf(ThumbnailCache.peek("m:${node.id}")) }
    LaunchedEffect(node.id) {
        if (full == null) {
            mini = runCatching { ThumbnailCache.mini(drive, node) }.getOrNull()
            full = runCatching { ThumbnailCache.full(drive, node, maxDimension) }.getOrNull()
        }
    }
    Box(modifier, contentAlignment = androidx.compose.ui.Alignment.Center) {
        when {
            full != null -> Image(full!!, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            mini != null -> Image(mini!!, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().blur(com.teragram.ui.theme.Tg.space.space8))
            else -> fallback()
        }
    }
}

/** Offline photos up to this size are decoded straight from disk for the lightbox. */
private const val OFFLINE_DECODE_LIMIT = 60L * 1024 * 1024

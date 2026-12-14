package com.teragram.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Images
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import com.teragram.core.drive.Node
import com.teragram.core.media.FileKind
import com.teragram.core.media.MediaLibrary
import com.teragram.ui.components.MiddleText
import com.teragram.ui.app.NodeThumbnail
import com.teragram.ui.app.ScreenContext
import com.teragram.ui.app.formatCount
import com.teragram.ui.app.ThumbnailCache
import com.teragram.ui.components.EmptyState
import com.teragram.ui.components.FileGlyph
import com.teragram.ui.components.PageHeader
import com.teragram.ui.components.TgIconButton
import com.teragram.ui.platform.decodeImageBitmap
import com.teragram.ui.res.*
import com.teragram.ui.theme.TheatreTheme
import com.teragram.ui.theme.Tg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy").withZone(ZoneId.systemDefault())

/** Photos (PHO-1): every photo in the Drive as a timeline grouped by month. */
@Composable
fun PhotosScreen(ctx: ScreenContext) {
    val state by ctx.drive.state.collectAsState()
    val photos = remember(state) { MediaLibrary.from(state).photos }
    var open by remember { mutableStateOf<Node?>(null) }
    Column(Modifier.fillMaxSize().padding(horizontal = Tg.space.spaceInsetXl)) {
        PageHeader(stringResource(Res.string.nav_photos), subtitle = if (photos.isEmpty()) null else pluralStringResource(Res.plurals.photos_count, photos.size, formatCount(photos.size)), modifier = Modifier.padding(top = Tg.space.spaceStackLg))
        if (photos.isEmpty()) {
            EmptyState(Lucide.Images, stringResource(Res.string.photos_empty_title), stringResource(Res.string.photos_empty_body))
            return@Column
        }
        val earlier = stringResource(Res.string.photos_earlier)
        val byMonth = photos.groupBy { if (it.addedAt > 0) monthFormat.format(Instant.ofEpochMilli(it.addedAt)) else earlier }
        val openLabel = stringResource(Res.string.photos_open)
        LazyVerticalGrid(
            GridCells.Adaptive(Tg.space.space96 + Tg.space.space32), Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = Tg.space.spaceSectionSm),
            horizontalArrangement = Arrangement.spacedBy(Tg.space.space4), verticalArrangement = Arrangement.spacedBy(Tg.space.space4),
        ) {
            byMonth.forEach { (month, items) ->
                item(key = "h:$month", span = { GridItemSpan(maxLineSpan) }) {
                    Text(month, style = Tg.type.titleMd, color = Tg.colors.textPrimary, modifier = Modifier.padding(top = Tg.space.spaceStackLg, bottom = Tg.space.spaceStackSm))
                }
                items(items, key = { it.id }) { p ->
                    NodeThumbnail(
                        ctx.drive, p,
                        Modifier.aspectRatio(1f).clip(RoundedCornerShape(Tg.space.radiusNested)).background(Tg.colors.surfaceSunken)
                            // APP-5: a photo tile is a button named after its photo.
                            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = openLabel) { open = p }
                            .semantics { contentDescription = p.name },
                    ) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { FileGlyph(FileKind.Image, Tg.space.sizeControlMd) } }
                }
            }
        }
    }
    open?.let { PhotoViewer(ctx, photos, it) { open = null } }
}

/** The lightbox (PHO-2): full photo, previous/next by button or arrow keys, download. */
@Composable
fun PhotoViewer(ctx: ScreenContext, photos: List<Node>, start: Node, onClose: () -> Unit) {
    var index by remember { mutableStateOf(photos.indexOfFirst { it.id == start.id }.coerceAtLeast(0)) }
    val node = photos.getOrNull(index) ?: start
    var image by remember(node.id) { mutableStateOf<ImageBitmap?>(null) }
    var loading by remember(node.id) { mutableStateOf(true) }
    LaunchedEffect(node.id) {
        loading = true
        image = ThumbnailCache.full(ctx.drive, node, 640)
        if (node.parts.size == 1 && node.size <= FULL_LIMIT) {
            val fileId = ctx.drive.media(node)?.fileId
            val path = fileId?.let { ctx.drive.downloadSmall(it) }
            val full = path?.let { withContext(Dispatchers.IO) { decodeImageBitmap(File(it).readBytes(), 2560) } }
            if (full != null) image = full
        }
        loading = false
    }
    val focus = remember { FocusRequester() }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        TheatreTheme {
            Box(
                Modifier.fillMaxSize().background(Tg.colors.surfaceSunken).focusRequester(focus).focusable().onKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
                    when (e.key) {
                        Key.DirectionLeft -> { if (index > 0) index--; true }
                        Key.DirectionRight -> { if (index < photos.lastIndex) index++; true }
                        Key.Escape -> { onClose(); true }
                        else -> false
                    }
                },
            ) {
                LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
                image?.let { Image(it, node.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(Tg.space.spaceSectionSm)) }
                if (image == null && loading) CircularProgressIndicator(color = Tg.colors.textPrimary, modifier = Modifier.align(Alignment.Center))
                if (image == null && !loading) Text(stringResource(Res.string.photos_cant_preview), style = Tg.type.bodyMd, color = Tg.colors.textSecondary, modifier = Modifier.align(Alignment.Center))
                Row(
                    Modifier.fillMaxWidth().align(Alignment.TopCenter).background(Tg.colors.overlayScrim).padding(Tg.space.spaceInsetSm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).padding(horizontal = Tg.space.spaceInsetSm)) {
                        MiddleText(node.name, style = Tg.type.titleSm, color = Tg.colors.textPrimary)
                        Text(stringResource(Res.string.photos_position, formatCount(index + 1), formatCount(photos.size), node.facts()), style = Tg.type.bodySm, color = Tg.colors.textSecondary)
                    }
                    TgIconButton(Lucide.Download, stringResource(Res.string.common_download), { ctx.scope.launch { ctx.transfers.download(node); ctx.say(Res.string.preview_downloading, node.name) } }, tint = Tg.colors.iconDefault)
                    TgIconButton(Lucide.X, stringResource(Res.string.common_close), onClose, tint = Tg.colors.iconDefault)
                }
                if (index > 0) TgIconButton(Lucide.ChevronLeft, stringResource(Res.string.photos_previous), { index-- }, Modifier.align(Alignment.CenterStart).padding(Tg.space.spaceInsetSm))
                if (index < photos.lastIndex) TgIconButton(Lucide.ChevronRight, stringResource(Res.string.photos_next), { index++ }, Modifier.align(Alignment.CenterEnd).padding(Tg.space.spaceInsetSm))
            }
        }
    }
}

private const val FULL_LIMIT = 40L * 1024 * 1024

/** The text reader (PRV-2): small text and code files, read-only, monospace, with download. */
@Composable
fun TextPreview(ctx: ScreenContext, node: Node, onClose: () -> Unit) {
    var text by remember(node.id) { mutableStateOf<String?>(null) }
    var failed by remember(node.id) { mutableStateOf(false) }
    LaunchedEffect(node.id) {
        // Offline copy, Telegram, or a Vault file decrypted in memory: readSmall picks.
        text = ctx.drive.readSmall(node, TEXT_PREVIEW_LIMIT)?.let { b -> withContext(Dispatchers.Default) { b.decodeToString().take(200_000) } }
        failed = text == null
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Tg.colors.surfaceBase)) {
            Row(Modifier.fillMaxWidth().background(Tg.colors.surfaceNav).padding(Tg.space.spaceInsetSm), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(horizontal = Tg.space.spaceInsetSm)) {
                    MiddleText(node.name, style = Tg.type.titleSm, color = Tg.colors.textPrimary)
                    Text(node.facts(), style = Tg.type.bodySm, color = Tg.colors.textSecondary)
                }
                TgIconButton(Lucide.Download, stringResource(Res.string.common_download), { ctx.scope.launch { ctx.transfers.download(node); ctx.say(Res.string.preview_downloading, node.name) } })
                TgIconButton(Lucide.X, stringResource(Res.string.common_close), onClose)
            }
            when {
                text != null -> androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(
                        text!!, style = Tg.type.bodyMd, color = Tg.colors.textPrimary,
                        modifier = Modifier.fillMaxSize().androidxVerticalScroll().padding(Tg.space.spaceInsetLg),
                    )
                }
                failed -> Text(stringResource(Res.string.preview_text_cant_preview), style = Tg.type.bodyMd, color = Tg.colors.textSecondary, modifier = Modifier.padding(Tg.space.spaceInsetXl))
                else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Tg.colors.bgActionPrimary) }
            }
        }
    }
}

@Composable
private fun Modifier.androidxVerticalScroll(): Modifier = this.verticalScroll(androidx.compose.foundation.rememberScrollState())

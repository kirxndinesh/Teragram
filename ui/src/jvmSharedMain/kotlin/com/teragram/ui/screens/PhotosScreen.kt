package com.teragram.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import com.composables.icons.lucide.Image
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.Video
import com.teragram.ui.app.AppHead
import com.teragram.ui.app.CountFooter
import com.teragram.ui.app.Segmented
import com.teragram.ui.app.SpaceEmpty
import com.teragram.ui.components.ButtonKind
import com.teragram.ui.components.TgButton
import com.teragram.ui.theme.spaceTween
import ds.tokens.DsMotion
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
import com.composables.icons.lucide.Pin
import com.composables.icons.lucide.PinOff
import androidx.compose.ui.draw.blur
import com.teragram.ui.app.rotated
import com.composables.icons.lucide.RotateCw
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

/** Space draws 240 cells, then 480 more each time "Show more" is pressed. */
private const val FIRST_PAGE = 240
private const val NEXT_PAGE = 480

/** Space's photo cells zoom in a little on hover. */
private const val HOVER_ZOOM = 1.04f // od-ignore: Space's .p-cell:hover scale, no scale token fits

/**
 * Photos (PHO-1), laid out as Space's Photos app (D-038): a 60 dp bar with Photos and Videos, then
 * every picture (or video) in the Drive, newest first, grouped by month under sticky headings, in a
 * grid of square cells, with the count at the end.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PhotosScreen(ctx: ScreenContext) {
    val state by ctx.drive.state.collectAsState()
    var videos by rememberSaveable { mutableStateOf(false) }
    val settings by ctx.app.settings.collectAsState()
    val library = remember(state) { MediaLibrary.from(state) }
    val items = remember(library, videos, settings.photoHiddenFolders) {
        if (videos) library.videos.sortedByDescending { it.addedAt } else MediaLibrary.shownPhotos(state, library.photos, settings.photoHiddenFolders)
    }
    var open by remember { mutableStateOf<Node?>(null) }
    var limit by remember(videos) { mutableStateOf(FIRST_PAGE) }
    var refreshes by remember { mutableStateOf(0) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val phone = maxWidth < Tg.space.sizeBreakpointExpanded - Tg.space.space80
        Column(Modifier.fillMaxSize()) {
            AppHead(stringResource(Res.string.nav_photos), start = if (phone) Tg.space.spaceInsetSm + Tg.space.space2 else Tg.space.spaceInsetLg + Tg.space.space4) {
                Segmented(
                    listOf(Lucide.Image to stringResource(Res.string.photos_tab_photos), Lucide.Video to stringResource(Res.string.photos_tab_videos)),
                    if (videos) 1 else 0, labels = !phone, modifier = Modifier.padding(end = Tg.space.space4),
                ) { videos = it == 1 }
                TgIconButton(Lucide.RefreshCw, stringResource(Res.string.photos_refresh), { refreshes++ })
            }
            if (items.isEmpty()) {
                SpaceEmpty(
                    if (videos) Lucide.Video else Lucide.Image,
                    stringResource(if (videos) Res.string.photos_none_title_videos else Res.string.photos_none_title_photos),
                    stringResource(Res.string.photos_none_body),
                )
                return@Column
            }
            val earlier = stringResource(Res.string.photos_earlier)
            val shown = items.take(limit)
            val byMonth = shown.groupBy { if (it.addedAt > 0) monthFormat.format(Instant.ofEpochMilli(it.addedAt)) else earlier }
            val openLabel = stringResource(Res.string.photos_open)
            if (!videos) key(refreshes) {
                // Photos as a masonry wall (owner, D-044): each picture at its own shape, no headings.
                val gap = if (phone) Tg.space.space2 else Tg.space.space6
                androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid(
                    androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells.Adaptive(if (phone) Tg.space.sizePhotosCellPhone else Tg.space.sizePhotosCell + Tg.space.space48),
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = if (phone) Tg.space.space6 else Tg.space.spaceInsetLg + Tg.space.space4,
                        end = if (phone) Tg.space.space6 else Tg.space.spaceInsetLg + Tg.space.space4,
                        top = Tg.space.space4, bottom = Tg.space.spaceInsetLg + Tg.space.space4,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalItemSpacing = gap,
                ) {
                    items(shown.size, key = { shown[it].id }) { i -> val p = shown[i]; MasonryCell(ctx, p, phone, openLabel) { open = p } }
                    item(key = "footer", span = androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan.FullLine) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (items.size > limit) TgButton(
                                stringResource(Res.string.photos_show_more, formatCount(items.size - limit)), { limit += NEXT_PAGE },
                                kind = ButtonKind.Ghost, modifier = Modifier.padding(top = Tg.space.spaceInsetLg),
                            )
                            CountFooter(pluralStringResource(Res.plurals.photos_count_photos, items.size, formatCount(items.size)))
                        }
                    }
                }
            } else key(refreshes) {
                LazyVerticalGrid(
                    GridCells.Adaptive(if (phone) Tg.space.sizePhotosCellPhone else Tg.space.sizePhotosCell), Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = if (phone) Tg.space.space6 else Tg.space.spaceInsetLg + Tg.space.space4,
                        end = if (phone) Tg.space.space6 else Tg.space.spaceInsetLg + Tg.space.space4,
                        bottom = Tg.space.spaceInsetLg + Tg.space.space4,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(if (phone) Tg.space.space2 else Tg.space.space4),
                    verticalArrangement = Arrangement.spacedBy(if (phone) Tg.space.space2 else Tg.space.space4),
                ) {
                    byMonth.forEach { (month, group) ->
                        stickyHeader(key = "h:$month") { MonthHeading(month, group.size, phone) }
                        items(group, key = { it.id }) { p ->
                            PhotoCell(ctx, p, video = videos, phone = phone, label = openLabel) { if (videos) ctx.platform.play(p) else open = p }
                        }
                    }
                    item(key = "footer", span = { GridItemSpan(maxLineSpan) }) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (items.size > limit) TgButton(
                                stringResource(Res.string.photos_show_more, formatCount(items.size - limit)), { limit += NEXT_PAGE },
                                kind = ButtonKind.Ghost, modifier = Modifier.padding(top = Tg.space.spaceInsetLg),
                            )
                            CountFooter(pluralStringResource(if (videos) Res.plurals.photos_count_videos else Res.plurals.photos_count_photos, items.size, formatCount(items.size)))
                        }
                    }
                }
            }
        }
    }
    // Photos open in the preview window, like every file (owner, 2026-12-16).
    LaunchedEffect(open) { open?.let { ctx.preview(it, items); open = null } }
}

/** Space's month heading: 15 px semibold with the count in 13 px muted, pinned while its photos scroll. */
@Composable
private fun MonthHeading(month: String, count: Int, phone: Boolean) {
    Row(
        Modifier.fillMaxWidth().background(Tg.colors.surfaceBase)
            .padding(start = if (phone) Tg.space.space8 else Tg.space.space2, end = Tg.space.space2, top = Tg.space.spaceInsetLg, bottom = Tg.space.spaceInsetSm + Tg.space.space2)
            .semantics { heading() },
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(Tg.space.space4 + Tg.space.space2),
    ) {
        Text(month, style = Tg.type.titleSm, color = Tg.colors.textPrimary)
        Text(formatCount(count), style = Tg.type.labelMd, color = Tg.colors.textSecondary)
    }
}

/** Space's `.p-cell`: a square on a faint fill, 6 dp corners (2 on phones), the picture zooming 4% on hover. */
@Composable
private fun PhotoCell(ctx: ScreenContext, p: Node, video: Boolean, phone: Boolean, label: String, onOpen: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val zoom by animateFloatAsState(if (hovered) HOVER_ZOOM else 1f, spaceTween(DsMotion.durationLayerMs))
    Box(
        Modifier.aspectRatio(1f).clip(RoundedCornerShape(if (phone) Tg.space.radius2 else Tg.space.radius6)).background(Tg.colors.bgItemHover)
            // APP-5: a photo tile is a button named after its photo.
            .clickable(interaction, indication = null, role = Role.Button, onClickLabel = label, onClick = onOpen).hoverable(interaction)
            .semantics { contentDescription = p.name },
        contentAlignment = Alignment.Center,
    ) {
        NodeThumbnail(ctx.drive, p, Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom }) { Box(Modifier.fillMaxSize()) }
        if (video) Box(Modifier.size(Tg.space.space24 + Tg.space.space2).clip(CircleShape).background(Tg.colors.overlayScrim), contentAlignment = Alignment.Center) {
            Icon(Lucide.Play, null, tint = Tg.colors.surfaceToneIcon, modifier = Modifier.size(Tg.space.space12))
        }
    }
}

/** Each picture's shape once seen, so the wall doesn't jump when it scrolls back. */
private val photoShapes = java.util.concurrent.ConcurrentHashMap<String, Float>()

/** A masonry cell: the picture at its own shape (turned as the user set it), zooming 4% on hover. */
@Composable
private fun MasonryCell(ctx: ScreenContext, p: Node, phone: Boolean, label: String, onOpen: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val zoom by animateFloatAsState(if (hovered) HOVER_ZOOM else 1f, spaceTween(DsMotion.durationLayerMs))
    val shapeKey = "${p.id}:${p.rotation}"
    var image by remember(p.id, p.rotation) { mutableStateOf(ThumbnailCache.peek("t:${p.id}:480")?.rotated(p.rotation)) }
    var mini by remember(p.id, p.rotation) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(p.id, p.rotation) {
        if (image == null) {
            mini = runCatching { ThumbnailCache.mini(ctx.drive, p) }.getOrNull()?.rotated(p.rotation)
            image = runCatching { ThumbnailCache.full(ctx.drive, p, 480) }.getOrNull()?.rotated(p.rotation)
        }
    }
    val shown = image ?: mini
    if (shown != null && shown.height > 0) photoShapes[shapeKey] = (shown.width.toFloat() / shown.height).coerceIn(MIN_SHAPE, MAX_SHAPE)
    val ratio = photoShapes[shapeKey] ?: 1f
    Box(
        Modifier.fillMaxWidth().aspectRatio(ratio).clip(RoundedCornerShape(if (phone) Tg.space.radius2 else Tg.space.radius8)).background(Tg.colors.bgItemHover)
            .clickable(interaction, indication = null, role = Role.Button, onClickLabel = label, onClick = onOpen).hoverable(interaction)
            .semantics { contentDescription = p.name },
    ) {
        val m = Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom }
        when {
            image != null -> Image(image!!, null, contentScale = ContentScale.Crop, modifier = m)
            mini != null -> Image(mini!!, null, contentScale = ContentScale.Crop, modifier = m.blur(Tg.space.space8))
        }
    }
}

/** Very tall or wide pictures are cropped a little so one can't take over the wall. */
private const val MIN_SHAPE = 0.4f
private const val MAX_SHAPE = 2.6f

/** The lightbox (PHO-2): full photo, previous/next by button or arrow keys, download. */
@Composable
fun PhotoViewer(ctx: ScreenContext, photos: List<Node>, start: Node, chrome: ViewerChrome, onClose: () -> Unit) {
    var index by remember { mutableStateOf(photos.indexOfFirst { it.id == start.id }.coerceAtLeast(0)) }
    val node = photos.getOrNull(index) ?: start
    val settings by ctx.app.settings.collectAsState()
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
    run {
        TheatreTheme {
            Box(
                Modifier.fillMaxSize().background(Tg.colors.surfaceSunken).focusRequester(focus).focusable().onKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
                    when (e.key) {
                        Key.DirectionLeft -> { if (index > 0) index--; true }
                        Key.DirectionRight -> { if (index < photos.lastIndex) index++; true }
                        Key.Escape -> { onClose(); true }
                        Key.R -> { ctx.scope.launch { ctx.drive.submit(com.teragram.core.drive.Op.Rotate(node.id, node.rotation + 90)) }; true }
                        else -> false
                    }
                },
            ) {
                LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
                val turned = remember(image, node.rotation) { image?.rotated(node.rotation) }
                turned?.let { Image(it, node.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(Tg.space.spaceSectionSm)) }
                if (image == null && loading) CircularProgressIndicator(color = Tg.colors.textPrimary, modifier = Modifier.align(Alignment.Center))
                if (image == null && !loading) Text(stringResource(Res.string.photos_cant_preview), style = Tg.type.bodyMd, color = Tg.colors.textSecondary, modifier = Modifier.align(Alignment.Center))
                Box(Modifier.fillMaxWidth().align(Alignment.TopCenter)) {
                    ViewerBar(
                        node.name, stringResource(Res.string.photos_position, formatCount(index + 1), formatCount(photos.size), node.facts()),
                        chrome, onClose, background = Tg.colors.overlayScrim,
                    ) {
                    // D-044: turn a sideways photo; it stays turned everywhere, on every device.
                    TgIconButton(Lucide.RotateCw, stringResource(Res.string.photos_rotate), {
                        ctx.scope.launch { ctx.drive.submit(com.teragram.core.drive.Op.Rotate(node.id, node.rotation + 90)) }
                    }, tint = Tg.colors.iconDefault)
                    TgIconButton(Lucide.Download, stringResource(Res.string.common_download), { ctx.scope.launch { ctx.transfers.download(node); ctx.say(Res.string.preview_downloading, node.name) } }, tint = Tg.colors.iconDefault)
                    // The Home Photos card shows this one photo instead of the slideshow (owner, 2026-12-16).
                    val onHome = settings.homePhoto == node.id
                    TgIconButton(
                        if (onHome) Lucide.PinOff else Lucide.Pin, stringResource(if (onHome) Res.string.photos_unpin_home else Res.string.photos_pin_home),
                        { ctx.app.updateSettings { it.copy(homePhoto = if (onHome) "" else node.id) } }, tint = if (onHome) Tg.colors.textPrimary else Tg.colors.iconDefault,
                    )
                    }
                }
                // Each arrow sits in its own aligned Box: TgIconButton's tooltip wrapper doesn't pass an
                // align() through, and both arrows landed on the title in the top-left corner (owner, 2026-12-16).
                if (index > 0) Box(Modifier.align(Alignment.CenterStart).padding(Tg.space.spaceInsetSm)) {
                    TgIconButton(Lucide.ChevronLeft, stringResource(Res.string.photos_previous), { index-- }, tint = Tg.colors.textPrimary)
                }
                if (index < photos.lastIndex) Box(Modifier.align(Alignment.CenterEnd).padding(Tg.space.spaceInsetSm)) {
                    TgIconButton(Lucide.ChevronRight, stringResource(Res.string.photos_next), { index++ }, tint = Tg.colors.textPrimary)
                }
            }
        }
    }
}

private const val FULL_LIMIT = 40L * 1024 * 1024

/** The text reader (PRV-2): small text and code files, read-only, monospace, with download. */
@Composable
fun TextPreview(ctx: ScreenContext, node: Node, chrome: ViewerChrome, onClose: () -> Unit) {
    var text by remember(node.id) { mutableStateOf<String?>(null) }
    var failed by remember(node.id) { mutableStateOf(false) }
    LaunchedEffect(node.id) {
        // Offline copy, Telegram, or a Vault file decrypted in memory: readSmall picks.
        text = ctx.drive.readSmall(node, TEXT_PREVIEW_LIMIT)?.let { b -> withContext(Dispatchers.Default) { b.decodeToString().take(200_000) } }
        failed = text == null
    }
    run {
        Column(Modifier.fillMaxSize().background(Tg.colors.surfaceBase)) {
            ViewerBar(node.name, node.facts(), chrome, onClose, background = Tg.colors.surfaceNav) {
                TgIconButton(Lucide.Download, stringResource(Res.string.common_download), { ctx.scope.launch { ctx.transfers.download(node); ctx.say(Res.string.preview_downloading, node.name) } })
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

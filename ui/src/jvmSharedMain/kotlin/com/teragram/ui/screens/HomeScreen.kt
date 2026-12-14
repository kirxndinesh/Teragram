package com.teragram.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.VerticalDivider
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.Folder
import com.composables.icons.lucide.FolderLock
import com.composables.icons.lucide.Plus
import com.teragram.core.drive.NodeIds
import com.teragram.ui.components.MiddleText
import com.teragram.ui.components.icon
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Ellipsis
import com.composables.icons.lucide.Import
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.Upload
import com.teragram.core.drive.DriveState
import com.teragram.core.drive.Node
import com.teragram.core.drive.Op
import com.teragram.core.media.FileKind
import com.teragram.core.media.MediaLibrary
import com.teragram.core.media.formatBytes
import com.teragram.core.media.formatDuration
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Rect
import com.teragram.ui.app.NodeThumbnail
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.teragram.ui.app.LocalWideLayout
import com.teragram.ui.app.ScreenContext
import com.teragram.ui.app.Section
import com.teragram.ui.app.formatCount
import com.teragram.ui.components.ButtonKind
import com.teragram.ui.components.EmptyState
import com.teragram.ui.components.FileGlyph
import com.teragram.ui.components.PageHeader
import com.teragram.ui.components.Panel
import com.teragram.ui.components.ProgressLine
import com.teragram.ui.components.SectionTitle
import com.teragram.ui.components.TgButton
import com.teragram.ui.components.TgIconButton
import com.teragram.ui.components.label
import com.teragram.ui.components.softShadow
import com.teragram.ui.res.*
import com.teragram.ui.components.FolderIcon
import com.teragram.ui.theme.Tg
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What the files section lists. Starred and Offline cover every kind, since nowhere else lists them. */
private enum class FileTab(val label: StringResource) {
    Recent(Res.string.home_tab_recent),
    Starred(Res.string.home_tab_starred),
    Offline(Res.string.home_tab_offline),
}

/** How many starred or offline files Home lists; Search reaches the rest by name. */
private const val LIST_LIMIT = 50

/**
 * Home (DRV-10), D-031: folders drawn as tinted folders with their newest pictures peeking out,
 * then the newest photos and videos as cards, then the newest other files as a table (a list on
 * phones). Each section shows a few and links to the screen that holds the rest.
 */
@Composable
fun HomeScreen(ctx: ScreenContext) {
    val state by ctx.drive.state.collectAsState()
    val transfers by ctx.transfers.items.collectAsState()
    var photo by remember { mutableStateOf<Node?>(null) }
    var importing by remember { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf(FileTab.Recent) }
    val offline by ctx.drive.offline.collectAsState()

    val files = remember(state) { state.nodes.values.filter { !it.folder && it.parts.isNotEmpty() && !state.isTrashed(it.id) } }
    val newest = remember(files) { files.sortedByDescending { it.addedAt } }
    val media = remember(newest) { newest.filter { it.kind() == FileKind.Image || it.kind() == FileKind.Video } }
    val others = remember(newest) { newest.filter { it.kind() != FileKind.Image && it.kind() != FileKind.Video } }
    val folders = remember(state) { folderBoards(state) }
    val library = remember(state) { MediaLibrary.from(state) }
    val photos = library.photos
    val watching = library.continueWatching.firstOrNull()
    val active = transfers.filter { it.active }

    var naming by remember { mutableStateOf(false) }

    val onWash = LocalWideLayout.current
    CompositionLocalProvider(LocalOnWash provides onWash) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val phone = maxWidth < Tg.space.sizeBreakpointMedium
        val table = maxWidth >= Tg.space.sizeBreakpointExpanded
        // Buttons go under the title when they would squeeze it: on phones, and with large text.
        val stackActions = phone || maxWidth < Tg.space.sizeBreakpointExpanded * LocalDensity.current.fontScale
        val inner = maxWidth - if (onWash) Tg.space.space0 else Tg.space.spaceInsetXl * 2
        // Folder and media cards are about 200 dp wide; a phone always gets two folder columns.
        val folderColumns = if (phone) 2 else ((inner + Tg.space.spaceInlineMd) / (Tg.space.space96 * 2 + Tg.space.spaceInlineMd)).toInt().coerceAtLeast(2)
        val mediaColumns = ((inner + Tg.space.spaceInlineMd) / (Tg.space.space96 * 2 + Tg.space.spaceInlineMd)).toInt().coerceAtLeast(2)

        Row(Modifier.fillMaxSize()) {
        // On the wash (style 5, beside the sidebar) the cards line up with the search bar above them.
        LazyColumn(
            Modifier.weight(1f).fillMaxHeight(),
            contentPadding = if (onWash) PaddingValues(bottom = Tg.space.spaceInsetXl) else PaddingValues(Tg.space.spaceInsetXl),
        ) {
            item("header") {
                Column {
                    val actions: @Composable () -> Unit = { HomeActions(ctx, importing) { importing = it } }
                    // The storage card carries the totals once there is anything (style 5); an empty drive keeps them here.
                    PageHeader(
                        stringResource(Res.string.nav_home),
                        subtitle = if (files.isEmpty()) pluralStringResource(Res.plurals.home_totals, files.size, formatCount(files.size), formatBytes(0)) else null,
                    ) { if (!stackActions) actions() }
                    if (stackActions) actions()
                }
            }
            // Transfers in one quiet line (the rail's badge has the count).
            if (active.isNotEmpty() && !onWash) item("transfers") {
                Panel(Modifier.fillMaxWidth().padding(top = Tg.space.spaceStackMd).clip(RoundedCornerShape(Tg.space.radiusContainer - Tg.space.spaceInsetSm)).clickable(role = Role.Button) { ctx.navigate(Section.Transfers) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { TransferLine(active.first()) }
                        if (active.size > 1) Text(
                            pluralStringResource(Res.plurals.home_more_transfers, active.size - 1, formatCount(active.size - 1)),
                            style = Tg.type.labelLg, color = Tg.colors.textSecondary, modifier = Modifier.padding(start = Tg.space.spaceInlineMd),
                        )
                    }
                }
            }
            if (files.isEmpty() && folders.isEmpty()) {
                item("empty") { EmptyState(Lucide.Upload, stringResource(Res.string.home_empty_title), stringResource(Res.string.home_empty_body)) }
                return@LazyColumn
            }

            // Style 5: the blue storage card, and beside it (below on phones) the film you were watching.
            if (files.isNotEmpty()) item("overview") {
                val total = files.sumOf { it.size }
                if (phone) Column(Modifier.padding(top = Tg.space.spaceStackMd), verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackMd)) {
                    StorageCard(files.size, total, folders, compact = true, Modifier.fillMaxWidth())
                    watching?.let { ContinueCard(ctx, it, compact = true, Modifier.fillMaxWidth()) }
                } else Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(top = Tg.space.spaceStackMd),
                    horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineMd),
                ) {
                    // With large system text the card gives the drawing's room to the words.
                    StorageCard(files.size, total, folders, compact = LocalDensity.current.fontScale > LARGE_TEXT_SCALE, Modifier.weight(OVERVIEW_STORAGE_WEIGHT).fillMaxHeight())
                    // On the wash the newest files sit beside it, and the film moves below the folders.
                    if (onWash) RecentCard(ctx, newest.take(RECENT_ROWS), Modifier.weight(1f).fillMaxHeight()) { photo = it }
                    else watching?.let { ContinueCard(ctx, it, compact = false, Modifier.weight(1f).fillMaxHeight()) }
                }
            }

            if (phone) {
                // A phone gets two columns of folder cards, the first one a card for a new folder: three rows in all.
                item("folders-title") { SectionTitle(stringResource(Res.string.home_folders)) { if (folders.isNotEmpty()) SeeAll { ctx.navigate(Section.Drive) } } }
                val cells: List<Board?> = listOf<Board?>(null) + folders.take(5)
                items(cells.chunked(2), key = { row -> "f-" + (row.first()?.folder?.id ?: "new") }) { row ->
                    GridRow(row, 2) { b -> if (b == null) NewFolderTile { naming = true } else FolderCard(ctx, b) }
                }
            } else if (folders.isNotEmpty()) {
                item("folders-title") { SectionTitle(stringResource(Res.string.home_folders)) { SeeAll { ctx.navigate(Section.Drive) } } }
                // One row: the rest is one click away in Drive or the tree.
                items(listOf(folders.take(folderColumns)), key = { row -> "f-" + row.first().folder.id }) { row ->
                    GridRow(row, folderColumns) { b -> FolderCard(ctx, b) }
                }
            }

            if (onWash && (watching != null || photos.isNotEmpty())) item("moments") {
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(top = Tg.space.spaceStackXl),
                    horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineMd),
                ) {
                    watching?.let { ContinueCard(ctx, it, compact = false, Modifier.weight(OVERVIEW_STORAGE_WEIGHT).fillMaxHeight()) }
                    if (photos.isNotEmpty()) LatestPhotosCard(ctx, state, photos, Modifier.weight(1f).fillMaxHeight())
                }
            }

            // On the wash the photos card above stands for this section.
            if (media.isNotEmpty() && !onWash) {
                item("media-title") { SectionTitle(stringResource(Res.string.home_media)) { SeeAll { ctx.navigate(Section.Photos) } } }
                if (phone) item("media-row") {
                    // A phone scrolls them sideways, so the files below stay in reach.
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineMd)) {
                        items(media.take(12), key = { it.id }) { n ->
                            MediaCard(ctx, state, n, Modifier.width(Tg.space.space96 * 2)) { ctx.open(n) { photo = it } }
                        }
                    }
                } else items(media.take(mediaColumns * 2).chunked(mediaColumns), key = { row -> "m-" + row.first().id }) { row ->
                    GridRow(row, mediaColumns) { n -> MediaCard(ctx, state, n, Modifier.fillMaxWidth()) { ctx.open(n) { photo = it } } }
                }
            }

            // Files: the newest documents and other files, or every starred or offline file (any kind).
            val listed = when (tab) {
                FileTab.Recent -> others.take(8)
                FileTab.Starred -> newest.filter { it.starred }.take(LIST_LIMIT)
                FileTab.Offline -> newest.filter { it.id in offline }.take(LIST_LIMIT)
            }
            item("files-title") {
                Column {
                    SectionTitle(stringResource(Res.string.home_files)) { if (tab == FileTab.Recent && others.isNotEmpty()) SeeAll { ctx.navigate(Section.Drive) } }
                    Row(Modifier.padding(bottom = Tg.space.spaceStackSm), horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm)) {
                        FileTab.entries.forEach { t -> TgButton(stringResource(t.label), { tab = t }, kind = if (t == tab) ButtonKind.Primary else ButtonKind.Ghost) }
                    }
                }
            }
            if (listed.isEmpty()) item("files-empty") {
                Text(
                    stringResource(when (tab) { FileTab.Recent -> Res.string.home_files_empty; FileTab.Starred -> Res.string.home_starred_empty; FileTab.Offline -> Res.string.home_offline_empty }),
                    style = Tg.type.bodyMd, color = Tg.colors.textSecondary, modifier = Modifier.padding(vertical = Tg.space.spaceStackMd),
                )
            } else if (table) {
                // One bordered box with a shaded header row, like a spreadsheet.
                item("files-table") {
                    val shape = RoundedCornerShape(Tg.space.radiusNested)
                    Column(Modifier.fillMaxWidth().clip(shape).background(if (onWash) Tg.colors.surfaceRaised else Color.Transparent).border(Tg.space.borderWidthDefault, Tg.colors.borderSubtle, shape)) {
                        TableHeader()
                        listed.forEachIndexed { i, n ->
                            if (i > 0) HorizontalDivider(color = Tg.colors.borderSeparator)
                            TableRow(ctx, state, n) { ctx.open(n) { photo = it } }
                        }
                    }
                }
            } else items(listed, key = { "r-" + it.id }) { n ->
                FileRow(ctx, n, subtitle = listOf(formatBytes(n.size), formatDate(n.addedAt)).filter { it.isNotEmpty() }.joinToString(", "), onClick = { ctx.open(n) { photo = it } })
            }
        }
        }
    }
    }
    photo?.let { p -> Preview(ctx, p, photos) { photo = null } }
    if (naming) NameDialog(stringResource(Res.string.drive_new_folder), "", stringResource(Res.string.drive_create), { naming = false }) { name ->
        naming = false
        ctx.scope.launch { ctx.drive.submit(Op.CreateFolder(NodeIds.new(), DriveState.ROOT, name)) }
    }
}

/** One row of an even grid: [columns] equal cells, the last row padded so cells keep their width. */
@Composable
private fun <T> GridRow(row: List<T>, columns: Int, modifier: Modifier = Modifier.padding(bottom = Tg.space.spaceStackLg), cell: @Composable (T) -> Unit) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineMd)) {
        row.forEach { Box(Modifier.weight(1f)) { cell(it) } }
        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun SeeAll(onClick: () -> Unit) = TgButton(stringResource(Res.string.home_see_all), onClick, kind = ButtonKind.Ghost)

// ---- Folders ----

/** A folder, what's in it (files at every level, and their bytes) and its latest change, for its card. */
private class Board(val folder: Node, val count: Int, val bytes: Long, val latest: Long)

private fun folderBoards(state: DriveState): List<Board> {
    val visible = state.nodes.values.filter { it.trashedAt == null }
    val byParent = visible.groupBy { it.parent }
    return state.children(DriveState.ROOT).filter { it.folder && it.trashedAt == null }.map { folder ->
        // Walk the folder (bounded) for its files and the latest change.
        val queue = ArrayDeque(listOf(folder.id))
        var count = 0
        var bytes = 0L
        var latest = 0L
        var seen = 0
        while (queue.isNotEmpty() && seen++ < 5_000) {
            for (c in byParent[queue.removeFirst()].orEmpty()) {
                if (c.folder) { queue.add(c.id); continue }
                count++
                bytes += c.size
                latest = maxOf(latest, c.addedAt)
            }
        }
        Board(folder, count, bytes, maxOf(latest, folder.addedAt))
    }.sortedWith(compareByDescending<Board> { it.count > 0 || it.folder.vault != null }.thenByDescending { it.latest })
    // Folders with something in them (and Vaults) first, newest change first; empty ones last.
}

/** From this system text scale up, the storage card drops its folder drawing. */
private const val LARGE_TEXT_SCALE = 1.3f

/** How much wider the storage card is than the card beside it. */
private const val OVERVIEW_STORAGE_WEIGHT = 1.2f

/** How many folders the storage card names in its breakdown; the rest share one "Other" segment. */
private const val BREAKDOWN_FOLDERS = 3

/**
 * Style 5's signature: the accent card with everything in your Telegram, a bar split by the
 * biggest folders, and (on wide screens) a stack of folders drawn in the accent's pale steps.
 * Only folders with bytes get a segment, so an empty folder never asks the bar for a zero weight.
 */
@Composable
private fun StorageCard(files: Int, total: Long, folders: List<Board>, compact: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(Tg.space.radiusContainer)
    val on = Tg.colors.textOnAccent
    val unlocked = folders.filter { it.folder.vault == null && it.bytes > 0 }.sortedByDescending { it.bytes }
    val named = unlocked.take(BREAKDOWN_FOLDERS)
    val other = (total - named.sumOf { it.bytes }).coerceAtLeast(0)
    val segments = named.map { it.folder.name to it.bytes } + if (other > 0) listOf(stringResource(Res.string.home_storage_other) to other) else emptyList()
    // White steps over the blue, in both modes (owner: the text inside the blue card stays white).
    val fills = listOf(on, on.copy(alpha = 0.7f), on.copy(alpha = 0.5f), on.copy(alpha = 0.35f))
    Box(modifier.clip(shape).background(Tg.colors.bgAccentBold)) {
        if (!compact) FolderStack(Modifier.align(Alignment.BottomEnd).offset(x = -Tg.space.space32, y = Tg.space.spaceInsetLg).width(Tg.space.space96 + Tg.space.space64).height(Tg.space.space96 + Tg.space.space32))
        Column(
            Modifier.fillMaxWidth(if (compact) 1f else STORAGE_TEXT_SHARE).padding(Tg.space.spaceInsetXl),
            verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackXs),
        ) {
            Text(stringResource(Res.string.home_storage_title), style = Tg.type.labelLg, color = on)
            // Never cut (break-ui): with large text the unit wraps under the number.
            Text(formatBytes(total), style = (if (compact) Tg.type.headlineSm else Tg.type.headlineMd).copy(fontFeatureSettings = "tnum"), color = on)
            Text(pluralStringResource(Res.plurals.home_storage_files, files, formatCount(files)), style = Tg.type.bodyMd.copy(fontFeatureSettings = "tnum"), color = on)
            if (total > 0 && segments.isNotEmpty()) {
                Row(
                    Modifier.padding(top = Tg.space.spaceStackLg).fillMaxWidth().height(Tg.space.space8),
                    horizontalArrangement = Arrangement.spacedBy(Tg.space.space2),
                ) {
                    segments.forEachIndexed { i, (_, bytes) ->
                        val share = bytes.toFloat() / total
                        if (share > 0f) Box(Modifier.weight(share).fillMaxHeight().clip(RoundedCornerShape(Tg.space.radiusFull)).background(fills[i % fills.size]))
                    }
                }
                FlowRow(
                    Modifier.padding(top = Tg.space.spaceStackSm),
                    horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineMd),
                    verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackXs),
                ) {
                    segments.forEachIndexed { i, (name, bytes) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(Tg.space.space8).clip(CircleShape).background(fills[i % fills.size]))
                            Spacer(Modifier.width(Tg.space.spaceInlineXs))
                            // A long name shortens; its size always shows (break-ui).
                            Text(
                                name, style = Tg.type.bodySm, color = on,
                                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = Tg.space.space96 + Tg.space.space32),
                            )
                            Spacer(Modifier.width(Tg.space.spaceInlineXs))
                            Text(formatBytes(bytes), style = Tg.type.bodySm.copy(fontFeatureSettings = "tnum"), color = on, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** On wide screens the text keeps to this share of the storage card; the folder stack takes the rest. */
private const val STORAGE_TEXT_SHARE = 0.62f

/** How far each folder in the stack (back, middle, front) sits from the card's blue toward white. */
private val STACK_ALPHAS = listOf(0.4f, 0.65f, 0.88f)

/**
 * Three folders stacked back to front in white steps over the blue, drawn as one silhouette each
 * (tab and body joined, so no notch shows). The stack keeps clear of the card's rounded corner and
 * only runs off its bottom edge. Decoration, so screen readers skip it.
 */
@Composable
private fun FolderStack(modifier: Modifier) {
    val on = Tg.colors.textOnAccent
    val blue = Tg.colors.bgAccentBold
    val radius = Tg.space.radius20
    val tabRadius = Tg.space.radius12
    Canvas(modifier) {
        val w = size.width * 0.8f
        val h = size.height * 0.8f
        val stepX = size.width * 0.08f
        val stepY = size.height * 0.11f
        val r = radius.toPx()
        val tr = tabRadius.toPx()
        val tabW = w * 0.38f
        val tabH = h * 0.13f
        STACK_ALPHAS.forEachIndexed { i, alpha ->
            val x = size.width - w - stepX * i
            val y = stepY * i
            // Solid steps between the blue and white, so the layers never show through each other.
            val fill = lerp(blue, on, alpha)
            // The tab reaches down past the body's rounded corner, so the two read as one shape.
            drawPath(
                Path().apply {
                    addRoundRect(RoundRect(Rect(x, y, x + tabW, y + tabH + r), topLeft = CornerRadius(tr), topRight = CornerRadius(tr)))
                    addRoundRect(RoundRect(Rect(x, y + tabH, x + w, y + h), CornerRadius(r)))
                },
                fill,
            )
        }
    }
}

/**
 * The film or episode you were watching. Wide: "Continue watching", the picture beside its name and
 * time left, and Resume under them. Phone: one row, with Resume as a round button.
 */
@Composable
private fun ContinueCard(ctx: ScreenContext, node: Node, compact: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(Tg.space.radiusContainer)
    val left = ((node.durationMs - node.positionMs) / 1000).toInt().coerceAtLeast(0)
    val resume = stringResource(Res.string.media_resume)
    val picture: @Composable () -> Unit = {
        Box(
            Modifier.width(if (compact) Tg.space.space96 else Tg.space.space96 + Tg.space.space32).aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(Tg.space.radiusNested)).background(Tg.colors.bgNeutralSubtlePressed),
            contentAlignment = Alignment.Center,
        ) {
            NodeThumbnail(ctx.drive, node, Modifier.fillMaxSize(), maxDimension = 480) { FileGlyph(FileKind.Video, Tg.space.sizeControlMd) }
            if (node.durationMs > 0) ProgressLine(node.positionMs.toFloat() / node.durationMs, Modifier.align(Alignment.BottomCenter).fillMaxWidth())
        }
    }
    val words: @Composable (Modifier) -> Unit = { m ->
        Column(m, verticalArrangement = Arrangement.spacedBy(Tg.space.space2)) {
            Text(node.name.substringBeforeLast('.'), style = Tg.type.titleSm, color = Tg.colors.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (left > 0) Text(stringResource(Res.string.media_time_left, formatDuration(left)), style = Tg.type.bodySm.copy(fontFeatureSettings = "tnum"), color = Tg.colors.textSecondary)
        }
    }
    val base = modifier.clip(shape).background(cardFill(false)).clickable(role = Role.Button, onClickLabel = resume) { ctx.platform.play(node) }
    if (compact) Row(
        base.padding(Tg.space.spaceInsetMd), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineMd),
    ) {
        picture()
        words(Modifier.weight(1f))
        TgIconButton(Lucide.Play, resume, { ctx.platform.play(node) })
    } else if (LocalOnWash.current) Row(
        base.padding(Tg.space.spaceInsetLg), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineMd),
    ) {
        picture()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Tg.space.space2)) {
            Text(stringResource(Res.string.media_continue_watching), style = Tg.type.labelMd, color = Tg.colors.textSecondary)
            words(Modifier)
        }
        TgButton(resume, { ctx.platform.play(node) }, icon = Lucide.Play)
    } else Column(base.padding(Tg.space.spaceInsetXl), verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackMd)) {
        Text(stringResource(Res.string.media_continue_watching), style = Tg.type.labelLg, color = Tg.colors.textSecondary)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineMd)) {
            picture()
            words(Modifier.weight(1f))
        }
        Spacer(Modifier.weight(1f))
        TgButton(resume, { ctx.platform.play(node) }, icon = Lucide.Play)
    }
}

/** True when Home sits straight on the wash (style 5 beside the sidebar): its cards are then white. */
private val LocalOnWash = staticCompositionLocalOf { false }

/** A card's fill: white on the wash, a pale grey inside the white panel. */
@Composable
private fun cardFill(hovered: Boolean) = when {
    LocalOnWash.current -> if (hovered) Tg.colors.bgNeutralSubtle else Tg.colors.surfaceRaised
    else -> if (hovered) Tg.colors.bgNeutralSubtleHover else Tg.colors.bgNeutralSubtle
}

/** How many of the newest files the Recent card lists. */
private const val RECENT_ROWS = 4

/** The newest files beside the storage card (style 5): a glyph, the name and its size. */
@Composable
private fun RecentCard(ctx: ScreenContext, files: List<Node>, modifier: Modifier, onPreview: (Node) -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(Tg.space.radiusContainer)).background(Tg.colors.surfaceRaised).padding(Tg.space.spaceInsetLg),
        verticalArrangement = Arrangement.spacedBy(Tg.space.space2),
    ) {
        Text(
            stringResource(Res.string.home_tab_recent), style = Tg.type.titleMd, color = Tg.colors.textPrimary,
            modifier = Modifier.padding(start = Tg.space.spaceInsetSm, top = Tg.space.spaceInsetXs, bottom = Tg.space.spaceStackSm),
        )
        files.forEach { n ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = Tg.space.sizeRowMd).clip(RoundedCornerShape(Tg.space.radiusNested))
                    .clickable(role = Role.Button) { ctx.open(n, onPreview) }.padding(horizontal = Tg.space.spaceInsetSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FileGlyph(n.kind(), Tg.space.sizeControlMd)
                Spacer(Modifier.width(Tg.space.spaceInlineMd))
                // Built-in middle ellipsis: MiddleText measures with BoxWithConstraints, which this row's intrinsic height can't ask.
                Text(n.name, style = Tg.type.bodyMd, color = Tg.colors.textPrimary, maxLines = 1, overflow = TextOverflow.MiddleEllipsis, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(Tg.space.spaceInlineMd))
                Text(formatBytes(n.size), style = Tg.type.bodySm.copy(fontFeatureSettings = "tnum"), color = Tg.colors.textSecondary, maxLines = 1)
            }
        }
    }
}

/** How many of the newest photos the photos card shows. */
private const val LATEST_PHOTOS = 3

/** The newest photos: where the latest one lives, how many photos there are, and three of them. Opens Photos. */
@Composable
private fun LatestPhotosCard(ctx: ScreenContext, state: DriveState, photos: List<Node>, modifier: Modifier) {
    val newest = photos.first()
    val place = newest.parent?.takeIf { it != DriveState.ROOT }?.let { state[it]?.name } ?: stringResource(Res.string.nav_drive)
    Row(
        modifier.clip(RoundedCornerShape(Tg.space.radiusContainer)).background(Tg.colors.surfaceRaised)
            .clickable(role = Role.Button) { ctx.navigate(Section.Photos) }.padding(Tg.space.spaceInsetLg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineMd),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Tg.space.space2)) {
            Text(stringResource(Res.string.home_latest_photos), style = Tg.type.labelMd, color = Tg.colors.textSecondary)
            Text(place, style = Tg.type.titleSm, color = Tg.colors.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(pluralStringResource(Res.plurals.photos_count, photos.size, formatCount(photos.size)), style = Tg.type.bodySm.copy(fontFeatureSettings = "tnum"), color = Tg.colors.textSecondary)
        }
        photos.take(LATEST_PHOTOS).forEach { p ->
            Box(Modifier.size(Tg.space.space64).clip(RoundedCornerShape(Tg.space.radiusNested)).background(Tg.colors.surfaceSunken), contentAlignment = Alignment.Center) {
                NodeThumbnail(ctx.drive, p, Modifier.fillMaxSize()) { FileGlyph(FileKind.Image, Tg.space.sizeControlSm) }
            }
        }
    }
}

/** Whether a folder is a Vault that is locked right now (its card then shows a lock and no count). */
@Composable
private fun rememberLocked(ctx: ScreenContext, b: Board): Boolean {
    val unlocked by ctx.drive.unlockedVaults.collectAsState()
    return b.folder.vault != null && b.folder.id !in unlocked
}

/** The least height of a folder card, so a row of them (and the New folder card) line up. */
@Composable
private fun folderCardMin() = Tg.space.space96 + Tg.space.space32

/** A folder card (style 5): a small two-tone folder, then the name and what's in it, on a pale card. */
@Composable
private fun FolderCard(ctx: ScreenContext, b: Board) {
    val locked = rememberLocked(ctx, b)
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(Tg.space.radiusContainer - Tg.space.spaceInsetSm)
    Column(
        Modifier.fillMaxWidth().heightIn(min = folderCardMin()).clip(shape)
            .background(cardFill(hovered))
            .clickable(interactionSource = interaction, indication = ripple(), role = Role.Button, onClickLabel = stringResource(Res.string.home_open_folder, b.folder.name)) { ctx.openFolder(b.folder.id) }
            .padding(Tg.space.spaceInsetLg),
        verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackMd),
    ) {
        FolderIcon(b.folder, locked, Modifier.size(width = Tg.space.space48 + Tg.space.space8, height = Tg.space.space40 + Tg.space.space4))
        Column(verticalArrangement = Arrangement.spacedBy(Tg.space.space2)) {
            Text(b.folder.name, style = Tg.type.titleSm, color = Tg.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(folderMeta(b, locked), style = Tg.type.bodySm.copy(fontFeatureSettings = "tnum"), color = Tg.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun folderMeta(b: Board, locked: Boolean): String =
    if (locked) stringResource(Res.string.vault_status_locked)
    else pluralStringResource(Res.plurals.count_items, b.count, formatCount(b.count)) + if (b.bytes > 0) ", " + formatBytes(b.bytes) else ""

/** The first phone card: a dashed outline that makes a new folder at the top of the Drive. */
@Composable
private fun NewFolderTile(onClick: () -> Unit) {
    val shape = RoundedCornerShape(Tg.space.radiusContainer - Tg.space.spaceInsetSm)
    val line = Tg.colors.borderStrong
    val stroke = Tg.space.borderWidthSelected
    val dash = Tg.space.space8
    val radius = Tg.space.radiusContainer - Tg.space.spaceInsetSm
    Column(
        Modifier.fillMaxWidth().heightIn(min = folderCardMin()).clip(shape)
            .drawBehind {
                val w = stroke.toPx()
                drawRoundRect(
                    line, topLeft = Offset(w / 2, w / 2), size = Size(size.width - w, size.height - w), cornerRadius = CornerRadius(radius.toPx()),
                    style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash.toPx(), dash.toPx() / 2))),
                )
            }
            .clickable(role = Role.Button, onClick = onClick).padding(Tg.space.spaceInsetLg),
        verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackMd),
    ) {
        Box(Modifier.size(Tg.space.sizeControlMd).clip(CircleShape).background(Tg.colors.bgActionPrimary), contentAlignment = Alignment.Center) {
            Icon(Lucide.Plus, null, tint = Tg.colors.iconOnAccent, modifier = Modifier.size(Tg.space.sizeIconMd))
        }
        Text(stringResource(Res.string.drive_new_folder), style = Tg.type.titleSm, color = Tg.colors.textPrimary)
    }
}

// ---- Photos and videos ----

/**
 * A photo or video as a card: the picture on top at one shape for all, then a white panel that
 * overlaps its bottom edge with rounded corners, holding when it came in and its name. The menu
 * button sits on the picture at all times, so touch screens get it too; a long press opens it as well.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaCard(ctx: ScreenContext, state: DriveState, node: Node, modifier: Modifier, onOpen: () -> Unit) {
    val kind = node.kind()
    val meta by produceState<com.teragram.core.telegram.MessageMedia?>(null, node.id) { value = runCatching { ctx.drive.media(node) }.getOrNull() }
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var menu by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var moving by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(Tg.space.radiusContainer - Tg.space.spaceInsetSm)
    val overlap = Tg.space.radius16

    Column(
        modifier.softShadow(if (hovered) Tg.space.sizeElevationPanel else Tg.space.sizeElevationCard, shape).clip(shape).background(Tg.colors.surfaceRaised)
            .combinedClickable(interactionSource = interaction, indication = ripple(), role = Role.Button, onClick = onOpen, onLongClick = { menu = true })
            .semantics { contentDescription = node.name },
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).background(Tg.colors.bgNeutralSubtle), contentAlignment = Alignment.Center) {
            NodeThumbnail(ctx.drive, node, Modifier.fillMaxSize(), maxDimension = 480) { FileGlyph(kind, Tg.space.sizeControlLg) }
            if (kind == FileKind.Video) {
                // Length, and how far you got. White on the scrim in both themes: it sits on the picture, not the panel.
                val seconds = meta?.durationSec?.takeIf { it > 0 } ?: (node.durationMs / 1000).toInt()
                Row(
                    Modifier.align(Alignment.BottomStart).padding(start = Tg.space.spaceInsetSm, bottom = overlap + Tg.space.spaceInsetSm).clip(RoundedCornerShape(Tg.space.radiusFull))
                        .background(Tg.colors.overlayScrim).padding(horizontal = Tg.space.spaceInsetSm, vertical = Tg.space.space2),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.Play, null, tint = Color.White, modifier = Modifier.size(Tg.space.sizeIconSm))
                    if (seconds > 0) {
                        Spacer(Modifier.width(Tg.space.space4))
                        Text(formatDuration(seconds), style = Tg.type.labelMd.copy(fontFeatureSettings = "tnum"), color = Color.White)
                    }
                }
            }
            Box(Modifier.align(Alignment.TopEnd).padding(Tg.space.spaceInsetSm)) {
                TileAction(Lucide.Ellipsis, stringResource(Res.string.file_more_actions, node.name)) { menu = true }
                DropdownMenu(menu, { menu = false }, containerColor = Tg.colors.surfaceOverlay) {
                    NodeMenu(ctx, node, { menu = false }, { renaming = true }, { moving = true }, { details = true }) { onOpen() }
                }
            }
        }
        // The panel rides up over the picture's bottom edge, like the stub of a ticket.
        Column(
            Modifier.fillMaxWidth().layout { measurable, constraints ->
                val up = overlap.roundToPx()
                val p = measurable.measure(constraints)
                layout(p.width, p.height - up) { p.place(0, -up) }
            }.clip(RoundedCornerShape(topStart = overlap, topEnd = overlap)).background(Tg.colors.surfaceRaised),
        ) {
        Box {
        Column(Modifier.padding(Tg.space.spaceInsetMd), verticalArrangement = Arrangement.spacedBy(Tg.space.space2)) {
            Text(
                listOf(formatDate(node.addedAt), kind.label()).filter { it.isNotEmpty() }.joinToString(", "),
                style = Tg.type.bodySm.copy(fontFeatureSettings = "tnum"), color = Tg.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                MiddleText(node.name, style = Tg.type.titleSm, color = Tg.colors.textPrimary, modifier = Modifier.weight(1f, fill = false))
                OfflineMark(ctx, node)
            }
            // A deep path keeps its nearest folder: "/Archive/…/Level 12".
            MiddleText(folderLabel(state, node.parent), style = Tg.type.bodySm, color = Tg.colors.textSecondary)
        }
            // How far you got in a video, along the panel's top edge. Drawn over the padding, so a
            // card with progress is as tall as its neighbours and their text lines up (break-ui).
            if (kind == FileKind.Video && MediaLibrary.isInProgress(node)) {
                ProgressLine(node.positionMs.toFloat() / node.durationMs, Modifier.align(Alignment.TopCenter).padding(horizontal = overlap))
            }
        }
        }
    }
    ItemDialogs(ctx, state, node, renaming, moving, details, { renaming = false }, { moving = false }, { details = false })
}

/** A small round button on a picture: a white disc, so it reads on any image. */
@Composable
private fun TileAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, filled: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.size(Tg.space.sizeControlSm).clip(CircleShape).background(Tg.colors.surfaceRaised)
            .clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (filled) Tg.colors.iconAccent else Tg.colors.iconDefault, modifier = Modifier.size(Tg.space.sizeIconSm))
    }
}

// ---- Recent files (wide screens: a table) ----

private const val COL_NAME = 3f
private const val COL_FOLDER = 2f
private const val COL_SIZE = 1f
private const val COL_ADDED = 1.3f

@Composable
private fun TableHeader() {
    Column(Modifier.background(Tg.colors.bgNeutralSubtle)) {
        Row(Modifier.fillMaxWidth().padding(start = Tg.space.spaceInsetLg, end = Tg.space.spaceInsetSm, top = Tg.space.spaceInsetSm, bottom = Tg.space.spaceInsetSm), verticalAlignment = Alignment.CenterVertically) {
            HeaderCell(stringResource(Res.string.home_col_name), COL_NAME, Modifier.padding(start = Tg.space.sizeIconMd + Tg.space.spaceInlineMd))
            HeaderCell(stringResource(Res.string.home_col_folder), COL_FOLDER)
            HeaderCell(stringResource(Res.string.home_col_size), COL_SIZE, align = TextAlign.End)
            HeaderCell(stringResource(Res.string.home_col_added), COL_ADDED, align = TextAlign.End)
            Spacer(Modifier.width(Tg.space.sizeControlMd))
        }
        HorizontalDivider(color = Tg.colors.borderSeparator)
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.HeaderCell(text: String, weight: Float, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) =
    Text(text, style = Tg.type.labelMd, color = Tg.colors.textSecondary, textAlign = align, maxLines = 1, modifier = modifier.weight(weight).padding(end = Tg.space.spaceInlineMd))

/** One file in the table: type, name, where it lives, size, when it came in, and its menu. */
@Composable
private fun TableRow(ctx: ScreenContext, state: DriveState, node: Node, onOpen: () -> Unit) {
    val kind = node.kind()
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var menu by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var moving by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf(false) }
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Tg.space.sizeRowMd)
                .background(if (hovered) Tg.colors.bgNeutralSubtle else Color.Transparent)
                .clickable(interactionSource = interaction, indication = ripple(), role = Role.Button, onClick = onOpen)
                .padding(start = Tg.space.spaceInsetLg, end = Tg.space.spaceInsetSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(COL_NAME).padding(end = Tg.space.spaceInlineMd), verticalAlignment = Alignment.CenterVertically) {
                Icon(kind.icon(), null, tint = Tg.colors.iconSubtle, modifier = Modifier.size(Tg.space.sizeIconMd))
                Spacer(Modifier.width(Tg.space.spaceInlineMd))
                MiddleText(node.name, style = Tg.type.titleSm, color = Tg.colors.textPrimary, modifier = Modifier.weight(1f, fill = false))
                if (node.starred) Icon(Lucide.Star, stringResource(Res.string.file_starred), tint = Tg.colors.iconAccent, modifier = Modifier.padding(start = Tg.space.space4).size(Tg.space.sizeIconSm))
                OfflineMark(ctx, node)
            }
            MiddleText(
                folderLabel(state, node.parent), style = Tg.type.bodySm, color = Tg.colors.textSecondary,
                modifier = Modifier.weight(COL_FOLDER).padding(end = Tg.space.spaceInlineMd),
            )
            Cell(formatBytes(node.size), COL_SIZE, TextAlign.End)
            Cell(formatDate(node.addedAt), COL_ADDED, TextAlign.End)
            Box {
                TgIconButton(Lucide.Ellipsis, stringResource(Res.string.file_more_actions, node.name), { menu = true })
                DropdownMenu(menu, { menu = false }, containerColor = Tg.colors.surfaceOverlay) {
                    NodeMenu(ctx, node, { menu = false }, { renaming = true }, { moving = true }, { details = true }) { onOpen() }
                }
            }
        }
    }
    ItemDialogs(ctx, state, node, renaming, moving, details, { renaming = false }, { moving = false }, { details = false })
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Cell(text: String, weight: Float, align: TextAlign = TextAlign.Start) =
    Text(
        text, style = Tg.type.bodySm.copy(fontFeatureSettings = "tnum"), color = Tg.colors.textSecondary, textAlign = align,
        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(weight).padding(end = Tg.space.spaceInlineMd),
    )

/** Rename, Move and Details, shared by the cards and the table rows. */
@Composable
private fun ItemDialogs(
    ctx: ScreenContext, state: DriveState, node: Node, renaming: Boolean, moving: Boolean, details: Boolean,
    endRename: () -> Unit, endMove: () -> Unit, endDetails: () -> Unit,
) {
    if (renaming) NameDialog(stringResource(Res.string.file_rename), node.name, stringResource(Res.string.file_rename), endRename) { name ->
        endRename()
        ctx.scope.launch { ctx.drive.submit(Op.Rename(node.id, name)) }
    }
    if (moving) MoveDialog(state, listOf(node), endMove) { target ->
        endMove()
        ctx.scope.launch { ctx.drive.submit(Op.Move(node.id, target)) }
    }
    if (details) DetailsDialog(state, node, endDetails)
}

@Composable
private fun HomeActions(ctx: ScreenContext, importing: Boolean, setImporting: (Boolean) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm), verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm)) {
        TgButton(stringResource(Res.string.common_upload), {
            ctx.platform.pickFiles { picked, del ->
                ctx.scope.launch {
                    ctx.transfers.upload(picked, DriveState.ROOT, del)
                    if (picked.size == 1) ctx.say(Res.string.home_uploading_one, picked[0].name)
                    else ctx.sayPlural(Res.plurals.home_uploading_count, picked.size, formatCount(picked.size))
                }
            }
        }, icon = Lucide.Upload)
        TgButton(stringResource(if (importing) Res.string.home_importing else Res.string.home_import), {
            setImporting(true)
            ctx.scope.launch {
                val n = runCatching { ctx.drive.importSavedMessages() }.getOrElse { ctx.say(Res.string.home_import_stopped, it.message.toString()); -1 }
                setImporting(false)
                if (n == 0) ctx.say(Res.string.home_import_nothing_new)
                else if (n > 0) ctx.sayPlural(Res.plurals.home_import_added, n, formatCount(n))
            }
        }, kind = ButtonKind.Secondary, icon = Lucide.Import, enabled = !importing)
    }
}


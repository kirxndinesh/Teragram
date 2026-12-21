package com.teragram.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.focusRequester
import com.teragram.ui.app.FileClipboard
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isMetaPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowDown
import com.composables.icons.lucide.ArrowUp
import com.composables.icons.lucide.ArrowUpDown
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Ellipsis
import com.composables.icons.lucide.Folder
import com.composables.icons.lucide.FolderInput
import com.composables.icons.lucide.FolderLock
import com.composables.icons.lucide.FolderPlus
import com.composables.icons.lucide.Radio
import com.composables.icons.lucide.FolderUp
import com.composables.icons.lucide.HardDrive
import com.composables.icons.lucide.HardDriveDownload
import com.composables.icons.lucide.KeyRound
import com.composables.icons.lucide.LayoutGrid
import com.composables.icons.lucide.List
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.Upload
import com.composables.icons.lucide.X
import com.teragram.core.drive.DriveState
import com.teragram.core.drive.Node
import com.teragram.core.drive.NodeIds
import com.teragram.core.drive.Op
import com.teragram.core.media.FileKind
import com.teragram.ui.app.AppHead
import com.teragram.ui.app.CountFooter
import com.teragram.ui.app.Hairline
import com.teragram.ui.app.NodeThumbnail
import com.teragram.ui.app.ScreenContext
import com.teragram.ui.app.Section
import com.teragram.ui.app.Segmented
import com.teragram.ui.app.SideDivider
import com.teragram.ui.app.SideItem
import com.teragram.ui.app.SideLabel
import com.teragram.ui.app.SideTitle
import com.teragram.ui.app.SpaceEmpty
import com.teragram.ui.app.SpaceMenu
import com.teragram.ui.app.SpaceMenuItem
import com.teragram.ui.app.SpaceMenuSeparator
import com.teragram.ui.app.SpaceSidebar
import com.teragram.ui.app.VerticalHairline
import com.teragram.core.media.formatBytes
import com.teragram.ui.app.formatCount
import com.teragram.ui.components.ButtonKind
import com.teragram.ui.components.FileArt
import com.teragram.ui.components.MiddleText
import com.teragram.ui.components.TgButton
import com.teragram.ui.components.TgIconButton
import com.teragram.ui.components.label
import com.teragram.ui.components.softShadow
import com.teragram.ui.res.*
import com.teragram.ui.theme.Tg
import com.teragram.ui.theme.spaceTween
import ds.tokens.DsMotion
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/** What the Files window lists: a folder, or one of the sidebar's views across every folder. */
private enum class DriveView(val label: StringResource, val icon: ImageVector) {
    Folder(Res.string.nav_drive, Lucide.HardDrive),
    Recents(Res.string.home_tab_recent, Lucide.Clock),
    Starred(Res.string.home_tab_starred, Lucide.Star),
    Offline(Res.string.home_tab_offline, Lucide.HardDriveDownload),
}

/** Space's Files sorts (name, date, size, kind), folders first. */
private enum class SortKey(val key: String, val label: StringResource) {
    Name("name", Res.string.files_sort_name),
    Date("date", Res.string.files_sort_date),
    Size("size", Res.string.files_sort_size),
    Kind("kind", Res.string.files_sort_kind),
    ;

    companion object {
        fun of(key: String) = entries.firstOrNull { it.key == key } ?: Name
    }
}

/** How many items a sidebar view lists; Search reaches the rest by name. */
private const val VIEW_LIMIT = 100

/** How many matches a search in a folder lists (Space shows its first 200). */
private const val SEARCH_LIMIT = 200

/** Space draws the first 400 items of a folder, then offers "Show all". */
private const val PAGE = 400

/** How deep a folder chain is followed before it is treated as broken. */
private const val MAX_DEPTH = 64

/** How the last press on an item arrived: a touch opens it, a mouse selects it (Space's Files). */
private class PressInfo {
    var touch = false
    var toggle = false
    var range = false
}

/**
 * The Files window (DRV-1…8), laid out as Space's file manager (D-038): a 228 dp sidebar, the
 * 60 dp bar with the path and tools, icons or a list, an item count, and a floating bar for the
 * selection. A mouse selects with a click and opens with a double click; touch opens with a tap and
 * selects with a long press.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DriveScreen(ctx: ScreenContext) {
    val state by ctx.drive.state.collectAsState()
    val settings by ctx.app.settings.collectAsState()
    var folderId by ctx.folder
    if (state[folderId] == null || state.isTrashed(folderId)) folderId = DriveState.ROOT
    var view by rememberSaveable { mutableStateOf(DriveView.Folder) }
    var query by rememberSaveable(folderId, view) { mutableStateOf("") }
    val offline by ctx.drive.offline.collectAsState()
    val unlockedVaults by ctx.drive.unlockedVaults.collectAsState()
    val inFolder = view == DriveView.Folder
    val sort = SortKey.of(settings.driveSort)
    val desc = settings.driveSortDesc
    val grid = settings.driveLayout == "grid"

    val all = remember(state, folderId, view, offline, query, sort, desc) {
        val live = { n: Node -> n.trashedAt == null && !state.isTrashed(n.id) }
        val base = when (view) {
            DriveView.Folder ->
                if (query.isBlank()) state.children(folderId).filter { it.trashedAt == null }
                else descendants(state, folderId).filter { it.name.contains(query.trim(), ignoreCase = true) }.take(SEARCH_LIMIT)
            DriveView.Recents -> state.nodes.values.filter { !it.folder && it.parts.isNotEmpty() && live(it) }.sortedByDescending { it.addedAt }.take(VIEW_LIMIT)
            DriveView.Starred -> state.nodes.values.filter { it.starred && live(it) }.take(VIEW_LIMIT)
            DriveView.Offline -> state.nodes.values.filter { it.id in offline && live(it) }.take(VIEW_LIMIT)
        }
        if (view == DriveView.Recents) base else sortNodes(base, sort, desc)
    }
    val childCounts = remember(state) { state.nodes.values.filter { it.trashedAt == null }.groupingBy { it.parent }.eachCount() }
    var limit by remember(folderId, view, query) { mutableStateOf(PAGE) }
    val shown = remember(all, limit) { all.take(limit) }

    // Vault (VLT-1, VLT-5): which Vault this folder is in, and whether its key is in memory.
    val vaultId = if (inFolder) state.vaultOf(folderId) else null
    val vaultLocked = vaultId != null && vaultId !in unlockedVaults
    var creatingVault by remember { mutableStateOf(false) }
    var changingPassphrase by remember { mutableStateOf(false) }

    var selected by remember(folderId, view) { mutableStateOf(ctx.initialFocus?.takeIf { state[it]?.parent == folderId }?.let { setOf(it) } ?: emptySet()) }
    var anchor by remember(folderId, view) { mutableStateOf<String?>(null) }
    var selectMode by remember(folderId, view) { mutableStateOf(false) }
    // Finder on a desktop: no check circles, no selection bar; click, Cmd/Shift-click and drag a box to select.
    val desktop = ctx.platform.isDesktop
    val dropTargets = remember { DropTargets() }
    val marquee = remember(folderId, view) { Marquee(dropTargets) }
    var naming by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Node?>(null) }
    var moving by remember { mutableStateOf<List<Node>?>(null) }
    var details by remember { mutableStateOf<Node?>(null) }
    var deleting by remember { mutableStateOf(ctx.initialDelete?.let { state[it.first] }) }
    // Files open in the preview window; photos page through the pictures shown here.
    val preview = { n: Node -> ctx.preview(n, shown.filter { it.kind() == FileKind.Image }) }
    var drawer by remember { mutableStateOf(false) }

    fun clearSelection() { selected = emptySet(); anchor = null; selectMode = false }
    val canDrop: (Set<String>, String) -> Boolean = { ids, at -> canMoveInto(state, ids.mapNotNull { state[it] }, at) }
    val dropMove: (Set<String>, String) -> Unit = { ids, at ->
        val nodes = ids.mapNotNull { state[it] }.filter { it.parent != at }
        clearSelection()
        ctx.scope.launch {
            nodes.forEach { ctx.drive.submit(Op.Move(it.id, at)) }
            if (nodes.size == 1) ctx.say(Res.string.move_done_one, nodes[0].name)
            else ctx.sayPlural(Res.plurals.move_done_count, nodes.size, formatCount(nodes.size))
        }
    }
    fun toggle(id: String) { selected = if (id in selected) selected - id else selected + id; anchor = id }
    fun openNode(n: Node) {
        if (vaultId != null) ctx.drive.touchVault()
        clearSelection()
        if (n.folder) { view = DriveView.Folder; folderId = n.id } else ctx.open(n) { preview(it) }
    }
    // The Drive takes the keyboard when a file is clicked, so its shortcuts work (Finder, Explorer).
    val keys = remember { androidx.compose.ui.focus.FocusRequester() }
    fun press(n: Node, p: PressInfo) {
        if (desktop) runCatching { keys.requestFocus() }
        when {
            p.touch -> if (selectMode || selected.isNotEmpty()) toggle(n.id) else openNode(n)
            p.toggle -> toggle(n.id)
            p.range && anchor != null -> {
                val a = shown.indexOfFirst { it.id == anchor }
                val b = shown.indexOfFirst { it.id == n.id }
                if (a >= 0 && b >= 0) selected = shown.subList(minOf(a, b), maxOf(a, b) + 1).map { it.id }.toSet()
            }
            else -> { selected = setOf(n.id); anchor = n.id }
        }
    }
    fun upload() = ctx.platform.pickFiles { files, deleteAfter ->
        ctx.scope.launch { ctx.transfers.upload(files, folderId, deleteAfter); ctx.sayUploading(files) }
    }
    val uploadFolder: (() -> Unit)? = ctx.platform.pickFolder?.let { pick ->
        { pick { dir -> ctx.scope.launch { ctx.transfers.upload(listOf(dir), folderId); ctx.say(Res.string.drive_uploading_folder, dir.name) } } }
    }
    fun setSort(k: SortKey) = ctx.app.updateSettings {
        it.copy(driveSort = k.key, driveSortDesc = if (it.driveSort == k.key) !it.driveSortDesc else k == SortKey.Date || k == SortKey.Size)
    }
    fun setGrid(on: Boolean) = ctx.app.updateSettings { it.copy(driveLayout = if (on) "grid" else "list") }

    var linking by remember { mutableStateOf(false) }
    val newFolderAsk by ctx.newFolderRequests
    var seenNewFolderAsk by remember { mutableStateOf(newFolderAsk) }
    LaunchedEffect(newFolderAsk) { if (newFolderAsk != seenNewFolderAsk) { seenNewFolderAsk = newFolderAsk; naming = true } }

    val picked = shown.filter { it.id in selected }
    val itemMenu: @Composable (Node, () -> Unit) -> Unit = { n, dismiss ->
        val multi = n.id in selected && selected.size > 1
        if (multi) {
            val files = picked.filter { !it.folder }
            if (files.isNotEmpty()) SpaceMenuItem(stringResource(Res.string.files_download_n, formatCount(files.size)), Lucide.Download) {
                dismiss(); files.forEach { ctx.scope.launch { ctx.transfers.download(it) } }
            }
            SpaceMenuItem(stringResource(Res.string.file_move_to), Lucide.FolderInput) { dismiss(); moving = picked }
            SpaceMenuSeparator()
            SpaceMenuItem(stringResource(Res.string.file_move_to_trash), Lucide.Trash2, danger = true) { dismiss(); ctx.trash(picked); clearSelection() }
        } else {
            NodeMenu(ctx, n, dismiss, { renaming = n }, { moving = listOf(n) }, { details = n }, { deleting = n }) { preview(it) }
        }
    }

    val canPaste = inFolder && !vaultLocked && query.isBlank()
    fun paste() {
        val clip = ctx.clipboard.value ?: return
        if (!canPaste) return
        ctx.scope.launch {
            val nodes = clip.ids.mapNotNull { state[it] }.filter { it.trashedAt == null }
            if (clip.cut) {
                val moving = nodes.filter { it.parent != folderId }
                if (moving.isNotEmpty() && canMoveInto(state, moving, folderId)) {
                    moving.forEach { ctx.drive.submit(Op.Move(it.id, folderId)) }
                    ctx.sayPlural(Res.plurals.files_pasted, moving.size, formatCount(moving.size))
                } else if (moving.isNotEmpty()) ctx.say(Res.string.files_cant_move_here)
                ctx.clipboard.value = null
            } else {
                pasteCopies(ctx, state, nodes, folderId)
            }
        }
    }
    fun copyOrCut(cut: Boolean) {
        if (picked.isEmpty()) return
        ctx.clipboard.value = FileClipboard(picked.map { it.id }, cut)
        ctx.sayPlural(if (cut) Res.plurals.files_cut else Res.plurals.files_copied, picked.size, formatCount(picked.size))
    }
    // Quick Look: Space shows a file without opening it (files that preview in the app; Get Info otherwise).
    fun quickLook() {
        val n = picked.firstOrNull { !it.folder } ?: return
        when (n.kind()) {
            FileKind.Image, FileKind.Pdf, FileKind.Text -> ctx.open(n) { preview(it) }
            FileKind.Video, FileKind.Audio -> ctx.platform.play(n)
            else -> details = n
        }
    }
    fun step(by: Int) {
        if (shown.isEmpty()) return
        val at = shown.indexOfFirst { it.id == anchor }
        val next = shown[(if (at < 0) 0 else at + by).coerceIn(0, shown.lastIndex)]
        selected = setOf(next.id); anchor = next.id
    }
    LaunchedEffect(Unit) { if (desktop) runCatching { keys.requestFocus() } }

    BoxWithConstraints(
        // Bubbling, not preview: a text field (search, rename) keeps its own keys, Cmd+C included.
        Modifier.fillMaxSize().focusRequester(keys).focusable().onKeyEvent { e ->
            if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
            val mod = if (IS_MAC) e.isMetaPressed else e.isCtrlPressed
            val one = picked.singleOrNull()
            when {
                e.key == Key.Escape && selected.isNotEmpty() -> { clearSelection(); true }
                e.key == Key.Spacebar && picked.isNotEmpty() -> { quickLook(); true }
                mod && e.key == Key.A && shown.isNotEmpty() -> { selected = shown.map { it.id }.toSet(); true }
                mod && e.key == Key.C && picked.isNotEmpty() -> { copyOrCut(cut = false); true }
                mod && e.key == Key.X && picked.isNotEmpty() -> { copyOrCut(cut = true); true }
                mod && e.key == Key.V && ctx.clipboard.value != null -> { paste(); true }
                // Finder's Duplicate is Cmd+D; on Windows Ctrl+D deletes, so it isn't bound there.
                IS_MAC && mod && e.key == Key.D && picked.isNotEmpty() && canPaste -> { ctx.scope.launch { pasteCopies(ctx, state, picked, folderId) }; true }
                (e.key == Key.Delete || (IS_MAC && mod && e.key == Key.Backspace)) && picked.isNotEmpty() -> { ctx.trash(picked); clearSelection(); true }
                // Rename: Return on a Mac, F2 on Windows.
                one != null && ((IS_MAC && e.key == Key.Enter && !mod) || (!IS_MAC && e.key == Key.F2)) -> { renaming = one; true }
                // Open: Cmd+Down or Cmd+O on a Mac, Enter on Windows.
                one != null && ((IS_MAC && mod && (e.key == Key.DirectionDown || e.key == Key.O)) || (!IS_MAC && e.key == Key.Enter && !e.isAltPressed)) -> { openNode(one); true }
                // Get Info: Cmd+I on a Mac, Alt+Enter on Windows.
                one != null && ((IS_MAC && mod && e.key == Key.I) || (!IS_MAC && e.isAltPressed && e.key == Key.Enter)) -> { details = one; true }
                // Up a folder: Cmd+Up on a Mac, Alt+Up or Backspace on Windows.
                inFolder && folderId != DriveState.ROOT && ((IS_MAC && mod && e.key == Key.DirectionUp) || (!IS_MAC && ((e.isAltPressed && e.key == Key.DirectionUp) || e.key == Key.Backspace))) -> {
                    folderId = state[folderId]?.parent ?: DriveState.ROOT; clearSelection(); true
                }
                !mod && (e.key == Key.DirectionDown || e.key == Key.DirectionRight) -> { step(1); true }
                !mod && (e.key == Key.DirectionUp || e.key == Key.DirectionLeft) -> { step(-1); true }
                else -> false
            }
        },
    ) {
        val phone = maxWidth < Tg.space.sizeBreakpointExpanded - Tg.space.space80
        Row(Modifier.fillMaxSize()) {
            if (!phone) {
                FilesSidebar(ctx, state, folderId, view, unlockedVaults, { renaming = it }, { deleting = it }, dropTargets) { v, id -> view = v; if (id != null) folderId = id; clearSelection() }
                VerticalHairline()
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
                val main = maxWidth
                Column(Modifier.fillMaxSize()) {
                    FilesBar(
                        ctx, state, folderId, view, main, phone, query, { query = it }, grid, ::setGrid, sort, desc, ::setSort,
                        canWrite = inFolder && !vaultLocked,
                        vaultId = vaultId.takeIf { !vaultLocked },
                        onSide = { drawer = true },
                        onOpen = { folderId = it; clearSelection() },
                        onNewFolder = { naming = true },
                        onNewVault = { creatingVault = true }.takeIf { vaultId == null },
                        onLinkChannel = { linking = true }.takeIf { vaultId == null },
                        onUpload = ::upload, onUploadFolder = uploadFolder,
                        onChangePassphrase = { changingPassphrase = true },
                        onLockVault = { if (vaultId != null) { ctx.drive.lockVault(vaultId); folderId = vaultId; ctx.say(Res.string.vault_locked_snack) } },
                    )
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        val pad = if (phone) Tg.space.spaceInsetSm + Tg.space.space2 else Tg.space.spaceInsetLg
                        when {
                            vaultLocked && vaultId != null -> VaultUnlock(ctx, vaultId, state[vaultId]?.name ?: stringResource(Res.string.vault_this_vault))
                            all.isEmpty() -> FilesEmpty(view, query, vaultId != null && folderId == vaultId, !ctx.platform.isDesktop)
                            grid -> {
                                val gridState = rememberLazyGridState()
                                LaunchedEffect(folderId, ctx.initialFocus) {
                                    val i = shown.indexOfFirst { it.id == ctx.initialFocus }
                                    if (i > 0) gridState.scrollToItem(i)
                                }
                                LazyVerticalGrid(
                                    GridCells.Adaptive(if (phone) Tg.space.sizeFilesTilePhone else Tg.space.sizeFilesTile),
                                    Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null) { if (!selectMode) clearSelection() }
                                        .marquee(marquee, desktop, { selected }, canDrop, dropMove) { selected = it },
                                    state = gridState,
                                    contentPadding = PaddingValues(pad),
                                    horizontalArrangement = Arrangement.spacedBy(if (phone) Tg.space.space2 else Tg.space.space4),
                                    verticalArrangement = Arrangement.spacedBy(if (phone) Tg.space.space2 else Tg.space.space4),
                                ) {
                                    itemsIndexed(shown, key = { _, n -> n.id }) { _, n ->
                                        marquee.Track(n.id)
                                        FileTile(
                                            ctx, n, meta(state, n, view, query, childCounts, unlockedVaults), phone,
                                            selected = n.id in selected || dropTargets.hover == n.id, checks = !desktop && selectMode, desktop = desktop,
                                            modifier = marquee.item(n.id),
                                            onPress = { press(n, it) }, onOpen = { openNode(n) }, onToggle = { toggle(n.id) },
                                            onLong = { selectMode = true; if (n.id !in selected) toggle(n.id) },
                                            onMenuOpen = { if (n.id !in selected) { selected = setOf(n.id); anchor = n.id } },
                                            menu = { dismiss -> itemMenu(n, dismiss) },
                                        )
                                    }
                                    item(span = { GridItemSpan(maxLineSpan) }) { FilesFooter(all.size, limit) { limit = Int.MAX_VALUE } }
                                }
                            }
                            else -> {
                                val listState = rememberLazyListState()
                                LaunchedEffect(folderId, ctx.initialFocus) {
                                    val i = shown.indexOfFirst { it.id == ctx.initialFocus }
                                    if (i > 0) listState.scrollToItem(i + 1)
                                }
                                val cols = ListColumns.of(main)
                                LazyColumn(
                                    Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null) { if (!selectMode) clearSelection() }
                                        .marquee(marquee, desktop, { selected }, canDrop, dropMove) { selected = it },
                                    state = listState,
                                    contentPadding = PaddingValues(bottom = Tg.space.spaceInsetLg),
                                ) {
                                    stickyHeader { ListHeader(cols, sort, desc, ::setSort) }
                                    itemsIndexed(shown, key = { _, n -> n.id }) { i, n ->
                                        marquee.Track(n.id)
                                        FileListRow(
                                            ctx, n, cols, even = i % 2 == 1,
                                            sizeText = if (n.folder) folderCount(n, childCounts, unlockedVaults) else formatBytes(n.size),
                                            selected = n.id in selected || dropTargets.hover == n.id, checks = !desktop && selectMode, desktop = desktop,
                                            modifier = marquee.item(n.id),
                                            onPress = { press(n, it) }, onOpen = { openNode(n) }, onToggle = { toggle(n.id) },
                                            onLong = { selectMode = true; if (n.id !in selected) toggle(n.id) },
                                            onMenuOpen = { if (n.id !in selected) { selected = setOf(n.id); anchor = n.id } },
                                            menu = { dismiss -> itemMenu(n, dismiss) },
                                        )
                                    }
                                    item { FilesFooter(all.size, limit) { limit = Int.MAX_VALUE } }
                                }
                            }
                        }
                        // Finder has no selection bar: on a desktop the menu and the keys act on the selection.
                        SelectionBar(
                            if (desktop) emptyList() else picked, Modifier.align(Alignment.BottomCenter).padding(bottom = Tg.space.spaceInsetLg + Tg.space.space2),
                            onDownload = { picked.filter { !it.folder }.forEach { ctx.scope.launch { ctx.transfers.download(it) } }; clearSelection() },
                            onRename = { renaming = it },
                            onMove = { moving = picked },
                            onTrash = { ctx.trash(picked); clearSelection() },
                            onClear = ::clearSelection,
                            more = { n, dismiss -> NodeMenu(ctx, n, dismiss, { renaming = n }, { moving = listOf(n) }, { details = n }, { deleting = n }) { preview(it) } },
                        )
                    }
                }
            }
        }
        if (phone) FilesDrawer(ctx, drawer, { drawer = false }) {
            FilesSidebarContent(ctx, state, folderId, view, unlockedVaults, { renaming = it }, { deleting = it }, dropTargets) { v, id -> view = v; if (id != null) folderId = id; clearSelection(); drawer = false }
        }
    }

    if (creatingVault) CreateVaultDialog(ctx, folderId) { id ->
        creatingVault = false
        if (id != null) { folderId = id; ctx.say(Res.string.vault_created_snack) }
    }
    if (changingPassphrase && vaultId != null) ChangePassphraseDialog(ctx, vaultId) { changingPassphrase = false }
    deleting?.let { f ->
        DeleteFolderDialog(ctx, f) { deleted ->
            deleting = null
            if (deleted && state.isAncestorOrSelf(f.id, folderId)) { folderId = f.parent ?: DriveState.ROOT; clearSelection() }
        }
    }
    if (linking) LinkChannelDialog(ctx, library = false, onDismiss = { linking = false }) { id -> folderId = id; clearSelection() }
    if (naming) NameDialog(stringResource(Res.string.drive_new_folder), "", stringResource(Res.string.drive_create), { naming = false }) { name ->
        naming = false
        ctx.scope.launch { ctx.drive.createFolder(folderId, name) }
    }
    renaming?.let { n ->
        NameDialog(stringResource(Res.string.file_rename), n.name, stringResource(Res.string.file_rename), { renaming = null }) { name ->
            renaming = null
            ctx.scope.launch { ctx.drive.submit(Op.Rename(n.id, name)) }
        }
    }
    moving?.let { nodes ->
        MoveDialog(state, nodes, { moving = null }) { target ->
            moving = null; clearSelection()
            ctx.scope.launch {
                nodes.forEach { ctx.drive.submit(Op.Move(it.id, target)) }
                if (nodes.size == 1) ctx.say(Res.string.move_done_one, nodes[0].name)
                else ctx.sayPlural(Res.plurals.move_done_count, nodes.size, formatCount(nodes.size))
            }
        }
    }
    details?.let { DetailsDialog(state, it) { details = null } }
}

private val IS_MAC = System.getProperty("os.name").orEmpty().startsWith("Mac")

/**
 * Copy and Paste (D-058): each file gets a second entry over the same stored parts, named "copy"
 * beside itself. Folders and Vault files aren't copied this way; the toast says so.
 */
private suspend fun pasteCopies(ctx: ScreenContext, state: DriveState, nodes: List<Node>, folderId: String) {
    val intoVault = state.vaultOf(folderId) != null
    val copyWord = org.jetbrains.compose.resources.getString(Res.string.file_copy_word)
    val taken = state.children(folderId).filter { it.trashedAt == null }.mapTo(HashSet()) { it.name }
    var done = 0
    var skipped = 0
    val now = System.currentTimeMillis()
    for (n in nodes) {
        val name = com.teragram.core.drive.SharedParts.copyName(n.name, taken, copyWord)
        val op = if (intoVault) null else com.teragram.core.drive.SharedParts.copyOp(n, folderId, name, com.teragram.core.drive.NodeIds.new(), now)
        if (op != null && ctx.drive.submit(op)) { taken += name; done++ } else skipped++
    }
    if (done > 0) ctx.sayPlural(Res.plurals.files_pasted, done, formatCount(done))
    if (skipped > 0) ctx.say(Res.string.files_copy_skipped)
}

/** Every live item under [folderId], breadth first, for a search in this folder. */
private fun descendants(state: DriveState, folderId: String): List<Node> {
    val out = ArrayList<Node>()
    val queue = ArrayDeque(state.children(folderId).filter { it.trashedAt == null })
    while (queue.isNotEmpty() && out.size < SEARCH_LIMIT * 50) {
        val n = queue.removeFirst()
        out.add(n)
        if (n.folder && n.vault == null) queue.addAll(state.children(n.id).filter { it.trashedAt == null })
    }
    return out
}

/** Space's order: folders first, then the chosen key, then the name, in natural order. */
private fun sortNodes(list: List<Node>, key: SortKey, desc: Boolean): List<Node> {
    val byName = compareBy<Node, String>(NaturalOrder) { it.name }
    val primary: Comparator<Node> = when (key) {
        SortKey.Name -> byName
        SortKey.Date -> compareBy<Node> { it.addedAt }.then(byName)
        SortKey.Size -> compareBy<Node> { it.size }.then(byName)
        SortKey.Kind -> compareBy<Node> { it.kind().ordinal }.then(byName)
    }
    val ordered = if (desc) primary.reversed() else primary
    return list.sortedWith(compareBy<Node> { !it.folder }.then(ordered))
}

/** Names compared as people read them: "file 2" before "file 10", case ignored. */
private object NaturalOrder : Comparator<String> {
    private val chunk = Regex("\\d+|\\D+")
    override fun compare(a: String, b: String): Int {
        val x = chunk.findAll(a.lowercase()).map { it.value }.iterator()
        val y = chunk.findAll(b.lowercase()).map { it.value }.iterator()
        while (x.hasNext() && y.hasNext()) {
            val p = x.next()
            val q = y.next()
            val r = if (p[0].isDigit() && q[0].isDigit()) p.trimStart('0').length.compareTo(q.trimStart('0').length).takeIf { it != 0 } ?: p.compareTo(q) else p.compareTo(q)
            if (r != 0) return r
        }
        return x.hasNext().compareTo(y.hasNext())
    }
}

@Composable
private fun folderCount(n: Node, counts: Map<String?, Int>, unlocked: Set<String>): String {
    if (n.vault != null && n.id !in unlocked) return stringResource(Res.string.vault_status_locked)
    val c = counts[n.id] ?: 0
    return if (c == 0) stringResource(Res.string.count_empty) else pluralStringResource(Res.plurals.count_items, c, formatCount(c))
}

/** The line under a tile's name (Space's `.f-meta`): where it is for views and searches, else size and date. */
@Composable
private fun meta(state: DriveState, n: Node, view: DriveView, query: String, counts: Map<String?, Int>, unlocked: Set<String>): String = when {
    view != DriveView.Folder || query.isNotBlank() ->
        n.parent?.takeIf { it != DriveState.ROOT }?.let { state[it]?.name } ?: stringResource(Res.string.nav_drive)
    n.folder -> folderCount(n, counts, unlocked)
    n.addedAt > 0 -> stringResource(Res.string.files_meta, formatBytes(n.size), relativeWhen(n.addedAt))
    else -> formatBytes(n.size)
}

// ---- Sidebar ----

@Composable
private fun FilesSidebar(ctx: ScreenContext, state: DriveState, folderId: String, view: DriveView, unlocked: Set<String>, onRename: (Node) -> Unit, onDelete: (Node) -> Unit, targets: DropTargets, onPick: (DriveView, String?) -> Unit) {
    SpaceSidebar(Tg.space.sizeSidebarFiles, bottom = { TrashItem(ctx) }) { FilesSidebarContent(ctx, state, folderId, view, unlocked, onRename, onDelete, targets, onPick) }
}

/** Space's Files sidebar: the views and the Drive, the top-level folders, then Trash at the bottom. */
@Composable
private fun FilesSidebarContent(ctx: ScreenContext, state: DriveState, folderId: String, view: DriveView, unlocked: Set<String>, onRename: (Node) -> Unit, onDelete: (Node) -> Unit, targets: DropTargets, onPick: (DriveView, String?) -> Unit) {
    val folders = remember(state) { state.children(DriveState.ROOT).filter { it.folder && it.trashedAt == null }.sortedWith(compareBy(NaturalOrder) { it.name }) }
    // The top-level folder that holds the open one, so it stays marked while you browse inside it.
    val topOpen = remember(state, folderId) {
        var cur = state[folderId]
        var guard = 0
        while (cur != null && cur.parent != DriveState.ROOT && cur.parent != null && guard++ < MAX_DEPTH) cur = state[cur.parent!!]
        cur?.id
    }
    SideTitle(stringResource(Res.string.nav_drive))
    listOf(DriveView.Recents, DriveView.Starred, DriveView.Offline).forEach { v ->
        SideItem(stringResource(v.label), view == v, v.icon) { onPick(v, null) }
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { targets.forget(DriveState.ROOT) } }
    SideItem(
        stringResource(Res.string.nav_drive), (view == DriveView.Folder && folderId == DriveState.ROOT) || targets.hover == DriveState.ROOT, Lucide.HardDrive,
        modifier = targets.place(DriveState.ROOT),
    ) { onPick(DriveView.Folder, DriveState.ROOT) }
    if (folders.isNotEmpty()) {
        SideLabel(stringResource(Res.string.files_folders))
        folders.forEach { f ->
            // Right-click a folder here for Rename, Move to Trash and Delete (D-041), as in the folder view.
            var menu by remember { mutableStateOf(false) }
            Box(
                Modifier.pointerInput(f.id) {
                    awaitPointerEventScope {
                        while (true) {
                            val e = awaitPointerEvent(PointerEventPass.Initial)
                            if (e.type == PointerEventType.Press && e.buttons.isSecondaryPressed) { e.changes.forEach { it.consume() }; menu = true }
                        }
                    }
                },
            ) {
                androidx.compose.runtime.DisposableEffect(f.id) { onDispose { targets.forget(f.id) } }
                SideItem(
                    f.name, (view == DriveView.Folder && topOpen == f.id) || targets.hover == f.id, if (f.vault != null) Lucide.FolderLock else Lucide.Folder,
                    modifier = targets.place(f.id),
                ) { onPick(DriveView.Folder, f.id) }
                SpaceMenu(menu, { menu = false }) {
                    SpaceMenuItem(stringResource(Res.string.file_rename), Lucide.Pencil) { menu = false; onRename(f) }
                    SpaceMenuSeparator()
                    SpaceMenuItem(stringResource(Res.string.file_move_to_trash), Lucide.Trash2, danger = true) { menu = false; ctx.trash(listOf(f)) }
                    if (!holdsVault(state, f.id)) SpaceMenuItem(stringResource(Res.string.folder_delete), Lucide.Trash2, danger = true) { menu = false; onDelete(f) }
                }
            }
        }
    }
}

/** Trash, pinned to the sidebar's bottom-left corner (D-048). */
@Composable
private fun TrashItem(ctx: ScreenContext) {
    SideDivider()
    SideItem(stringResource(Res.string.nav_trash), false, Lucide.Trash2) { ctx.navigate(Section.Trash) }
}

/** On phones the sidebar slides in from the left over a scrim (Space's `.side-open`). */
@Composable
private fun FilesDrawer(ctx: ScreenContext, open: Boolean, onClose: () -> Unit, content: @Composable () -> Unit) {
    AnimatedVisibility(open, enter = fadeIn(spaceTween(DsMotion.durationLayerMs)), exit = fadeOut(spaceTween(DsMotion.durationLayerMs))) {
        Box(Modifier.fillMaxSize().background(Tg.colors.overlayScrim).clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClose))
    }
    AnimatedVisibility(
        open,
        enter = slideInHorizontally(spaceTween(DsMotion.durationLayerMs)) { -it },
        exit = slideOutHorizontally(spaceTween(DsMotion.durationLayerMs)) { -it },
    ) {
        BoxWithConstraints(Modifier.fillMaxHeight()) {
            val w = minOf(Tg.space.sizeSidebarFiles + Tg.space.space64 - Tg.space.space2, maxWidth * DRAWER_SHARE)
            Box(Modifier.width(w).fillMaxHeight().softShadow(Tg.space.sizeElevationPanel, RoundedCornerShape(Tg.space.radius0))) {
                com.teragram.ui.app.SpaceSidebar(w, bottom = { TrashItem(ctx) }) { content() }
            }
        }
    }
}

/** Space's phone drawer takes at most 82% of the width. */
private const val DRAWER_SHARE = 0.82f // od-ignore: Space's min(290px, 82%) drawer, a proportion

// ---- Bar ----

@Composable
private fun FilesBar(
    ctx: ScreenContext,
    state: DriveState,
    folderId: String,
    view: DriveView,
    width: Dp,
    phone: Boolean,
    query: String,
    onQuery: (String) -> Unit,
    grid: Boolean,
    onGrid: (Boolean) -> Unit,
    sort: SortKey,
    desc: Boolean,
    onSort: (SortKey) -> Unit,
    canWrite: Boolean,
    vaultId: String?,
    onSide: () -> Unit,
    onOpen: (String) -> Unit,
    onNewFolder: () -> Unit,
    onNewVault: (() -> Unit)?,
    onLinkChannel: (() -> Unit)?,
    onUpload: () -> Unit,
    onUploadFolder: (() -> Unit)?,
    onChangePassphrase: () -> Unit,
    onLockVault: () -> Unit,
) {
    // Space's container breakpoints on the main column: 720 folds the search and the Upload label, 560 the view tools.
    val compact = width < Tg.space.sizeBreakpointExpanded - Tg.space.space96 - Tg.space.space24
    val tight = width < Tg.space.sizeBreakpointMedium - Tg.space.space40
    var searchOpen by remember { mutableStateOf(false) }
    AppHead(null, start = if (phone) Tg.space.spaceInsetSm + Tg.space.space2 else Tg.space.spaceInsetMd) {
        if (compact && searchOpen && view == DriveView.Folder) {
            SearchField(query, onQuery, Modifier.weight(1f), autoFocus = true)
            TgIconButton(Lucide.X, stringResource(Res.string.common_close_search), { onQuery(""); searchOpen = false })
            return@AppHead
        }
        if (phone) TgIconButton(Lucide.List, stringResource(Res.string.files_open_side), onSide)
        TgIconButton(
            Lucide.ChevronLeft, stringResource(Res.string.files_up),
            { if (query.isNotBlank()) onQuery("") else state[folderId]?.parent?.let(onOpen) },
            enabled = view == DriveView.Folder && (folderId != DriveState.ROOT || query.isNotBlank()),
        )
        Crumbs(state, folderId, view, Modifier.weight(1f), onOpen)
        Row(horizontalArrangement = Arrangement.spacedBy(Tg.space.space6), verticalAlignment = Alignment.CenterVertically) {
            if (view == DriveView.Folder) {
                if (compact) TgIconButton(Lucide.Search, stringResource(Res.string.files_search_label), { searchOpen = true })
                else SearchField(query, onQuery, Modifier)
            }
            if (!tight) {
                Segmented(
                    listOf(Lucide.LayoutGrid to stringResource(Res.string.files_view_icons), Lucide.List to stringResource(Res.string.files_view_list)),
                    if (grid) 0 else 1, labels = false,
                ) { onGrid(it == 0) }
                SortButton(sort, desc, onSort)
            }
            if (vaultId != null) {
                TgIconButton(Lucide.KeyRound, stringResource(Res.string.vault_change_passphrase_label), onChangePassphrase)
                TgIconButton(Lucide.Lock, stringResource(Res.string.vault_lock), onLockVault)
            }
            if (tight) MoreButton(grid, onGrid, sort, desc, onSort, if (canWrite) onNewFolder else null, if (canWrite) onNewVault else null, onLinkChannel)
            else if (canWrite) NewButton(onNewFolder, onNewVault, onLinkChannel)
            if (canWrite) UploadButton(compact, onUpload, onUploadFolder)
        }
    }
}

/** Space's path: the Drive, then each folder, with small chevrons between; the open one in bold. */
@Composable
private fun Crumbs(state: DriveState, folderId: String, view: DriveView, modifier: Modifier, onOpen: (String) -> Unit) {
    val chain = remember(state, folderId) {
        val out = ArrayList<Node>()
        var cur = state[folderId]
        var guard = 0
        while (cur != null && cur.id != DriveState.ROOT && guard++ < MAX_DEPTH) { out.add(0, cur); cur = cur.parent?.let { state[it] } }
        out
    }
    val scroll = rememberScrollState()
    LaunchedEffect(chain.size) { scroll.scrollTo(scroll.maxValue) }
    Row(modifier.horizontalScroll(scroll), verticalAlignment = Alignment.CenterVertically) {
        if (view != DriveView.Folder) { Crumb(stringResource(view.label), true) {}; return@Row }
        Crumb(stringResource(Res.string.nav_drive), chain.isEmpty()) { onOpen(DriveState.ROOT) }
        chain.forEachIndexed { i, n ->
            Icon(Lucide.ChevronRight, null, tint = Tg.colors.textTertiary, modifier = Modifier.size(Tg.space.space12 + Tg.space.space2))
            Crumb(n.name, i == chain.lastIndex) { onOpen(n.id) }
        }
    }
}

@Composable
private fun Crumb(name: String, current: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val goTo = stringResource(Res.string.drive_go_to, name)
    Text(
        name, style = if (current) Tg.type.titleSm.copy(fontSize = Tg.type.labelLg.fontSize) else Tg.type.labelLg,
        color = if (current || hovered) Tg.colors.textPrimary else Tg.colors.textSecondary,
        maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.widthIn(max = Tg.space.sizeFilesSearch).clip(RoundedCornerShape(Tg.space.radiusControlSm))
            .then(
                if (current) Modifier.semantics { heading() }
                else Modifier.background(if (hovered) Tg.colors.bgNeutralSubtle else Color.Transparent)
                    .clickable(interaction, indication = null, role = Role.Button, onClickLabel = goTo, onClick = onClick).hoverable(interaction),
            )
            .padding(horizontal = Tg.space.spaceInsetSm, vertical = Tg.space.space4),
    )
}

/** Space's `.f-search`: 36 tall, 210 wide, 260 while typing, on the field colour with a hairline. */
@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit, modifier: Modifier, autoFocus: Boolean = false) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val width by animateDpAsState(if (focused || query.isNotEmpty()) Tg.space.sizeFilesSearch + Tg.space.space48 + Tg.space.space2 else Tg.space.sizeFilesSearch, spaceTween(DsMotion.durationLongMs))
    val shape = RoundedCornerShape(Tg.space.radiusControl)
    val focus = remember { FocusRequester() }
    if (autoFocus) LaunchedEffect(Unit) { focus.requestFocus() }
    val label = stringResource(Res.string.files_search_label)
    Row(
        modifier.then(if (modifier == Modifier) Modifier.width(width) else Modifier).height(Tg.space.sizeControlMd)
            .clip(shape).background(Tg.colors.bgField)
            .border(Tg.space.borderWidth1, if (focused) Tg.colors.borderAccent else Tg.colors.borderSubtle, shape)
            .padding(horizontal = Tg.space.spaceInsetMd),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm),
    ) {
        Icon(Lucide.Search, null, tint = Tg.colors.textTertiary, modifier = Modifier.size(Tg.space.sizeIconSm))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) Text(stringResource(Res.string.files_search_hint), style = Tg.type.bodyMd, color = Tg.colors.textTertiary, maxLines = 1)
            BasicTextField(
                query, onQuery, singleLine = true, interactionSource = interaction,
                textStyle = Tg.type.bodyMd.copy(color = Tg.colors.textPrimary), cursorBrush = SolidColor(Tg.colors.borderFocus),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = label },
            )
        }
    }
}

@Composable
private fun SortButton(sort: SortKey, desc: Boolean, onSort: (SortKey) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TgIconButton(Lucide.ArrowUpDown, stringResource(Res.string.files_sort), { open = true })
        SpaceMenu(open, { open = false }) { SortItems(sort, desc) { open = false; onSort(it) } }
    }
}

@Composable
private fun SortItems(sort: SortKey, desc: Boolean, onSort: (SortKey) -> Unit) {
    SortKey.entries.forEach { k ->
        val on = k == sort
        SpaceMenuItem(stringResource(k.label), if (on) (if (desc) Lucide.ArrowDown else Lucide.ArrowUp) else null) { onSort(k) }
    }
}

/** Space's folder-plus button: a small menu to make a folder or, here, a Vault. */
@Composable
private fun NewButton(onNewFolder: () -> Unit, onNewVault: (() -> Unit)?, onLinkChannel: (() -> Unit)?) {
    var open by remember { mutableStateOf(false) }
    Box {
        TgIconButton(Lucide.FolderPlus, stringResource(Res.string.files_new), { if (onNewVault == null && onLinkChannel == null) onNewFolder() else open = true })
        SpaceMenu(open, { open = false }) {
            SpaceMenuItem(stringResource(Res.string.drive_new_folder), Lucide.FolderPlus) { open = false; onNewFolder() }
            if (onNewVault != null) SpaceMenuItem(stringResource(Res.string.vault_new), Lucide.FolderLock) { open = false; onNewVault() }
            if (onLinkChannel != null) SpaceMenuItem(stringResource(Res.string.channel_link), Lucide.Radio) { open = false; onLinkChannel() }
        }
    }
}

/** Space's Upload: the accent button, with a menu for files or a whole folder. Icon only when the window is narrow. */
@Composable
private fun UploadButton(compact: Boolean, onUpload: () -> Unit, onUploadFolder: (() -> Unit)?) {
    var open by remember { mutableStateOf(false) }
    val go = { if (onUploadFolder == null) onUpload() else open = true }
    Box {
        if (compact) {
            Box(
                Modifier.size(Tg.space.sizeControlMd).clip(RoundedCornerShape(Tg.space.radiusControl)).background(Tg.colors.bgActionPrimary)
                    .clickable(role = Role.Button, onClickLabel = stringResource(Res.string.common_upload)) { go() },
                contentAlignment = Alignment.Center,
            ) { Icon(Lucide.Upload, stringResource(Res.string.common_upload), tint = Tg.colors.textOnAction, modifier = Modifier.size(Tg.space.sizeIconSm)) }
        } else {
            TgButton(stringResource(Res.string.common_upload), go, icon = Lucide.Upload, small = true)
        }
        SpaceMenu(open, { open = false }) {
            SpaceMenuItem(stringResource(Res.string.files_upload_files), Lucide.Upload) { open = false; onUpload() }
            if (onUploadFolder != null) SpaceMenuItem(stringResource(Res.string.files_upload_folder), Lucide.FolderUp) { open = false; onUploadFolder() }
        }
    }
}

/** On narrow windows the view tools fold into one menu (Space's `[data-act=more]`). */
@Composable
private fun MoreButton(grid: Boolean, onGrid: (Boolean) -> Unit, sort: SortKey, desc: Boolean, onSort: (SortKey) -> Unit, onNewFolder: (() -> Unit)?, onNewVault: (() -> Unit)?, onLinkChannel: (() -> Unit)?) {
    var open by remember { mutableStateOf(false) }
    Box {
        TgIconButton(Lucide.Ellipsis, stringResource(Res.string.files_view), { open = true })
        SpaceMenu(open, { open = false }) {
            SpaceMenuItem(stringResource(Res.string.files_view_icons), if (grid) Lucide.Check else Lucide.LayoutGrid) { open = false; onGrid(true) }
            SpaceMenuItem(stringResource(Res.string.files_view_list), if (!grid) Lucide.Check else Lucide.List) { open = false; onGrid(false) }
            SpaceMenuSeparator()
            SortItems(sort, desc) { open = false; onSort(it) }
            if (onNewFolder != null) {
                SpaceMenuSeparator()
                SpaceMenuItem(stringResource(Res.string.drive_new_folder), Lucide.FolderPlus) { open = false; onNewFolder() }
                if (onNewVault != null) SpaceMenuItem(stringResource(Res.string.vault_new), Lucide.FolderLock) { open = false; onNewVault() }
                if (onLinkChannel != null) SpaceMenuItem(stringResource(Res.string.channel_link), Lucide.Radio) { open = false; onLinkChannel() }
            }
        }
    }
}

// ---- Items ----

/**
 * Space's item gestures: a mouse click selects (with ⌘ or Ctrl to add, Shift for a range), a second
 * click opens; a touch opens, a long press starts selecting; a right click or Shift+F10 opens the menu.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.fileGestures(
    name: String,
    selected: Boolean,
    onPress: (PressInfo) -> Unit,
    onOpen: () -> Unit,
    onLong: () -> Unit,
    onSecondary: (Offset) -> Unit,
    interaction: MutableInteractionSource,
): Modifier {
    val info = remember { PressInfo() }
    val doubleMs = LocalViewConfiguration.current.doubleTapTimeoutMillis
    var lastClick by remember { mutableLongStateOf(0L) }
    val secondary by rememberUpdatedState(onSecondary)
    val openLabel = stringResource(Res.string.file_open)
    val moreLabel = stringResource(Res.string.file_more_actions, name)
    return this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val e = awaitPointerEvent(PointerEventPass.Initial)
                    if (e.type != PointerEventType.Press) continue
                    info.touch = e.changes.firstOrNull()?.type == PointerType.Touch
                    info.toggle = e.keyboardModifiers.isMetaPressed || e.keyboardModifiers.isCtrlPressed
                    info.range = e.keyboardModifiers.isShiftPressed
                    if (e.buttons.isSecondaryPressed) {
                        e.changes.firstOrNull()?.let { secondary(it.position); it.consume() }
                    }
                }
            }
        }
        .combinedClickable(
            interactionSource = interaction, indication = null, role = Role.Button,
            onLongClick = onLong,
            onClick = {
                val now = System.currentTimeMillis()
                if (!info.touch && !info.toggle && !info.range && now - lastClick < doubleMs) { lastClick = 0L; onOpen() }
                else { lastClick = now; onPress(info) }
                info.touch = false; info.toggle = false; info.range = false
            },
        )
        .hoverable(interaction)
        .onPreviewKeyEvent { e ->
            if (e.type == KeyEventType.KeyDown && (e.key == Key.Enter || e.key == Key.NumPadEnter)) { onOpen(); true } else false
        }
        .semantics {
            this.selected = selected
            customActions = listOf(
                CustomAccessibilityAction(openLabel) { onOpen(); true },
                CustomAccessibilityAction(moreLabel) { secondary(Offset.Zero); true },
            )
        }
}

/** The item menu, opened where the pointer was. */
@Composable
private fun PointerMenu(at: Offset?, onDismiss: () -> Unit, menu: @Composable (() -> Unit) -> Unit) {
    if (at == null) return
    Box(Modifier.offset { IntOffset(at.x.roundToInt(), at.y.roundToInt()) }.size(Tg.space.space0)) {
        SpaceMenu(true, onDismiss, offset = DpOffset(Tg.space.space0, Tg.space.space0)) { menu(onDismiss) }
    }
}

/** Space's round check in an item's corner: shown on hover, while selecting, and when picked. */
@Composable
private fun CheckDot(on: Boolean, visible: Boolean, name: String, modifier: Modifier, onToggle: () -> Unit) {
    val label = stringResource(Res.string.files_select_item, name)
    Box(
        modifier.size(Tg.space.space24 - Tg.space.space2).clip(CircleShape)
            .background(if (!visible) Color.Transparent else if (on) Tg.colors.bgActionPrimary else Tg.colors.overlayScrim)
            .border(Tg.space.borderWidth1 + Tg.space.borderWidth1 / 2, if (!visible) Color.Transparent else if (on) Tg.colors.bgActionPrimary else Tg.colors.textTertiary, CircleShape)
            .clickable(enabled = visible, role = Role.Checkbox, onClickLabel = label, onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        if (on && visible) Icon(Lucide.Check, null, tint = Tg.colors.textOnAction, modifier = Modifier.size(Tg.space.space12 + Tg.space.borderWidth1))
    }
}

/** A picture or video's thumbnail in Space's frame, the file's art until it loads, and a play mark on videos. */
@Composable
private fun ItemThumb(ctx: ScreenContext, n: Node, artW: Dp, artH: Dp, small: Boolean, locked: Boolean) {
    val kind = n.kind()
    val art: @Composable () -> Unit = { FileArt(kind, n.name, Modifier.size(artW, artH), folder = n, locked = locked, small = small) }
    if (!com.teragram.core.media.FileKinds.thumbnailable(n.name, n.mime)) { art(); return }
    val radius = if (small) Tg.space.radius4 else Tg.space.radius8
    Box(contentAlignment = Alignment.Center) {
        NodeThumbnail(
            ctx.drive, n,
            Modifier.fillMaxSize().then(if (small) Modifier else Modifier.softShadow(Tg.space.sizeElevationCard, RoundedCornerShape(radius)))
                .clip(RoundedCornerShape(radius)),
            maxDimension = if (small) 96 else 320,
        ) { Box(Modifier.fillMaxSize().background(Tg.colors.surfaceRaised), contentAlignment = Alignment.Center) { art() } }
        // PDF, PSD, AI and HEIC say what they are in a corner (D-064); too small to read on list icons.
        if (!small) TypeTag(n, Modifier.align(Alignment.BottomStart).padding(Tg.space.space6))
        if (kind == FileKind.Video) {
            val d = if (small) Tg.space.space16 else Tg.space.space24 + Tg.space.space2
            Box(Modifier.size(d).clip(CircleShape).background(Tg.colors.overlayScrim), contentAlignment = Alignment.Center) {
                Icon(Lucide.Play, null, tint = Tg.colors.surfaceToneIcon, modifier = Modifier.size(if (small) Tg.space.space8 else Tg.space.space12))
            }
        }
    }
}

/** Space's icon-view tile (`.f-tile`): art in a 92 by 76 box, two lines of name, one of meta. */
@Composable
private fun FileTile(
    ctx: ScreenContext,
    n: Node,
    meta: String,
    phone: Boolean,
    selected: Boolean,
    checks: Boolean,
    desktop: Boolean,
    modifier: Modifier,
    onPress: (PressInfo) -> Unit,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onLong: () -> Unit,
    onMenuOpen: () -> Unit,
    menu: @Composable (() -> Unit) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var menuAt by remember { mutableStateOf<Offset?>(null) }
    val unlocked by ctx.drive.unlockedVaults.collectAsState()
    val shape = RoundedCornerShape(Tg.space.radius12 + Tg.space.space2)
    Box(
        modifier.fillMaxWidth().clip(shape)
            // Finder marks a pick on the icon and the name, not the whole tile; touch keeps the tile fill.
            .background(if (!desktop && selected) Tg.colors.bgAccentSubtle else if (!desktop && hovered) Tg.colors.bgItemHover else Color.Transparent)
            .fileGestures(n.name, selected, onPress, onOpen, onLong, { onMenuOpen(); menuAt = it }, interaction),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(
                start = if (phone) Tg.space.space4 else Tg.space.space6, end = if (phone) Tg.space.space4 else Tg.space.space6,
                top = if (phone) Tg.space.spaceInsetSm + Tg.space.space2 else Tg.space.spaceInsetMd,
                bottom = if (phone) Tg.space.spaceInsetSm else Tg.space.spaceInsetSm + Tg.space.space2,
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val finderPick = desktop && selected
            Box(
                Modifier.size(
                    if (phone) Tg.space.space80 else Tg.space.sizeFilesThumbWidth,
                    if (phone) Tg.space.space64 + Tg.space.space2 else Tg.space.sizeFilesThumbHeight,
                ).clip(RoundedCornerShape(Tg.space.radius8))
                    .background(if (finderPick) Tg.colors.bgNeutralSubtlePressed else Color.Transparent),
                contentAlignment = Alignment.Center,
            ) { ItemThumb(ctx, n, Tg.space.sizeFilesIconWidth, Tg.space.sizeFilesIconHeight, small = false, locked = n.vault != null && n.id !in unlocked) }
            Text(
                // Breaks at dashes, underscores and before the extension, never mid-".zip" (owner, 2026-12-16).
                remember(n.name) { com.teragram.core.media.NameBreaks.wrappable(n.name) }, style = Tg.type.bodySm, color = if (finderPick) Tg.colors.textOnAction else Tg.colors.textPrimary, textAlign = TextAlign.Center,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = Tg.space.spaceStackSm)
                    .clip(RoundedCornerShape(Tg.space.radius4))
                    .background(if (finderPick) Tg.colors.bgActionPrimary else Color.Transparent)
                    .padding(horizontal = if (finderPick) Tg.space.space4 else Tg.space.space0),
            )
            Text(
                meta, style = Tg.type.labelSm.copy(fontFeatureSettings = "tnum"), color = Tg.colors.textTertiary, textAlign = TextAlign.Center,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = Tg.space.space2 + Tg.space.borderWidth1),
            )
        }
        if (checks) CheckDot(selected, true, n.name, Modifier.align(Alignment.TopStart).padding(Tg.space.spaceInsetSm), onToggle)
        PointerMenu(menuAt, { menuAt = null }, menu)
    }
}

/** Which list columns fit (Space hides Kind under 760 and Added under 500). */
private enum class ListColumns(val date: Boolean, val kind: Boolean) {
    Full(true, true), Medium(true, false), Narrow(false, false);

    companion object {
        @Composable
        fun of(width: Dp) = when {
            width >= Tg.space.sizeBreakpointExpanded - Tg.space.space80 -> Full
            width >= Tg.space.sizeBreakpointMedium - Tg.space.space96 - Tg.space.space4 -> Medium
            else -> Narrow
        }
    }
}

@Composable
private fun RowScope.Cells(cols: ListColumns, name: @Composable RowScope.() -> Unit, date: @Composable () -> Unit, size: @Composable () -> Unit, kind: @Composable () -> Unit) {
    name()
    if (cols.date) Box(Modifier.width(if (cols.kind) Tg.space.sizeFilesColDate else Tg.space.sizeFilesColKind + Tg.space.space2)) { date() }
    Box(Modifier.width(if (cols == ListColumns.Narrow) Tg.space.space64 + Tg.space.space8 else if (cols.kind) Tg.space.sizeFilesColSize else Tg.space.space64 + Tg.space.space12)) { size() }
    if (cols.kind) Box(Modifier.width(Tg.space.sizeFilesColKind)) { kind() }
}

/** Space's sticky list header: 38 tall, 12 px faint labels that sort when clicked. */
@Composable
private fun ListHeader(cols: ListColumns, sort: SortKey, desc: Boolean, onSort: (SortKey) -> Unit) {
    Column(Modifier.fillMaxWidth().background(Tg.colors.surfaceBase).padding(bottom = Tg.space.space4)) {
        Row(
            Modifier.fillMaxWidth().height(Tg.space.sizeRowFileHead).padding(horizontal = Tg.space.spaceInsetLg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm),
        ) {
            Spacer(Modifier.width(Tg.space.space24 + Tg.space.space4))
            Cells(
                cols,
                name = { Box(Modifier.weight(1f)) { HeadCell(SortKey.Name, Res.string.files_col_name, sort, desc, onSort) } },
                date = { HeadCell(SortKey.Date, Res.string.files_col_added, sort, desc, onSort) },
                size = { HeadCell(SortKey.Size, Res.string.files_col_size, sort, desc, onSort) },
                kind = { HeadCell(SortKey.Kind, Res.string.files_col_kind, sort, desc, onSort) },
            )
            Spacer(Modifier.width(Tg.space.sizeControlMd))
        }
        Hairline()
    }
}

@Composable
private fun HeadCell(k: SortKey, label: StringResource, sort: SortKey, desc: Boolean, onSort: (SortKey) -> Unit) {
    val on = k == sort
    Row(
        Modifier.clip(RoundedCornerShape(Tg.space.radius4)).clickable(role = Role.Button) { onSort(k) },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tg.space.space4),
    ) {
        Text(stringResource(label), style = Tg.type.labelSm, color = if (on) Tg.colors.textSecondary else Tg.colors.textTertiary, maxLines = 1)
        if (on) Icon(if (desc) Lucide.ArrowDown else Lucide.ArrowUp, null, tint = Tg.colors.textSecondary, modifier = Modifier.size(Tg.space.space12))
    }
}

/** Space's list row (`.f-row`): check, art and name, added, size, kind, and the actions button. */
@Composable
private fun FileListRow(
    ctx: ScreenContext,
    n: Node,
    cols: ListColumns,
    even: Boolean,
    sizeText: String,
    selected: Boolean,
    checks: Boolean,
    desktop: Boolean,
    modifier: Modifier,
    onPress: (PressInfo) -> Unit,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onLong: () -> Unit,
    onMenuOpen: () -> Unit,
    menu: @Composable (() -> Unit) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var menuAt by remember { mutableStateOf<Offset?>(null) }
    var moreOpen by remember { mutableStateOf(false) }
    val unlocked by ctx.drive.unlockedVaults.collectAsState()
    val shape = RoundedCornerShape(Tg.space.radiusControl)
    Box(modifier.padding(horizontal = Tg.space.spaceInsetSm + Tg.space.space2)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Tg.space.sizeRowFile).clip(shape)
                .background(
                    when {
                        selected -> Tg.colors.bgAccentSubtle
                        hovered -> Tg.colors.bgItemHover
                        even -> Tg.colors.bgItemAlt
                        else -> Color.Transparent
                    },
                )
                .fileGestures(n.name, selected, onPress, onOpen, onLong, { onMenuOpen(); menuAt = it }, interaction)
                .padding(horizontal = Tg.space.space6),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm),
        ) {
            // Finder's list has no check column; touch shows one while selecting.
            if (checks) Box(Modifier.width(Tg.space.space24 + Tg.space.space4), contentAlignment = Alignment.Center) {
                CheckDot(selected, true, n.name, Modifier, onToggle)
            }
            Cells(
                cols,
                name = {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm + Tg.space.space2)) {
                        Box(Modifier.size(Tg.space.space32 - Tg.space.space2), contentAlignment = Alignment.Center) {
                            ItemThumb(ctx, n, Tg.space.space24 + Tg.space.space4, Tg.space.space24 + Tg.space.space4, small = true, locked = n.vault != null && n.id !in unlocked)
                        }
                        MiddleText(n.name, style = Tg.type.bodyMd, color = Tg.colors.textPrimary, modifier = Modifier.weight(1f, fill = false))
                        if (n.starred) Icon(Lucide.Star, stringResource(Res.string.file_starred), tint = Tg.colors.iconAccent, modifier = Modifier.size(Tg.space.sizeIconSm - Tg.space.space4))
                        OfflineMark(ctx, n)
                    }
                },
                date = { Text(relativeWhen(n.addedAt), style = Tg.type.bodyMd.copy(fontFeatureSettings = "tnum"), color = Tg.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                size = { Text(sizeText, style = Tg.type.bodyMd.copy(fontFeatureSettings = "tnum"), color = Tg.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                kind = { Text(n.kind().label(), style = Tg.type.bodyMd, color = Tg.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
            Box(Modifier.size(Tg.space.sizeControlMd), contentAlignment = Alignment.Center) {
                TgIconButton(Lucide.Ellipsis, stringResource(Res.string.file_more_actions, n.name), { onMenuOpen(); moreOpen = true }, tint = Tg.colors.textTertiary, modifier = Modifier.size(Tg.space.sizeControlSm))
                SpaceMenu(moreOpen, { moreOpen = false }) { menu { moreOpen = false } }
            }
        }
        PointerMenu(menuAt, { menuAt = null }, menu)
    }
}

/** Space's footer: "Show all" past the first page, then the item count. */
@Composable
private fun FilesFooter(total: Int, limit: Int, onShowAll: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (total > limit) TgButton(
            stringResource(Res.string.files_show_all, formatCount(total)), onShowAll, kind = ButtonKind.Ghost,
            modifier = Modifier.padding(top = Tg.space.spaceInsetLg),
        )
        CountFooter(pluralStringResource(Res.plurals.files_items, total, formatCount(total)))
    }
}

@Composable
private fun FilesEmpty(view: DriveView, query: String, vaultRoot: Boolean, touch: Boolean) {
    when {
        query.isNotBlank() -> SpaceEmpty(Lucide.Search, stringResource(Res.string.files_no_results_title), stringResource(Res.string.files_no_results_body, query.trim()))
        view != DriveView.Folder -> SpaceEmpty(
            view.icon, stringResource(Res.string.drive_view_empty_title),
            stringResource(
                when (view) {
                    DriveView.Starred -> Res.string.drive_view_starred_empty
                    DriveView.Offline -> Res.string.drive_view_offline_empty
                    else -> Res.string.drive_view_recents_empty
                },
            ),
        )
        vaultRoot -> SpaceEmpty(Lucide.Lock, stringResource(Res.string.vault_ready_title), stringResource(Res.string.vault_empty_body))
        else -> SpaceEmpty(
            Lucide.Folder, stringResource(Res.string.drive_folder_empty_title),
            stringResource(if (touch) Res.string.files_empty_hint_tap else Res.string.files_empty_hint_drag),
        )
    }
}

// ---- Selection bar ----

/**
 * Space's `.f-selbar`: a floating bar at the bottom of the window with the count and the actions for
 * the picked items. It pops in from 10 dp below at 97% scale.
 */
@Composable
private fun SelectionBar(
    picked: List<Node>,
    modifier: Modifier,
    onDownload: () -> Unit,
    onRename: (Node) -> Unit,
    onMove: () -> Unit,
    onTrash: () -> Unit,
    onClear: () -> Unit,
    more: @Composable (Node, () -> Unit) -> Unit,
) {
    val density = LocalDensity.current
    val rise = with(density) { (Tg.space.spaceInsetSm + Tg.space.space2).roundToPx() }
    AnimatedVisibility(
        picked.isNotEmpty(), modifier,
        enter = fadeIn(spaceTween(DsMotion.durationToastMs)) + slideInVertically(spaceTween(DsMotion.durationToastMs)) { rise } +
            scaleIn(spaceTween(DsMotion.durationToastMs), initialScale = DsMotion.scalePress),
        exit = fadeOut(spaceTween(DsMotion.durationMediumExitMs)),
    ) {
        val shape = RoundedCornerShape(Tg.space.radiusContainer)
        var last by remember { mutableStateOf(picked) }
        if (picked.isNotEmpty()) last = picked
        Row(
            Modifier.padding(horizontal = Tg.space.spaceInsetMd).softShadow(Tg.space.sizeElevationPanel, shape).clip(shape)
                .background(Tg.colors.surfaceOverlay).border(Tg.space.borderWidth1, Tg.colors.surfaceGlassLineStrong, shape)
                .horizontalScroll(rememberScrollState()).padding(Tg.space.space6),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Tg.space.space2),
        ) {
            Text(
                pluralStringResource(Res.plurals.drive_selected, last.size, formatCount(last.size)), style = Tg.type.labelMd.copy(fontWeight = Tg.type.labelCta.fontWeight),
                color = Tg.colors.textPrimary, maxLines = 1, modifier = Modifier.padding(start = Tg.space.spaceInsetSm, end = Tg.space.spaceInsetSm + Tg.space.space2),
            )
            if (last.any { !it.folder }) SelButton(Lucide.Download, stringResource(Res.string.common_download), onClick = onDownload)
            if (last.size == 1) SelButton(Lucide.Pencil, stringResource(Res.string.file_rename)) { onRename(last[0]) }
            SelButton(Lucide.FolderInput, stringResource(Res.string.files_sel_move), onClick = onMove)
            SelButton(Lucide.Trash2, stringResource(Res.string.files_sel_trash), danger = true, onClick = onTrash)
            if (last.size == 1) {
                var open by remember { mutableStateOf(false) }
                Box {
                    SelButton(Lucide.Ellipsis, null, spoken = stringResource(Res.string.files_more)) { open = true }
                    SpaceMenu(open, { open = false }) { more(last[0]) { open = false } }
                }
            }
            SelButton(Lucide.X, null, spoken = stringResource(Res.string.drive_stop_selecting), onClick = onClear)
        }
    }
}

/** Space's `.sel-btn`: 36 tall, 12 a side, a 17 dp icon and a 13 px label. */
@Composable
private fun SelButton(icon: ImageVector, label: String?, danger: Boolean = false, spoken: String? = null, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val ink = if (danger) Tg.colors.textDanger else Tg.colors.textPrimary
    Row(
        Modifier.height(Tg.space.sizeControlMd).clip(RoundedCornerShape(Tg.space.radiusControl))
            .background(if (hovered) Tg.colors.bgNeutralSubtle else Color.Transparent)
            .clickable(interaction, indication = null, role = Role.Button, onClick = onClick).hoverable(interaction)
            .then(if (spoken != null) Modifier.semantics { contentDescription = spoken } else Modifier)
            .padding(horizontal = Tg.space.spaceInsetMd),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Tg.space.space6),
    ) {
        Icon(icon, null, tint = ink, modifier = Modifier.size(Tg.space.sizeIconSm))
        if (label != null) Text(label, style = Tg.type.labelMd, color = ink, maxLines = 1)
    }
}

/** Sidebar folders a drag can land on, and the folder the pointer is over now. */
private class DropTargets {
    private val places = mutableMapOf<String, androidx.compose.ui.layout.LayoutCoordinates>()
    var hover by mutableStateOf<String?>(null)
    fun place(id: String): Modifier = Modifier.onGloballyPositioned { places[id] = it }
    fun forget(id: String) { places.remove(id) }
    fun at(inWindow: Offset): String? = places.entries.firstOrNull { (_, c) ->
        c.isAttached && androidx.compose.ui.geometry.Rect(c.localToWindow(Offset.Zero), c.size.let { androidx.compose.ui.geometry.Size(it.width.toFloat(), it.height.toFloat()) }).contains(inWindow)
    }?.key
}

/**
 * Finder's drag-to-select: a box drawn from empty space picks every item it touches.
 * Items report where they are while on screen; Cmd/Ctrl or Shift adds to the current selection.
 */
private class Marquee(val targets: DropTargets) {
    private val items = mutableMapOf<String, androidx.compose.ui.layout.LayoutCoordinates>()
    var container: androidx.compose.ui.layout.LayoutCoordinates? = null
    var box by mutableStateOf<androidx.compose.ui.geometry.Rect?>(null)

    /** Finder's drag to move: what's being dragged, where the pointer is, and the folder under it. */
    var dragging by mutableStateOf<Set<String>?>(null)
    var pointer by mutableStateOf(Offset.Zero)

    fun itemAt(p: Offset): String? = items.entries.firstOrNull { (_, c) -> boundsOf(c)?.contains(p) == true }?.key

    /** The folder under [p]: a tile here, else a folder in the sidebar. */
    fun folderAt(p: Offset): String? {
        itemAt(p)?.let { return it }
        val inWindow = container?.takeIf { it.isAttached }?.localToWindow(p) ?: return null
        return targets.at(inWindow)
    }

    @Composable
    fun Track(id: String) = androidx.compose.runtime.DisposableEffect(id) { onDispose { items.remove(id) } }

    fun item(id: String): Modifier = Modifier.onGloballyPositioned { items[id] = it }

    private fun boundsOf(c: androidx.compose.ui.layout.LayoutCoordinates) =
        container?.takeIf { it.isAttached && c.isAttached }?.localBoundingBoxOf(c, false)

    fun onItem(p: Offset) = items.values.any { boundsOf(it)?.contains(p) == true }
    fun hits(r: androidx.compose.ui.geometry.Rect) = items.filter { (_, c) -> boundsOf(c)?.overlaps(r) == true }.keys
}

@Composable
private fun Modifier.marquee(
    m: Marquee,
    enabled: Boolean,
    current: () -> Set<String>,
    canDrop: (Set<String>, String) -> Boolean = { _, _ -> false },
    onDrop: (Set<String>, String) -> Unit = { _, _ -> },
    onSelect: (Set<String>) -> Unit,
): Modifier {
    if (!enabled) return this
    val fill = Tg.colors.bgAccentSubtle
    val line = Tg.colors.borderAccent
    val stroke = with(androidx.compose.ui.platform.LocalDensity.current) { Tg.space.borderWidth1.toPx() }
    val drop by rememberUpdatedState(onDrop)
    val allowed by rememberUpdatedState(canDrop)
    return this
        .onGloballyPositioned { m.container = it }
        .pointerInput(m) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (down.type != PointerType.Mouse || !down.pressed || currentEvent.buttons.isSecondaryPressed) return@awaitEachGesture
                val grabbed = m.itemAt(down.position)
                if (grabbed != null) {
                    // Dragging an item moves it (with the rest of the selection) onto a folder, as in Finder.
                    val ids = current().takeIf { grabbed in it } ?: setOf(grabbed)
                    var moved = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        if (!moved && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) { moved = true; m.dragging = ids }
                        if (moved) {
                            change.consume()
                            m.pointer = change.position
                            m.targets.hover = m.folderAt(change.position)?.takeIf { allowed(ids, it) }
                        }
                    }
                    val target = m.targets.hover
                    m.dragging = null
                    m.targets.hover = null
                    if (moved && target != null) drop(ids, target)
                    return@awaitEachGesture
                }
                val mods = currentEvent.keyboardModifiers
                val base = if (mods.isMetaPressed || mods.isCtrlPressed || mods.isShiftPressed) current() else emptySet()
                var dragging = false
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    if (!dragging && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) dragging = true
                    if (dragging) {
                        change.consume()
                        val a = down.position
                        val b = change.position
                        val r = androidx.compose.ui.geometry.Rect(minOf(a.x, b.x), minOf(a.y, b.y), maxOf(a.x, b.x), maxOf(a.y, b.y))
                        m.box = r
                        onSelect(base + m.hits(r))
                    }
                }
                m.box = null
            }
        }
        .drawWithContent {
            drawContent()
            m.dragging?.let { _ ->
                // A small badge under the pointer while dragging; the folder under it lights up.
                val r = androidx.compose.ui.geometry.Rect(m.pointer.x + stroke * 8, m.pointer.y + stroke * 8, m.pointer.x + stroke * 32, m.pointer.y + stroke * 32)
                drawRoundRect(line, r.topLeft, r.size, androidx.compose.ui.geometry.CornerRadius(r.width / 2))
            }
            m.box?.let { r ->
                drawRect(fill, r.topLeft, r.size)
                drawRect(line, r.topLeft, r.size, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
            }
        }
}

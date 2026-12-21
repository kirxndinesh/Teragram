package com.teragram.ui.app

import androidx.compose.foundation.border
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.ui.draw.blur
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import com.teragram.ui.components.EmptyState
import ds.tokens.DsMotion
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import org.jetbrains.compose.resources.pluralStringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onKeyEvent
import com.teragram.ui.screens.TransferLine
import com.teragram.core.transfer.Transfer
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.material3.ripple
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import com.composables.icons.lucide.Cloud
import com.teragram.ui.components.CircleButton
import com.teragram.ui.components.FloatingPanel
import com.teragram.ui.components.SearchPill
import com.teragram.ui.components.softShadow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.teragram.ui.res.*
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import com.composables.icons.lucide.ArrowUpDown
import com.composables.icons.lucide.Clapperboard
import com.composables.icons.lucide.Folder
import com.composables.icons.lucide.House
import com.composables.icons.lucide.Images
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import com.teragram.core.app.AppApi
import com.teragram.core.app.DriveApi
import com.teragram.core.app.TransferApi
import com.teragram.core.drive.DriveState
import com.teragram.core.drive.Node
import com.teragram.ui.components.TgIconButton
import com.teragram.ui.screens.DriveScreen
import com.teragram.ui.screens.HomeScreen
import com.teragram.ui.screens.MediaScreen
import com.teragram.ui.screens.PhotosScreen
import com.teragram.ui.screens.SearchResults
import com.teragram.ui.screens.SettingsScreen
import com.teragram.ui.screens.TransfersScreen
import com.teragram.ui.screens.TrashScreen
import com.teragram.ui.theme.Tg
import com.teragram.ui.theme.TheatreTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Menu and keyboard commands from the desktop app (APP-4). */
enum class Command { Search, Upload, NewFolder, Home, Drive, Media, Photos, Transfers, Settings }

enum class Section(val label: StringResource, val icon: ImageVector) {
    Home(Res.string.nav_home, Lucide.House),
    Drive(Res.string.nav_drive, Lucide.Folder),
    Media(Res.string.nav_media, Lucide.Clapperboard),
    Photos(Res.string.nav_photos, Lucide.Images),
    Transfers(Res.string.nav_transfers, Lucide.ArrowUpDown),
    Trash(Res.string.nav_trash, Lucide.Trash2),
    Settings(Res.string.nav_settings, Lucide.Settings),
}

/** Window classes from DESIGN.md (compact < 600, medium 600–840, expanded > 840). */
object Breakpoints {
    val expanded = Tg.space.sizeBreakpointExpanded
    /** From here the rail replaces the phone's bottom bar (tablets in portrait). */
    val medium = Tg.space.sizeBreakpointMedium
    /** Drive shows its detail panel from here; below it the list keeps the whole panel (D-022). */
    val detail = Tg.space.sizeBreakpointDetail
}

/** What every screen gets: the app, the account, platform hooks, messages and navigation. */
class ScreenContext(
    val app: AppApi,
    val drive: DriveApi,
    val transfers: TransferApi,
    val platform: AppPlatform,
    val snackbar: SnackbarHostState,
    val scope: CoroutineScope,
    val folder: MutableState<String>,
    val initialFocus: String?,
    val navigate: (Section) -> Unit,
) {
    /** Renders only: open Delete folder on this folder, at its second step when the flag is set. */
    var initialDelete: Pair<String, Boolean>? = null

    /**
     * The file open in the preview window (owner, 2026-12-16): its own window, the file manager's
     * size, over whatever opened it. [photos] are the pictures beside it, for previous and next.
     */
    val viewing = mutableStateOf<Viewing?>(null)

    fun preview(node: Node, photos: List<Node> = emptyList()) {
        viewing.value = Viewing(node, photos.ifEmpty { listOf(node) })
    }

    /** Files cut or copied and waiting for Paste (D-058); kept while the app runs. */
    val clipboard = mutableStateOf<FileClipboard?>(null)

    /** Bumped by the New folder command; the Drive screen opens its dialog when it changes. */
    val newFolderRequests = androidx.compose.runtime.mutableIntStateOf(0)

    /**
     * Shows a short message; [undo] adds an Undo action (DESIGN.md copy rules). Takes text that is
     * already localised (or comes from core, still English: APP-6 follow-up); prefer [say] with a resource.
     */
    fun sayText(message: String, undo: (suspend () -> Unit)? = null) {
        scope.launch {
            // With an action Material keeps the bar up until dismissed; every message leaves after the toast time.
            val r = kotlinx.coroutines.withTimeoutOrNull(DsMotion.toastDurationMs.toLong()) {
                snackbar.showSnackbar(
                    message, actionLabel = if (undo != null) getString(Res.string.common_undo) else null,
                    withDismissAction = undo == null, duration = androidx.compose.material3.SnackbarDuration.Indefinite,
                )
            }
            if (r == SnackbarResult.ActionPerformed) undo?.invoke()
        }
    }

    /** A localised message (APP-6): resolved here, so it works from callbacks and coroutines too. */
    fun say(message: StringResource, vararg args: Any, undo: (suspend () -> Unit)? = null) {
        scope.launch { sayText(getString(message, *args), undo) }
    }

    /** A localised message that depends on a count (plural rules differ per language). */
    fun sayPlural(message: PluralStringResource, count: Int, vararg args: Any, undo: (suspend () -> Unit)? = null) {
        scope.launch { sayText(getPluralString(message, count, *args), undo) }
    }

    /** "Uploading photo.jpg" or "Uploading 12 items". */
    fun sayUploading(files: List<java.io.File>) {
        if (files.size == 1) say(Res.string.upload_started_one, files[0].name)
        else sayPlural(Res.plurals.upload_started_count, files.size, formatCount(files.size))
    }

    fun openFolder(id: String) {
        folder.value = id
        navigate(Section.Drive)
    }
}

@Composable
fun Shell(
    app: AppApi,
    drive: DriveApi,
    transfers: TransferApi,
    platform: AppPlatform,
    drops: kotlinx.coroutines.flow.Flow<List<java.io.File>>? = null,
    initialSection: Section = Section.Home,
    initialFolder: String = DriveState.ROOT,
    /** The item Drive's detail panel starts on (the screenshot renderer uses it). */
    initialFocus: String? = null,
    /** Opens with the search palette showing this query (screen renders). */
    initialSearch: String? = null,
    /** Renders only: open Media's "Add a channel" picker at once. */
    initialLinkChannel: Boolean = false,
    /** Renders only: show that picker as Settings › Import folders does. */
    linkMultiple: Boolean = false,
    /** Renders only: see [ScreenContext.initialDelete]. */
    initialDelete: Pair<String, Boolean>? = null,
    /** Renders only: open the preview on the second of these files, with the rest as its neighbours. */
    initialPreview: List<String>? = null,
    commands: kotlinx.coroutines.flow.Flow<Command>? = null,
) {
    var section by rememberSaveable { mutableStateOf(initialSection) }
    var query by rememberSaveable { mutableStateOf(initialSearch.orEmpty()) }
    var searchOpen by rememberSaveable { mutableStateOf(initialSearch != null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val folder = rememberSaveable { mutableStateOf(initialFolder) }
    val ctx = remember(drive) { ScreenContext(app, drive, transfers, platform, snackbar, scope, folder, initialFocus) { section = it; query = ""; searchOpen = false }.also { it.initialDelete = initialDelete } }
    androidx.compose.runtime.LaunchedEffect(initialPreview) {
        val nodes = initialPreview?.mapNotNull { drive.state.value.nodes[it] }.orEmpty()
        if (nodes.isNotEmpty()) ctx.preview(nodes[1.coerceAtMost(nodes.lastIndex)], nodes)
    }
    // Files dropped onto the window upload into the folder open in Drive (DRV-8).
    androidx.compose.runtime.LaunchedEffect(drops, drive) {
        drops?.collect { files ->
            transfers.upload(files, folder.value)
            ctx.sayUploading(files)
        }
    }
    val searchFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(commands, drive) {
        commands?.collect { c ->
            when (c) {
                Command.Search -> { searchOpen = true; runCatching { searchFocus.requestFocus() } }
                Command.Upload -> platform.pickFiles { files, del -> ctx.scope.launch { transfers.upload(files, folder.value, del); ctx.sayUploading(files) } }
                Command.NewFolder -> { section = Section.Drive; query = ""; ctx.newFolderRequests.intValue++ }
                Command.Home -> section = Section.Home
                Command.Drive -> section = Section.Drive
                Command.Media -> section = Section.Media
                Command.Photos -> section = Section.Photos
                Command.Transfers -> section = Section.Transfers
                Command.Settings -> section = Section.Settings
            }
        }
    }
    // A Vault locking drops its decrypted photos from memory too.
    val unlockedVaults by drive.unlockedVaults.collectAsState()
    var unlockedBefore by remember { mutableStateOf(unlockedVaults) }
    androidx.compose.runtime.LaunchedEffect(unlockedVaults) {
        if (!unlockedVaults.containsAll(unlockedBefore)) ThumbnailCache.forgetVaultImages()
        unlockedBefore = unlockedVaults
    }
    // A newer release: say so once per version (Settings › Updates has the link).
    val newRelease by app.update.collectAsState()
    androidx.compose.runtime.LaunchedEffect(newRelease?.version) { newRelease?.let { ctx.say(Res.string.update_available, it.version) } }
    val transferItems by transfers.items.collectAsState()
    val activeTransfers = transferItems.count { it.active }

    val settings by app.settings.collectAsState()
    // Search is Space's palette over whatever is showing, not a window.
    val windowOpen = section != Section.Home
    // The window keeps showing its section while it closes.
    var shown by remember { mutableStateOf(section) }
    if (section != Section.Home) shown = section
    val closeWindow = { section = Section.Home; query = ""; searchOpen = false }
    val openSection = { s: Section -> section = s; query = ""; searchOpen = false }

    val windowContent: @Composable () -> Unit = {
        // Every window but Media starts with Space's 60 dp head bar at its top edge.
        when (shown) {
            Section.Home, Section.Drive -> DriveScreen(ctx)
            Section.Settings -> SettingsScreen(ctx)
            Section.Photos -> PhotosScreen(ctx)
            Section.Transfers -> TransfersScreen(ctx)
            Section.Trash -> TrashScreen(ctx)
            // Media's billboard runs to the window's top edge, under the close button.
            Section.Media -> TheatreTheme { MediaScreen(ctx, startLinking = initialLinkChannel, linkMultiple = linkMultiple) }
        }
    }

    // System Back walks back through the app before leaving it: search, then up a folder, then Home.
    val atRoot = folder.value == DriveState.ROOT
    platform.BackHandler(windowOpen) {
        when {
            searchOpen -> { query = ""; searchOpen = false }
            section == Section.Drive && !atRoot -> folder.value = drive.state.value[folder.value]?.parent ?: DriveState.ROOT
            else -> section = Section.Home
        }
    }
    // The Space look (D-037): the wallpaper and Home under everything, sections as windows over them, the dock on top.
    CompositionLocalProvider(LocalAppPlatform provides platform) {
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Tg.colors.surfaceBackdrop).onPreviewKeyEvent { e ->
            // Esc closes the preview window first, then the window under it.
            if (e.type != KeyEventType.KeyDown || e.key != Key.Escape) false
            else if (ctx.viewing.value != null) { ctx.viewing.value = null; true }
            else if (windowOpen) { closeWindow(); true } else false
        },
    ) {
        val phone = maxWidth < Breakpoints.medium
        // Space's motion (D-038): under an open window Home zooms out to 0.965, blurs 10 dp and dims,
        // over 0.45 s on Space's curve. With reduced motion only the dim fades.
        val reduced = com.teragram.ui.platform.prefersReducedMotion()
        val behind by androidx.compose.animation.core.animateFloatAsState(
            if (windowOpen) 1f else 0f, com.teragram.ui.theme.spaceTween(DsMotion.durationWindowMs), label = "home",
        )
        // The wallpaper stays put; only Home's content moves (Space's .wallpaper is fixed).
        val wallpaper = rememberWallpaperPicture(app, settings.wallpaper)
        val photoWallpaper = settings.wallpaper == com.teragram.core.app.CUSTOM_WALLPAPER
        // Home's glass cards draw the part of the wallpaper behind them, blurred (D-066).
        val backdrop = remember(wallpaper, photoWallpaper) { Backdrop(wallpaper, photoWallpaper) }
        WallpaperPicture(
            wallpaper, photoWallpaper,
            Modifier.fillMaxSize().onGloballyPositioned { backdrop.coords = it },
        )
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer {
                    val s = if (reduced) 1f else 1f - (1f - HOME_DIM_SCALE) * behind
                    scaleX = s; scaleY = s
                    // brightness(0.6) at 90% opacity: the content fades toward the wallpaper.
                    alpha = 1f - (1f - HOME_DIM_ALPHA) * behind
                }
                .then(if (!reduced && behind > 0f) Modifier.blur((Tg.space.space8 + Tg.space.space2) * behind) else Modifier)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            if (!(windowOpen && phone && behind >= 1f)) CompositionLocalProvider(LocalBackdrop provides backdrop) { HomeScreen(ctx) { searchOpen = true } }
        }
        // The window layer fades in over 0.3 s; the window rises 26 dp (40 on phones) from 0.975 scale.
        val density = androidx.compose.ui.platform.LocalDensity.current
        val rise = with(density) { (if (phone) Tg.space.space40 else Tg.space.space24 + Tg.space.space2).roundToPx() }
        val fall = with(density) { (Tg.space.space16 + Tg.space.space2).roundToPx() }
        AnimatedVisibility(
            windowOpen,
            enter = fadeIn(com.teragram.ui.theme.spaceTween(DsMotion.durationLayerMs)),
            exit = fadeOut(com.teragram.ui.theme.spaceTween(DsMotion.durationLayerMs)),
        ) {
            Box(
                Modifier.fillMaxSize().background(Tg.colors.surfaceWindowDim).windowInsetsPadding(WindowInsets.safeDrawing)
                    .then(
                        if (phone) Modifier
                        else Modifier.padding(start = Tg.space.space24 + Tg.space.space4, top = Tg.space.space24 + Tg.space.space4, end = Tg.space.space24 + Tg.space.space4, bottom = Tg.space.space96 + Tg.space.space4),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                SpaceWindow(
                    fullScreen = phone, onClose = closeWindow,
                    modifier = Modifier
                        .animateEnterExit(
                            enter = if (reduced) androidx.compose.animation.EnterTransition.None
                            else androidx.compose.animation.slideInVertically(com.teragram.ui.theme.spaceTween(DsMotion.durationWindowMs)) { rise } +
                                scaleIn(com.teragram.ui.theme.spaceTween(DsMotion.durationWindowMs), initialScale = DsMotion.scaleEnter),
                            exit = if (reduced) androidx.compose.animation.ExitTransition.None
                            else androidx.compose.animation.slideOutVertically(com.teragram.ui.theme.spaceTween(DsMotion.durationLayerMs)) { fall } +
                                androidx.compose.animation.scaleOut(com.teragram.ui.theme.spaceTween(DsMotion.durationLayerMs), targetScale = WINDOW_EXIT_SCALE),
                        )
                        .widthIn(max = Tg.space.sizeWindowMaxWidth).heightIn(max = Tg.space.sizeWindowMaxHeight).fillMaxSize(),
                    content = windowContent,
                )
            }
        }
        // On phones the dock slides down out of the way while a window is open (Space: translate 140%).
        androidx.compose.animation.AnimatedVisibility(
            !(phone && windowOpen),
            Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(com.teragram.ui.theme.spaceTween(DsMotion.durationWindowMs)) +
                (if (reduced) androidx.compose.animation.EnterTransition.None else androidx.compose.animation.slideInVertically(com.teragram.ui.theme.spaceTween(DsMotion.durationWindowMs)) { it * 7 / 5 }),
            exit = fadeOut(com.teragram.ui.theme.spaceTween(DsMotion.durationWindowMs)) +
                (if (reduced) androidx.compose.animation.ExitTransition.None else androidx.compose.animation.slideOutVertically(com.teragram.ui.theme.spaceTween(DsMotion.durationWindowMs)) { it * 7 / 5 }),
        ) {
            Dock(
                current = section, activeTransfers = activeTransfers, compact = phone,
                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(bottom = Tg.space.spaceInsetLg),
                onSearch = { searchOpen = true },
                onSelect = { s -> if (s == section) closeWindow() else openSection(s) },
            )
        }
        SearchPalette(ctx, searchOpen, query, { query = it }, searchFocus) { query = ""; searchOpen = false }
        PreviewLayer(ctx, phone, reduced)
        // On a desktop the toast sits in the bottom-right corner, out of the content's way (owner, 2026-12-15).
        SnackbarHost(
            snackbar,
            Modifier.align(if (phone) Alignment.BottomCenter else Alignment.BottomEnd).windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(
                    bottom = if (phone && windowOpen) Tg.space.spaceInsetMd else if (phone) Tg.space.space96 + Tg.space.space8 else Tg.space.spaceInsetLg,
                    end = if (phone) Tg.space.space0 else Tg.space.spaceInsetLg,
                )
                .widthIn(max = Tg.space.sizeDialogMax),
        ) { data ->
            // Space's toast: a dark panel with a hairline, not Material's light inverse bar.
            val shape = androidx.compose.foundation.shape.RoundedCornerShape(Tg.space.radius12)
            androidx.compose.material3.Snackbar(
                data,
                modifier = Modifier.padding(horizontal = if (phone) Tg.space.spaceInsetMd else Tg.space.space0).softShadow(Tg.space.sizeElevationPanel, shape)
                    .border(Tg.space.borderWidth1, Tg.colors.surfaceGlassLineStrong, shape),
                shape = shape, containerColor = Tg.colors.surfaceOverlay, contentColor = Tg.colors.textPrimary,
                actionColor = Tg.colors.textAccent, dismissActionContentColor = Tg.colors.iconDefault,
            )
        }
    }
    }
}

/**
 * The preview window (owner, 2026-12-16): a file opens in its own window, the same size and place
 * as the file manager, over whatever opened it; Maximize fills the app. Space or Esc closes it.
 */
@Composable
private fun PreviewLayer(ctx: ScreenContext, phone: Boolean, reduced: Boolean) {
    val viewing by ctx.viewing
    var maximized by rememberSaveable { mutableStateOf(false) }
    var last by remember { mutableStateOf<Viewing?>(null) }
    if (viewing != null) last = viewing
    val close = { ctx.viewing.value = null }
    AnimatedVisibility(
        viewing != null,
        enter = fadeIn(com.teragram.ui.theme.spaceTween(DsMotion.durationLayerMs)) +
            (if (reduced) androidx.compose.animation.EnterTransition.None else scaleIn(com.teragram.ui.theme.spaceTween(DsMotion.durationWindowMs), initialScale = DsMotion.scaleEnter)),
        exit = fadeOut(com.teragram.ui.theme.spaceTween(DsMotion.durationLayerMs)),
    ) {
        val v = last ?: return@AnimatedVisibility
        val full = phone || maximized
        val focus = remember { androidx.compose.ui.focus.FocusRequester() }
        androidx.compose.runtime.LaunchedEffect(v.node.id) { runCatching { focus.requestFocus() } }
        Box(
            Modifier.fillMaxSize().background(Tg.colors.surfaceWindowDim)
                // A click beside the window closes it, as a lightbox does; nothing under it is reached.
                .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, onClick = close)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .then(
                    if (full) Modifier
                    else Modifier.padding(start = Tg.space.space24 + Tg.space.space4, top = Tg.space.space24 + Tg.space.space4, end = Tg.space.space24 + Tg.space.space4, bottom = Tg.space.space96 + Tg.space.space4),
                )
                .focusRequester(focus).focusable()
                // Space closes it again, as Quick Look does; typed spaces never reach here (text fields keep them).
                .onKeyEvent { e -> (e.type == KeyEventType.KeyDown && e.key == Key.Spacebar).also { if (it) close() } },
            contentAlignment = Alignment.Center,
        ) {
            SpaceWindow(
                fullScreen = full, onClose = close, showClose = false,
                modifier = (if (full) Modifier else Modifier.widthIn(max = Tg.space.sizeWindowMaxWidth).heightIn(max = Tg.space.sizeWindowMaxHeight))
                    .fillMaxSize().clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {},
            ) {
                val chrome = com.teragram.ui.screens.ViewerChrome(
                    maximized = maximized,
                    onMaximize = if (phone) null else ({ maximized = !maximized }),
                    // At the app's top-left corner a Mac's window buttons sit over the title (D-045).
                    titleStart = if (full && ctx.platform.isDesktop && IS_MAC) Tg.space.space80 else Tg.space.space0,
                )
                com.teragram.ui.screens.PreviewWindowContent(ctx, v, chrome, close)
            }
        }
    }
}

private val IS_MAC = System.getProperty("os.name").orEmpty().startsWith("Mac")

/** Space zooms Home out to 96.5% behind a window, and a closing window shrinks to 98%. */
private const val HOME_DIM_SCALE = 0.965f // od-ignore: Space's .home transform under a window, no scale token
private const val HOME_DIM_ALPHA = 0.54f // od-ignore: Space's brightness(0.6) with opacity 0.9 on Home under a window
private const val WINDOW_EXIT_SCALE = 0.98f // od-ignore: Space's .window exit scale, no scale token

class Viewing(val node: Node, val photos: List<Node>)

/** Cut files move on Paste; copied ones get a second entry over the same stored parts (D-058). */
class FileClipboard(val ids: List<String>, val cut: Boolean)

/** "1,234": counts read at a glance (break-ui). */
fun formatCount(n: Int): String = java.text.NumberFormat.getIntegerInstance().format(n)

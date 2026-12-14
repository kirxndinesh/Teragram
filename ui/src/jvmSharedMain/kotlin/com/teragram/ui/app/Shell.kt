package com.teragram.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import org.jetbrains.compose.resources.pluralStringResource
import androidx.compose.foundation.clickable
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

/** True where a screen may lay out its own floating panels (the shell then doesn't wrap it in one). */
val LocalWideLayout = staticCompositionLocalOf { false }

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
    /** Bumped by the New folder command; the Drive screen opens its dialog when it changes. */
    val newFolderRequests = androidx.compose.runtime.mutableIntStateOf(0)

    /**
     * Shows a short message; [undo] adds an Undo action (DESIGN.md copy rules). Takes text that is
     * already localised (or comes from core, still English: APP-6 follow-up); prefer [say] with a resource.
     */
    fun sayText(message: String, undo: (suspend () -> Unit)? = null) {
        scope.launch {
            val r = snackbar.showSnackbar(message, actionLabel = if (undo != null) getString(Res.string.common_undo) else null, withDismissAction = undo == null)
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
    commands: kotlinx.coroutines.flow.Flow<Command>? = null,
) {
    var section by rememberSaveable { mutableStateOf(initialSection) }
    var query by rememberSaveable { mutableStateOf("") }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val folder = rememberSaveable { mutableStateOf(initialFolder) }
    val ctx = remember(drive) { ScreenContext(app, drive, transfers, platform, snackbar, scope, folder, initialFocus) { section = it; query = ""; searchOpen = false } }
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

    val content: @Composable () -> Unit = {
        if (query.isNotBlank()) SearchResults(ctx, query) { query = ""; searchOpen = false }
        else when (section) {
            Section.Home -> HomeScreen(ctx)
            Section.Drive -> DriveScreen(ctx)
            Section.Media -> TheatreTheme { MediaScreen(ctx) }

            Section.Photos -> PhotosScreen(ctx)
            Section.Transfers -> TransfersScreen(ctx)
            Section.Trash -> TrashScreen(ctx)
            Section.Settings -> SettingsScreen(ctx)
        }
    }

    // The owner's reference (D-022): a soft wash, a rail of round buttons, and the screen in one floating panel.
    // System Back walks back through the app before leaving it: search, then up a folder, then Home.
    val atRoot = folder.value == DriveState.ROOT
    platform.BackHandler(searchOpen || query.isNotEmpty() || (section == Section.Drive && !atRoot) || section != Section.Home) {
        when {
            searchOpen || query.isNotEmpty() -> { query = ""; searchOpen = false }
            section == Section.Drive && !atRoot -> folder.value = drive.state.value[folder.value]?.parent ?: DriveState.ROOT
            else -> section = Section.Home
        }
    }
    // The wash runs under the system bars (edge-to-edge); content keeps clear of them and of the keyboard.
    BoxWithConstraints(Modifier.fillMaxSize().background(Tg.backdrop).windowInsetsPadding(WindowInsets.safeDrawing)) {
        val wide = maxWidth >= Breakpoints.medium
        val detailPane = maxWidth >= Breakpoints.detail
        val pendingOps by drive.pending.collectAsState()
        if (wide) {
            Row(Modifier.fillMaxSize().padding(Tg.space.spaceInsetLg)) {
                // Style 5: wide windows get the white sidebar with named sections; tablets keep the round rail.
                if (detailPane) Sidebar(section, activeTransfers, transferItems.filter { it.active }) { section = it; query = "" }
                else Rail(section, activeTransfers) { section = it; query = "" }
                Spacer(Modifier.width(Tg.space.spaceInsetLg))
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    Row(Modifier.fillMaxWidth().padding(bottom = Tg.space.spaceStackLg), verticalAlignment = Alignment.CenterVertically) {
                        // The pill takes up to its max width; the rest is free space, so the status pill ends flush with the panel.
                        Box(Modifier.weight(1f)) {
                            SearchPill(
                                query, { query = it }, stringResource(Res.string.common_search_drive),
                                Modifier.widthIn(max = Tg.space.space96 * 5).fillMaxWidth(), focus = searchFocus,
                                trailing = if (query.isNotEmpty()) { { TgIconButton(Lucide.X, stringResource(Res.string.common_clear_search), { query = "" }) } } else null,
                            )
                        }
                        Spacer(Modifier.width(Tg.space.spaceInlineMd))
                        SyncStatus(pendingOps)
                    }
                    // Media is theatre mood (DESIGN.md): its panel goes dark while the wash stays.
                    val panel: @Composable () -> Unit = {
                        FloatingPanel(Modifier.weight(1f).fillMaxWidth()) {
                            Box(Modifier.fillMaxSize().padding(top = Tg.space.spaceInsetLg)) { content() }
                        }
                    }
                    when {
                        // Style 5: beside the sidebar, Home's white cards sit straight on the wash (D-035).
                        section == Section.Home && query.isBlank() && detailPane ->
                            Box(Modifier.weight(1f).fillMaxWidth()) { CompositionLocalProvider(LocalWideLayout provides true) { content() } }
                        // Drive lays out its own two panels: the list and the open item (D-022).
                        section == Section.Drive && query.isBlank() && detailPane ->
                            Box(Modifier.weight(1f).fillMaxWidth()) { CompositionLocalProvider(LocalWideLayout provides true) { content() } }
                        section == Section.Media && query.isBlank() -> TheatreTheme { panel() }
                        else -> panel()
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = Tg.space.spaceInsetLg, vertical = Tg.space.spaceInsetSm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (searchOpen) {
                        SearchPill(query, { query = it }, stringResource(Res.string.common_search_drive), Modifier.weight(1f), focus = searchFocus)
                        Spacer(Modifier.width(Tg.space.spaceInlineSm))
                        TgIconButton(Lucide.X, stringResource(Res.string.common_close_search), { searchOpen = false; query = "" })
                    } else {
                        // The page itself carries the title; the bar carries the brand (no duplicate titles).
                        Text(stringResource(Res.string.app_name), style = Tg.type.titleLg, color = Tg.colors.textPrimary)
                        Spacer(Modifier.width(Tg.space.spaceInlineSm))
                        val syncLabel = syncText(pendingOps)
                        SyncDot(pendingOps, Modifier.semantics { contentDescription = syncLabel })
                        Spacer(Modifier.weight(1f))
                        TgIconButton(Lucide.Search, stringResource(Res.string.common_search), { searchOpen = true })
                        TransfersButton(activeTransfers) { section = Section.Transfers }
                        TgIconButton(Lucide.Settings, stringResource(Res.string.nav_settings), { section = Section.Settings })
                    }
                }
                val panel: @Composable () -> Unit = {
                    FloatingPanel(Modifier.weight(1f).fillMaxWidth().padding(horizontal = Tg.space.spaceInsetSm)) {
                        Box(Modifier.fillMaxSize().padding(top = Tg.space.spaceInsetSm)) { content() }
                    }
                }
                if (section == Section.Media && query.isBlank()) TheatreTheme { panel() } else panel()
                FloatingTabBar(section, Modifier.padding(horizontal = Tg.space.spaceInsetLg, vertical = Tg.space.spaceInsetSm)) {
                    section = it; query = ""; searchOpen = false
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = if (wide) Tg.space.spaceInsetXl else Tg.space.space96))
    }
}

@Composable
private fun TransfersButton(active: Int, onClick: () -> Unit) {
    Box {
        TgIconButton(
            Lucide.ArrowUpDown,
            if (active > 0) stringResource(Res.string.nav_transfers_active, stringResource(Res.string.nav_transfers), formatCount(active)) else stringResource(Res.string.nav_transfers),
            onClick,
        )
        if (active > 0) Box(Modifier.align(Alignment.TopEnd).offset(x = Tg.space.space2, y = -Tg.space.space2)) {
            CappedText {
                Text(
                    badgeCount(active), style = Tg.type.labelSm.copy(fontFeatureSettings = "tnum"), color = Tg.colors.textOnAccent,
                    modifier = Modifier.clip(RoundedCornerShape(Tg.space.radiusFull)).background(Tg.colors.bgActionPrimary).padding(horizontal = Tg.space.space4),
                )
            }
        }
    }
}

/** The rail (reference): round icon-only buttons, the open section filled near-black. */
@Composable
private fun Rail(current: Section, activeTransfers: Int, onSelect: (Section) -> Unit) {
    val appName = stringResource(Res.string.app_name)
    Column(
        Modifier.fillMaxHeight().padding(vertical = Tg.space.spaceInsetXs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackMd),
    ) {
        // The mark: the brand stays quiet (brandPresence 30), a plain cloud in a white circle.
        Box(
            Modifier.size(Tg.space.sizeTargetMin).softShadow(Tg.space.sizeElevationCard, CircleShape).clip(CircleShape)
                .background(Tg.colors.surfaceRaised).semantics { heading(); contentDescription = appName },
            contentAlignment = Alignment.Center,
        ) { Icon(Lucide.Cloud, null, tint = Tg.colors.iconDefault, modifier = Modifier.size(Tg.space.sizeIconMd)) }
        Spacer(Modifier.weight(1f))
        listOf(Section.Home, Section.Drive, Section.Media, Section.Photos, Section.Transfers).forEach { s ->
            val count = if (s == Section.Transfers && activeTransfers > 0) activeTransfers else 0
            Box {
                val label = stringResource(s.label)
                CircleButton(s.icon, if (count > 0) stringResource(Res.string.nav_transfers_active, label, formatCount(count)) else label, { onSelect(s) }, selected = s == current, role = Role.Tab)
                if (count > 0) CountBadge(count, Modifier.align(Alignment.TopEnd).offset(x = Tg.space.space6, y = -Tg.space.space6))
            }
        }
        Spacer(Modifier.weight(1f))
        CircleButton(Section.Trash.icon, stringResource(Section.Trash.label), { onSelect(Section.Trash) }, selected = current == Section.Trash, role = Role.Tab)
        CircleButton(Section.Settings.icon, stringResource(Section.Settings.label), { onSelect(Section.Settings) }, selected = current == Section.Settings, role = Role.Tab)
    }
}

/** The width of the style 5 sidebar. */
private val SidebarWidth @Composable get() = Tg.space.space96 * 2 + Tg.space.space48

/**
 * Style 5's sidebar: a white card on the wash with the app's mark and name, then every section by
 * name. The open one sits on a pale accent fill; Trash and Settings keep to the bottom.
 */
@Composable
private fun Sidebar(current: Section, activeTransfers: Int, active: List<Transfer>, onSelect: (Section) -> Unit) {
    val shape = RoundedCornerShape(Tg.space.radiusContainer)
    val appName = stringResource(Res.string.app_name)
    Column(
        Modifier.width(SidebarWidth).fillMaxHeight().softShadow(Tg.space.sizeElevationCard, shape).clip(shape)
            .background(Tg.colors.surfaceRaised).selectableGroup().padding(Tg.space.spaceInsetMd),
        verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackXs),
    ) {
        Row(
            Modifier.padding(start = Tg.space.spaceInsetSm, top = Tg.space.spaceInsetSm, bottom = Tg.space.spaceStackXl).semantics(mergeDescendants = true) { heading() },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(Tg.space.sizeControlMd).clip(RoundedCornerShape(Tg.space.radiusNested)).background(Tg.colors.bgAccentBold), contentAlignment = Alignment.Center) {
                Icon(Lucide.Cloud, null, tint = Tg.colors.iconOnAccent, modifier = Modifier.size(Tg.space.sizeIconMd))
            }
            Spacer(Modifier.width(Tg.space.spaceInlineMd))
            Text(appName, style = Tg.type.titleMd, color = Tg.colors.textPrimary, maxLines = 1)
        }
        listOf(Section.Home, Section.Drive, Section.Media, Section.Photos, Section.Transfers).forEach { s ->
            SidebarItem(s, s == current, if (s == Section.Transfers) activeTransfers else 0) { onSelect(s) }
        }
        Spacer(Modifier.weight(1f))
        // What's moving right now, as in the mock-up; the whole card opens Transfers.
        if (active.isNotEmpty()) Column(
            Modifier.fillMaxWidth().padding(bottom = Tg.space.spaceStackMd).clip(RoundedCornerShape(Tg.space.radiusContainer - Tg.space.spaceInsetMd))
                .background(Tg.colors.bgAccentSubtle).clickable(role = Role.Button) { onSelect(Section.Transfers) }.padding(Tg.space.spaceInsetLg),
            verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm),
        ) {
            TransferLine(active.first())
            if (active.size > 1) Text(
                pluralStringResource(Res.plurals.home_more_transfers, active.size - 1, formatCount(active.size - 1)),
                style = Tg.type.bodySm, color = Tg.colors.textSecondary,
            )
        }
        SidebarItem(Section.Trash, current == Section.Trash, 0) { onSelect(Section.Trash) }
        SidebarItem(Section.Settings, current == Section.Settings, 0) { onSelect(Section.Settings) }
    }
}

@Composable
private fun SidebarItem(s: Section, selected: Boolean, count: Int, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val label = stringResource(s.label)
    val spoken = if (count > 0) stringResource(Res.string.nav_transfers_active, label, formatCount(count)) else label
    Row(
        Modifier.fillMaxWidth().heightIn(min = Tg.space.sizeTargetMin).clip(RoundedCornerShape(Tg.space.radiusNested))
            .background(
                when {
                    selected -> Tg.colors.bgAccentSubtle
                    hovered -> Tg.colors.bgNeutralSubtle
                    else -> Color.Transparent
                },
            )
            .selectable(selected, interactionSource = interaction, indication = ripple(), role = Role.Tab, onClick = onClick)
            .semantics { if (count > 0) contentDescription = spoken }
            .padding(horizontal = Tg.space.spaceInsetMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(s.icon, null, tint = if (selected) Tg.colors.iconAccent else Tg.colors.iconSubtle, modifier = Modifier.size(Tg.space.sizeIconMd))
        Spacer(Modifier.width(Tg.space.spaceInlineMd))
        Text(
            label, style = Tg.type.titleSm, color = if (selected) Tg.colors.textAccent else Tg.colors.textSecondary,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        if (count > 0) CountBadge(count)
    }
}

@Composable
private fun CountBadge(count: Int, modifier: Modifier = Modifier) = CappedText {
    Text(
        badgeCount(count), style = Tg.type.labelSm.copy(fontFeatureSettings = "tnum"), color = Tg.colors.textOnAccent,
        modifier = modifier.clip(RoundedCornerShape(Tg.space.radiusFull)).background(Tg.colors.bgActionPrimary)
            .padding(horizontal = Tg.space.space6, vertical = Tg.space.space0),
    )
}

/** Teragram's signature detail: a quiet live dot saying whether every change has reached Telegram. */
@Composable
private fun SyncStatus(pending: Int) {
    val shape = RoundedCornerShape(Tg.space.radiusFull)
    Row(
        Modifier.heightIn(min = Tg.space.sizeControlLg).softShadow(Tg.space.sizeElevationCard, shape).clip(shape)
            .background(Tg.colors.surfaceRaised).padding(horizontal = Tg.space.spaceInsetLg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SyncDot(pending)
        Spacer(Modifier.width(Tg.space.spaceInlineSm))
        Text(
            syncText(pending), style = Tg.type.labelLg.copy(fontFeatureSettings = "tnum"), color = Tg.colors.textSecondary, maxLines = 1,
        )
    }
}

@Composable
private fun SyncDot(pending: Int, modifier: Modifier = Modifier) {
    // Text-strength colours: the dot must reach 3:1 on its own (WCAG 1.4.11); the amber fill was 1.9:1.
    Box(modifier.size(Tg.space.space8).clip(CircleShape).background(if (pending == 0) Tg.colors.textSuccess else Tg.colors.textWarning))
}

@Composable
private fun syncText(pending: Int): String = when (pending) {
    0 -> stringResource(Res.string.sync_saved)
    1 -> stringResource(Res.string.sync_waiting_one)
    else -> stringResource(Res.string.sync_waiting_many, formatCount(pending))
}

/** "1,234": counts read at a glance (break-ui). */
fun formatCount(n: Int): String = java.text.NumberFormat.getIntegerInstance().format(n)

/** Badges stay small enough to leave their icon readable; the full count is in the label. */
@Composable
private fun badgeCount(n: Int): String = if (n > 99) stringResource(Res.string.common_too_many) else n.toString()

/**
 * Badge text grows with the system font only up to 130%: at 200% it swallowed the icon it marks.
 * The full count is always in the button's spoken label.
 */
@Composable
private fun CappedText(content: @Composable () -> Unit) {
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density, minOf(d.fontScale, BADGE_MAX_FONT_SCALE)), content = content)
}

private const val BADGE_MAX_FONT_SCALE = 1.3f

/**
 * The phone's tabs as a floating footer (D-034): a white pill lifted off the backdrop wash, like the
 * desktop rail's buttons. The open tab is a near-black pill with its icon and name; the others show
 * their icon, and their name is what a screen reader says. Switching is instant (calm motion, D-020).
 */
@Composable
private fun FloatingTabBar(section: Section, modifier: Modifier = Modifier, onSelect: (Section) -> Unit) {
    val shape = RoundedCornerShape(Tg.space.radiusFull)
    Row(
        modifier.fillMaxWidth().softShadow(Tg.space.sizeElevationCard, shape).clip(shape).background(Tg.colors.surfaceRaised)
            .selectableGroup().padding(Tg.space.spaceInsetSm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(Section.Home, Section.Drive, Section.Media, Section.Photos).forEach { s ->
            val selected = section == s
            val label = stringResource(s.label)
            Row(
                Modifier.heightIn(min = Tg.space.sizeControlLg).widthIn(min = Tg.space.sizeControlLg).clip(shape)
                    .background(if (selected) Tg.colors.bgActionPrimary else Color.Transparent)
                    .selectable(selected, role = Role.Tab) { onSelect(s) }
                    .semantics { if (!selected) contentDescription = label }
                    .padding(horizontal = if (selected) Tg.space.spaceInsetMd else Tg.space.space0),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(s.icon, null, tint = if (selected) Tg.colors.iconOnAccent else Tg.colors.iconSubtle, modifier = Modifier.size(Tg.space.sizeIconMd))
                if (selected) {
                    Spacer(Modifier.width(Tg.space.spaceInlineSm))
                    Text(label, style = Tg.type.labelLg, color = Tg.colors.textOnAccent, maxLines = 1)
                }
            }
        }
    }
}

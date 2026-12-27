@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.teragram.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draganddrop.dragData
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.window.Notification
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.TrayState
import androidx.compose.ui.window.rememberTrayState
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import com.composables.icons.lucide.Cloud
import com.composables.icons.lucide.Lucide
import com.teragram.core.transfer.Transfer
import com.teragram.core.transfer.TransferKind
import com.teragram.core.transfer.TransferStatus
import com.teragram.ui.app.formatCount
import androidx.compose.ui.window.rememberWindowState
import com.teragram.core.app.DeviceInfo
import com.teragram.core.app.TeragramCore
import com.teragram.core.drive.Node
import com.teragram.core.telegram.restrictToOwner
import com.teragram.desktop.security.DesktopKeyStore
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.input.key.KeyShortcut
import com.teragram.ui.app.AppRoot
import com.teragram.ui.app.Command
import com.teragram.ui.res.*
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import net.harawata.appdirs.AppDirsFactory
import java.io.File

/** From gradle.properties via core's generated build info: one version everywhere. */
val APP_VERSION: String get() = com.teragram.core.telegram.TeragramVersion.NAME

fun main() {
    // D-070: first of all, before anything loads AWT and its fonts.
    if (System.getProperty("os.name").lowercase().contains("mac")) MacFonts.skipNamelessFonts()
    // App data is keyed by the new identity so it never touches Teragram v1's data (D-009).
    val dataDir = File(AppDirsFactory.getInstance().getUserDataDir("com.teragram.drive", null, "Teragram")).restrictToOwner()
    var core: TeragramCore? = null
    val transferPlatform = DesktopTransferPlatform { core?.settings?.value?.downloadFolder.orEmpty() }
    val app = TeragramCore(
        dataDir = dataDir,
        databaseKey = DesktopKeyStore(dataDir).databaseKey(),
        deviceInfo = DeviceInfo("Desktop", "${System.getProperty("os.name")} ${System.getProperty("os.version")}", APP_VERSION),
        platform = transferPlatform,
        folderBackup = true,
        driveInFileManager = NetworkDriveMount.supported,
    )
    core = app
    app.start()
    // D-054: mpv's native libraries load now, in the background, not when the first film is clicked.
    MpvRuntime.warmUp(dataDir)
    // D-050: mount the Drive in Finder while its server runs, eject it when it stops.
    val mountedDrive = java.util.concurrent.atomic.AtomicReference<String?>(null)
    val driveMounted = kotlinx.coroutines.flow.MutableStateFlow(false)
    if (NetworkDriveMount.supported) {
        app.scope.launch(kotlinx.coroutines.Dispatchers.IO) {
            app.networkDrive.collect { address ->
                mountedDrive.getAndSet(null)?.let(NetworkDriveMount::unmount)
                if (address != null && NetworkDriveMount.mount(address) != null) {
                    mountedDrive.set(address.url)
                    driveMounted.value = true
                } else driveMounted.value = false
            }
        }
        Runtime.getRuntime().addShutdownHook(Thread { mountedDrive.getAndSet(null)?.let(NetworkDriveMount::unmount) })
    }
    // A crash is written to the local log (APP-3); nothing is sent anywhere (D-024).
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { t, e ->
        com.teragram.core.log.AppLog.error("crash", "uncaught on ${t.name}", e)
        previous?.uncaughtException(t, e)
    }
    val drops = MutableSharedFlow<List<File>>(extraBufferCapacity = 8)
    val commands = MutableSharedFlow<Command>(extraBufferCapacity = 8)
    val mac = System.getProperty("os.name").lowercase().contains("mac")
    // D-045: native bars (menus, dialogs, the title strip) in the app's dark look, never white.
    if (mac) System.setProperty("apple.awt.application.appearance", "NSAppearanceNameDarkAqua")
    // The menu bar icon is a template image: macOS tints it to suit a light or dark menu bar.
    if (mac) System.setProperty("apple.awt.enableTemplateImages", "true")
    // D-067: menu bar only. Asked for before AWT starts, which keeps the Dock icon from flashing when
    // run from Gradle; the packaged app's launcher starts AppKit first, so the policy is set again below.
    if (mac && app.settings.value.hideFromDock) MacDock.hideAtLaunch()
    // The File and Go menus and the window's own shortcuts can both see one key press; act on it once.
    var lastCommand: Pair<Command, Long>? = null
    fun send(command: Command) {
        val now = System.nanoTime()
        lastCommand?.let { (last, at) -> if (last == command && now - at < SAME_PRESS_NANOS) return }
        lastCommand = command to now
        commands.tryEmit(command)
    }

    application {
        var playing by remember { mutableStateOf<Node?>(null) }
        var windowOpen by remember { mutableStateOf(true) }
        // The tray's Upload… waits for the window's screens to be listening before it asks.
        var uploadWhenOpen by remember { mutableStateOf(false) }
        val trayState = rememberTrayState()
        // The window and Dock/taskbar icon (installers carry their own .icns / .ico). The Mac one sits
        // on Apple's icon grid, like every other Dock icon.
        val appIcon = remember { bundledImage(if (mac) "teragram-icon-mac.png" else "teragram-icon.png") }
        // The owner's transparent mark in the Mac menu bar; the full icon in other systems' trays.
        val trayIcon = remember { if (mac) MenuBarMark() else appIcon }
        val platform = remember { DesktopAppPlatform(transferPlatform, onPlay = { playing = it }, appVersion = APP_VERSION) }
        val account by app.account.collectAsState()
        val transfers by (account?.transfers?.items ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsState()
        val active = transfers.count { it.active }
        // D-050: while the Drive is in Finder, closing the window keeps it there (the app stays in the tray).
        val driveInFinder by app.networkDrive.collectAsState()
        val settings by app.settings.collectAsState()
        val hideDock = mac && settings.hideFromDock
        // Set once AWT is up (AppKit must already exist), then again whenever the setting changes.
        var dockHidden by remember { mutableStateOf<Boolean?>(null) }
        LaunchedEffect(hideDock) {
            if (hideDock != (dockHidden ?: false)) MacDock.setShown(!hideDock)
            dockHidden = hideDock
        }
        fun quit() {
            // Eject before the server stops, or Finder waits on a drive that no longer answers.
            mountedDrive.getAndSet(null)?.let(NetworkDriveMount::unmount)
            app.close()
            exitApplication()
        }
        val stillWorkingTitle = stringResource(Res.string.notify_still_working_title)
        val stillWorkingBody = pluralStringResource(Res.plurals.notify_still_working_body, active, formatCount(active))

        // The tray keeps transfers reachable with the window closed.
        Tray(
            icon = trayIcon ?: rememberVectorPainter(Lucide.Cloud),
            state = trayState,
            tooltip = if (active > 0) pluralStringResource(Res.plurals.tray_tooltip_active, active, formatCount(active)) else stringResource(Res.string.app_name),
            onAction = { windowOpen = true; if (mac) MacDock.activate() },
            menu = {
                Item(if (active > 0) pluralStringResource(Res.plurals.tray_transfers_active, active, formatCount(active)) else stringResource(Res.string.tray_no_transfers), enabled = false) {}
                Separator()
                Item(stringResource(Res.string.tray_open)) { windowOpen = true; if (mac) MacDock.activate() }
                Item(stringResource(Res.string.desktop_menu_upload)) { windowOpen = true; uploadWhenOpen = true; if (mac) MacDock.activate() }
                Separator()
                Item(stringResource(Res.string.tray_quit)) { quit() }
            },
        )
        TransferNotifier(transfers, trayState)
        // D-050: the first time the drive is mounted, say where it is and how to keep it in the sidebar.
        val mounted by driveMounted.collectAsState()
        val tipTitle = stringResource(Res.string.notify_drive_in_finder_title)
        val tipBody = stringResource(Res.string.notify_drive_in_finder_body)
        LaunchedEffect(mounted) {
            if (mounted && !app.settings.value.networkDriveTipShown) {
                trayState.sendNotification(Notification(tipTitle, tipBody, Notification.Type.Info))
                app.updateSettings { it.copy(networkDriveTipShown = true) }
            }
        }

        val mainWindow = rememberWindowState(size = DpSize(1180.dp, 760.dp))
        // Closing to the tray ends playback too (the player lives in the window).
        if (!windowOpen) playing = null
        if (windowOpen) Window(
            // Closing the window while files are moving keeps them moving from the tray; otherwise it quits.
            // Kept in the menu bar alone (D-067), closing never quits: Quit is in the menu bar icon's menu.
            onCloseRequest = {
                if (hideDock) windowOpen = false
                else if (active > 0 || driveInFinder != null) {
                    windowOpen = false
                    trayState.sendNotification(Notification(stillWorkingTitle, stillWorkingBody, Notification.Type.Info))
                } else quit()
            },
            title = stringResource(Res.string.app_name),
            icon = appIcon,
            state = mainWindow,
            // Without a Dock icon there is no menu bar either, so the window answers its shortcuts itself.
            onPreviewKeyEvent = { event -> hideDock && event.type == KeyEventType.KeyDown && shortcutCommand(event)?.also(::send) != null },
        ) {
            // Opened from the menu bar icon with no Dock icon, the window comes to the front by itself.
            LaunchedEffect(Unit) { if (hideDock) { window.toFront(); MacDock.activate() } }
            // D-045: no separate title bar on a Mac. The app runs to the top edge, the traffic lights
            // sit over it, and the window still drags by its top strip.
            LaunchedEffect(Unit) {
                if (mac) window.rootPane.apply {
                    putClientProperty("apple.awt.fullWindowContent", true)
                    putClientProperty("apple.awt.transparentTitleBar", true)
                    putClientProperty("apple.awt.windowTitleVisible", false)
                }
            }
            // The menu bar makes every shortcut discoverable (APP-4).
            MenuBar {
                Menu(stringResource(Res.string.desktop_menu_file)) {
                    Item(stringResource(Res.string.desktop_menu_upload), shortcut = KeyShortcut(Key.U, meta = mac, ctrl = !mac)) { send(Command.Upload) }
                    Item(stringResource(Res.string.desktop_menu_new_folder), shortcut = KeyShortcut(Key.N, meta = mac, ctrl = !mac, shift = true)) { send(Command.NewFolder) }
                }
                Menu(stringResource(Res.string.desktop_menu_go)) {
                    Item(stringResource(Res.string.common_search), shortcut = KeyShortcut(Key.K, meta = mac, ctrl = !mac)) { send(Command.Search) }
                    Separator()
                    Item(stringResource(Res.string.nav_home), shortcut = KeyShortcut(Key.One, meta = mac, ctrl = !mac)) { send(Command.Home) }
                    Item(stringResource(Res.string.nav_drive), shortcut = KeyShortcut(Key.Two, meta = mac, ctrl = !mac)) { send(Command.Drive) }
                    Item(stringResource(Res.string.nav_media), shortcut = KeyShortcut(Key.Three, meta = mac, ctrl = !mac)) { send(Command.Media) }
                    Item(stringResource(Res.string.nav_photos), shortcut = KeyShortcut(Key.Four, meta = mac, ctrl = !mac)) { send(Command.Photos) }
                    Item(stringResource(Res.string.nav_transfers), shortcut = KeyShortcut(Key.Five, meta = mac, ctrl = !mac)) { send(Command.Transfers) }
                    Item(stringResource(Res.string.nav_settings), shortcut = KeyShortcut(Key.Comma, meta = mac, ctrl = !mac)) { send(Command.Settings) }
                }
            }
            // Drag files or folders from Finder or Explorer onto the window to upload them into the open
            // folder (DRV-8). Compose's own drop target: the window-level AWT one never saw drops over the canvas.
            var dropHover by remember { mutableStateOf(false) }
            val dropTarget = remember {
                object : androidx.compose.ui.draganddrop.DragAndDropTarget {
                    override fun onEntered(event: androidx.compose.ui.draganddrop.DragAndDropEvent) { dropHover = true }
                    override fun onExited(event: androidx.compose.ui.draganddrop.DragAndDropEvent) { dropHover = false }
                    override fun onEnded(event: androidx.compose.ui.draganddrop.DragAndDropEvent) { dropHover = false }
                    override fun onDrop(event: androidx.compose.ui.draganddrop.DragAndDropEvent): Boolean {
                        dropHover = false
                        val data = event.dragData() as? androidx.compose.ui.draganddrop.DragData.FilesList ?: return false
                        val files = data.readFiles().mapNotNull { runCatching { File(java.net.URI(it)) }.getOrNull() }.filter { it.exists() }
                        if (files.isNotEmpty()) drops.tryEmit(files)
                        return files.isNotEmpty()
                    }
                }
            }
            androidx.compose.foundation.layout.Box(
                androidx.compose.ui.Modifier.fillMaxSize().dragAndDropTarget(
                    shouldStartDragAndDrop = { it.dragData() is androidx.compose.ui.draganddrop.DragData.FilesList },
                    target = dropTarget,
                ),
            ) {
                AppRoot(app, platform, drops, commands)
                com.teragram.ui.theme.TeragramTheme(com.teragram.ui.theme.Appearance.Dark) {
                    com.teragram.ui.app.DropOverlay(dropHover)
                    playing?.let { node ->
                        val full = mainWindow.placement == androidx.compose.ui.window.WindowPlacement.Fullscreen
                        PlayerLayer(app, node, full, onFullScreen = { on ->
                            mainWindow.placement = if (on) androidx.compose.ui.window.WindowPlacement.Fullscreen else androidx.compose.ui.window.WindowPlacement.Floating
                        }) { playing = null }
                    }
                }
            }
            LaunchedEffect(uploadWhenOpen) {
                if (uploadWhenOpen) { kotlinx.coroutines.delay(500); send(Command.Upload); uploadWhenOpen = false }
            }
        }
    }
}

/**
 * System notifications for finished and failed transfers. Changes are gathered for 3 s of quiet
 * first, so a folder of 500 files gives one notification, not 500. Transfers that had already
 * finished when the app started are not announced again; offline copies save quietly.
 */
@Composable
private fun TransferNotifier(items: List<Transfer>, tray: TrayState) {
    val announced = remember { HashSet<String>() }
    val waiting = remember { ArrayList<Transfer>() }
    var primed by remember { mutableStateOf(false) }
    LaunchedEffect(items) {
        val finished = items.filter { it.status == TransferStatus.Done || it.status == TransferStatus.Failed }
        if (!primed) {
            finished.forEach { announced += it.id }
            if (items.isNotEmpty()) primed = true
            return@LaunchedEffect
        }
        finished.filter { !it.offline && announced.add(it.id) }.let(waiting::addAll)
        if (waiting.isEmpty()) return@LaunchedEffect
        // Restarted by every change, so this only fires after 3 s without one.
        kotlinx.coroutines.delay(3_000)
        summarise(waiting.toList())?.let(tray::sendNotification)
        waiting.clear()
    }
}

private suspend fun summarise(done: List<Transfer>): Notification? {
    val failed = done.filter { it.status == TransferStatus.Failed }
    val ok = done - failed.toSet()
    if (failed.isNotEmpty()) {
        val one = failed.singleOrNull()
        return if (one != null) Notification(
            getString(if (one.kind == TransferKind.Upload) Res.string.notify_upload_failed_title else Res.string.notify_download_failed_title, one.name),
            one.error ?: getString(Res.string.notify_failed_one_body),
            Notification.Type.Warning,
        )
        else Notification(getPluralString(Res.plurals.notify_failed_count_title, failed.size, formatCount(failed.size)), getString(Res.string.notify_failed_many_body), Notification.Type.Warning)
    }
    val ups = ok.filter { it.kind == TransferKind.Upload }
    val downs = ok - ups.toSet()
    return when {
        ok.isEmpty() -> null
        ups.size == 1 && downs.isEmpty() -> Notification(getString(Res.string.notify_uploaded_one_title, ups[0].name), getString(Res.string.notify_uploaded_one_body), Notification.Type.Info)
        downs.size == 1 && ups.isEmpty() -> Notification(getString(Res.string.notify_downloaded_one_title, downs[0].name), getString(Res.string.notify_downloaded_one_body), Notification.Type.Info)
        downs.isEmpty() -> Notification(getPluralString(Res.plurals.notify_uploaded_count_title, ups.size, formatCount(ups.size)), getString(Res.string.notify_uploaded_many_body), Notification.Type.Info)
        ups.isEmpty() -> Notification(getPluralString(Res.plurals.notify_downloaded_count_title, downs.size, formatCount(downs.size)), getString(Res.string.notify_downloaded_many_body), Notification.Type.Info)
        else -> Notification(getString(Res.string.notify_finished_title), getString(Res.string.notify_finished_body, formatCount(ups.size), formatCount(downs.size)), Notification.Type.Info)
    }
}

/** Two sightings of one command closer than this are the same key press (menu and window). */
private const val SAME_PRESS_NANOS = 400_000_000L

/** The File and Go menus' shortcuts, for when there is no menu bar to carry them (D-067). */
private fun shortcutCommand(event: KeyEvent): Command? {
    if (!event.isMetaPressed || event.isCtrlPressed || event.isAltPressed) return null
    if (event.key == Key.N) return if (event.isShiftPressed) Command.NewFolder else null
    if (event.isShiftPressed) return null
    return when (event.key) {
        Key.U -> Command.Upload
        Key.K -> Command.Search
        Key.One -> Command.Home
        Key.Two -> Command.Drive
        Key.Three -> Command.Media
        Key.Four -> Command.Photos
        Key.Five -> Command.Transfers
        Key.Comma -> Command.Settings
        else -> null
    }
}

/** An image bundled with the app, or null if it is missing from the build. */
private fun bundledImage(name: String): androidx.compose.ui.graphics.painter.Painter? =
    Thread.currentThread().contextClassLoader.getResourceAsStream(name)?.use {
        androidx.compose.ui.graphics.painter.BitmapPainter(org.jetbrains.skia.Image.makeFromEncoded(it.readBytes()).toComposeImageBitmap())
    }

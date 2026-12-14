package com.teragram.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import net.harawata.appdirs.AppDirsFactory
import java.awt.datatransfer.DataFlavor
import java.awt.dnd.DnDConstants
import java.awt.dnd.DropTarget
import java.awt.dnd.DropTargetAdapter
import java.awt.dnd.DropTargetDropEvent
import java.io.File

/** From gradle.properties via core's generated build info: one version everywhere. */
val APP_VERSION: String get() = com.teragram.core.telegram.TeragramVersion.NAME

fun main() {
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
    )
    core = app
    app.start()
    // A crash is written to the local log (APP-3); nothing is sent anywhere (D-024).
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { t, e ->
        com.teragram.core.log.AppLog.error("crash", "uncaught on ${t.name}", e)
        previous?.uncaughtException(t, e)
    }
    val drops = MutableSharedFlow<List<File>>(extraBufferCapacity = 8)
    val commands = MutableSharedFlow<Command>(extraBufferCapacity = 8)
    val mac = System.getProperty("os.name").lowercase().contains("mac")

    application {
        var playing by remember { mutableStateOf<Node?>(null) }
        var windowOpen by remember { mutableStateOf(true) }
        // The tray's Upload… waits for the window's screens to be listening before it asks.
        var uploadWhenOpen by remember { mutableStateOf(false) }
        val platform = remember { DesktopAppPlatform(transferPlatform, onPlay = { playing = it }, appVersion = APP_VERSION) }
        val trayState = rememberTrayState()
        // The window and Dock/taskbar icon (installers carry their own .icns / .ico).
        val appIcon = remember {
            Thread.currentThread().contextClassLoader.getResourceAsStream("teragram-icon.png")?.use {
                androidx.compose.ui.graphics.painter.BitmapPainter(org.jetbrains.skia.Image.makeFromEncoded(it.readBytes()).toComposeImageBitmap())
            }
        }
        val account by app.account.collectAsState()
        val transfers by (account?.transfers?.items ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsState()
        val active = transfers.count { it.active }
        fun quit() { app.close(); exitApplication() }
        val stillWorkingTitle = stringResource(Res.string.notify_still_working_title)
        val stillWorkingBody = pluralStringResource(Res.plurals.notify_still_working_body, active, formatCount(active))

        // The tray keeps transfers reachable with the window closed.
        Tray(
            icon = rememberVectorPainter(Lucide.Cloud),
            state = trayState,
            tooltip = if (active > 0) pluralStringResource(Res.plurals.tray_tooltip_active, active, formatCount(active)) else stringResource(Res.string.app_name),
            onAction = { windowOpen = true },
            menu = {
                Item(if (active > 0) pluralStringResource(Res.plurals.tray_transfers_active, active, formatCount(active)) else stringResource(Res.string.tray_no_transfers), enabled = false) {}
                Separator()
                Item(stringResource(Res.string.tray_open)) { windowOpen = true }
                Item(stringResource(Res.string.desktop_menu_upload)) { windowOpen = true; uploadWhenOpen = true }
                Separator()
                Item(stringResource(Res.string.tray_quit)) { quit() }
            },
        )
        TransferNotifier(transfers, trayState)

        if (windowOpen) Window(
            // Closing the window while files are moving keeps them moving from the tray; otherwise it quits.
            onCloseRequest = {
                if (active > 0) {
                    windowOpen = false
                    trayState.sendNotification(Notification(stillWorkingTitle, stillWorkingBody, Notification.Type.Info))
                } else quit()
            },
            title = stringResource(Res.string.app_name),
            icon = appIcon,
            state = rememberWindowState(size = DpSize(1180.dp, 760.dp)),
        ) {
            // Drag files or folders onto the window to upload them into the open folder (DRV-8).
            remember {
                window.dropTarget = DropTarget(window, object : DropTargetAdapter() {
                    override fun drop(e: DropTargetDropEvent) {
                        e.acceptDrop(DnDConstants.ACTION_COPY)
                        @Suppress("UNCHECKED_CAST")
                        val files = runCatching { e.transferable.getTransferData(DataFlavor.javaFileListFlavor) as List<File> }.getOrNull().orEmpty()
                        if (files.isNotEmpty()) drops.tryEmit(files)
                        e.dropComplete(files.isNotEmpty())
                    }
                })
            }
            // The menu bar makes every shortcut discoverable (APP-4).
            MenuBar {
                Menu(stringResource(Res.string.desktop_menu_file)) {
                    Item(stringResource(Res.string.desktop_menu_upload), shortcut = KeyShortcut(Key.U, meta = mac, ctrl = !mac)) { commands.tryEmit(Command.Upload) }
                    Item(stringResource(Res.string.desktop_menu_new_folder), shortcut = KeyShortcut(Key.N, meta = mac, ctrl = !mac, shift = true)) { commands.tryEmit(Command.NewFolder) }
                }
                Menu(stringResource(Res.string.desktop_menu_go)) {
                    Item(stringResource(Res.string.common_search), shortcut = KeyShortcut(Key.K, meta = mac, ctrl = !mac)) { commands.tryEmit(Command.Search) }
                    Separator()
                    Item(stringResource(Res.string.nav_home), shortcut = KeyShortcut(Key.One, meta = mac, ctrl = !mac)) { commands.tryEmit(Command.Home) }
                    Item(stringResource(Res.string.nav_drive), shortcut = KeyShortcut(Key.Two, meta = mac, ctrl = !mac)) { commands.tryEmit(Command.Drive) }
                    Item(stringResource(Res.string.nav_media), shortcut = KeyShortcut(Key.Three, meta = mac, ctrl = !mac)) { commands.tryEmit(Command.Media) }
                    Item(stringResource(Res.string.nav_photos), shortcut = KeyShortcut(Key.Four, meta = mac, ctrl = !mac)) { commands.tryEmit(Command.Photos) }
                    Item(stringResource(Res.string.nav_transfers), shortcut = KeyShortcut(Key.Five, meta = mac, ctrl = !mac)) { commands.tryEmit(Command.Transfers) }
                    Item(stringResource(Res.string.nav_settings), shortcut = KeyShortcut(Key.Comma, meta = mac, ctrl = !mac)) { commands.tryEmit(Command.Settings) }
                }
            }
            AppRoot(app, platform, drops, commands)
            LaunchedEffect(uploadWhenOpen) {
                if (uploadWhenOpen) { kotlinx.coroutines.delay(500); commands.tryEmit(Command.Upload); uploadWhenOpen = false }
            }
        }
        playing?.let { node -> PlayerWindow(app, node) { playing = null } }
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

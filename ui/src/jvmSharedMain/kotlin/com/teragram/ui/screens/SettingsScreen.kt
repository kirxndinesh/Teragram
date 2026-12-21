package com.teragram.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import org.jetbrains.compose.resources.StringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.composables.icons.lucide.LogOut
import com.composables.icons.lucide.User
import com.composables.icons.lucide.Palette
import com.composables.icons.lucide.Film
import com.composables.icons.lucide.Images
import com.composables.icons.lucide.HardDrive
import com.composables.icons.lucide.ArrowUpDown
import com.composables.icons.lucide.Import
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.ArrowLeft
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.key
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.ImagePlus
import com.composables.icons.lucide.Monitor
import com.composables.icons.lucide.Moon
import com.composables.icons.lucide.Sun
import com.teragram.core.media.formatBytes
import com.teragram.core.telegram.TelegramFiles
import com.teragram.ui.components.MiddleText
import com.teragram.ui.app.ScreenContext
import com.teragram.ui.components.ButtonKind
import com.teragram.ui.components.PageHeader
import com.teragram.ui.components.SectionTitle
import com.teragram.ui.components.TgButton
import com.teragram.ui.components.TgDialog
import com.teragram.ui.theme.Tg
import com.composables.icons.lucide.FolderSync
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.FileText
import com.teragram.ui.app.formatCount
import com.teragram.ui.res.*
import com.teragram.ui.app.localized
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.launch

/** Settings (PRD §6.11): account, appearance, storage on this device, transfers, about. */
@Composable
fun SettingsScreen(ctx: ScreenContext) {
    val settings by ctx.app.settings.collectAsState()
    val accountName by ctx.app.accountName.collectAsState()
    var cacheSize by remember { mutableStateOf<Long?>(null) }
    var confirmSignOut by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { cacheSize = runCatching { ctx.drive.cacheSize() }.getOrNull() }

    val backups = ctx.app.backupsAvailable && ctx.platform.pickFolder != null
    val pages = remember(backups) { SettingsPage.entries.filter { it != SettingsPage.Backup || backups } }
    // D-047: one category at a time, listed on the left (macOS and Windows Settings).
    var page by remember { mutableStateOf(SettingsLink.take()?.let { name -> pages.firstOrNull { it.name == name } }) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= Tg.space.sizeBreakpointExpanded
        val shown = page ?: if (wide) SettingsPage.Account else null
        Row(Modifier.fillMaxSize()) {
            if (wide || shown == null) {
                SettingsNavList(pages, shown, fill = !wide) { page = it }
                if (wide) Box(Modifier.width(Tg.space.borderWidth1).fillMaxHeight().background(Tg.colors.borderSubtle))
            }
            if (shown != null) key(shown) {
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(Tg.space.spaceInsetXl)) {
                    // About 75 characters of body text at most (owner's typography rules).
                    Column(Modifier.widthIn(max = Tg.space.space96 * 6 + Tg.space.space64), verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackLg)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!wide) {
                                com.teragram.ui.components.TgIconButton(Lucide.ArrowLeft, stringResource(Res.string.player_back), { page = null })
                                Spacer(Modifier.width(Tg.space.spaceInlineSm))
                            }
                            Text(stringResource(shown.title), style = Tg.type.headlineSm, color = Tg.colors.textPrimary, modifier = Modifier.semantics { heading() })
                        }
                        when (shown) {
                            SettingsPage.Account -> SettingsGroup {
                                SettingsRow(accountName, stringResource(Res.string.settings_account_body)) {
                                    TgButton(stringResource(Res.string.settings_sign_out), { confirmSignOut = true }, kind = ButtonKind.Secondary, icon = Lucide.LogOut)
                                }
                            }
                            SettingsPage.Appearance -> {
                                SettingsGroup(Res.string.settings_wallpaper) {
                                    Text(stringResource(Res.string.settings_wallpaper_body), style = Tg.type.bodyMd, color = Tg.colors.textSecondary)
                                    Gap()
                                    WallpaperPicker(ctx, settings.wallpaper) { key -> ctx.app.updateSettings { it.copy(wallpaper = key) } }
                                }
                                HomePhotoSetting(ctx, settings.homePhoto)
                                // D-067: a Mac can keep Teragram in the menu bar alone.
                                if (ctx.platform.canHideFromDock) SettingsGroup(Res.string.settings_menu_bar) {
                                    SettingsRow(stringResource(Res.string.settings_hide_dock), stringResource(Res.string.settings_hide_dock_hint)) {
                                        Switch(settings.hideFromDock, { on -> ctx.app.updateSettings { it.copy(hideFromDock = on) } }, colors = SwitchDefaults.colors(checkedTrackColor = Tg.colors.bgActionPrimary))
                                    }
                                }
                            }
                            SettingsPage.Playback -> {
                                SettingsGroup {
                                    SettingsRow(stringResource(Res.string.settings_autoplay), stringResource(Res.string.settings_autoplay_hint)) {
                                        Switch(settings.autoplayNext, { on -> ctx.app.updateSettings { it.copy(autoplayNext = on) } }, colors = SwitchDefaults.colors(checkedTrackColor = Tg.colors.bgActionPrimary))
                                    }
                                }
                                // MED-11, D-062: posters from TMDB with the app's own key, built in; no key to enter.
                                // A switch turns them off, since titles and years are sent to TMDB.
                                if (ctx.app.tmdbBuiltIn) SettingsGroup(Res.string.settings_tmdb) {
                                    SettingsRow(stringResource(Res.string.settings_tmdb_show), stringResource(Res.string.settings_tmdb_show_hint)) {
                                        Switch(settings.tmdbPosters, { on -> ctx.app.updateSettings { it.copy(tmdbPosters = on) } }, colors = SwitchDefaults.colors(checkedTrackColor = Tg.colors.bgActionPrimary))
                                    }
                                    Text(com.teragram.core.media.Tmdb.ATTRIBUTION, style = Tg.type.bodySm, color = Tg.colors.textTertiary)
                                }
                            }
                            SettingsPage.Photos -> SettingsGroup {
                                Text(stringResource(Res.string.settings_photos_body), style = Tg.type.bodyMd, color = Tg.colors.textSecondary)
                                Gap()
                                PhotoFolderSwitches(ctx, settings.photoHiddenFolders)
                            }
                            SettingsPage.Storage -> {
                                SettingsGroup {
                                    Text(
                                        stringResource(Res.string.settings_storage_body, cacheSize?.let(::formatBytes) ?: "…", formatBytes(settings.cacheLimitMb * TelegramFiles.MIB)),
                                        style = Tg.type.bodyMd, color = Tg.colors.textSecondary,
                                    )
                                    Gap()
                                    Choices(listOf(1_024, 2_048, 5_120, 10_240, 20_480), settings.cacheLimitMb, { formatBytes(it * TelegramFiles.MIB) }) { mb ->
                                        ctx.app.updateSettings { it.copy(cacheLimitMb = mb) }
                                    }
                                    Gap()
                                    TgButton(stringResource(Res.string.settings_clear_cache), {
                                        ctx.scope.launch {
                                            ctx.drive.trimCache(0)
                                            cacheSize = ctx.drive.cacheSize()
                                            ctx.say(Res.string.settings_cache_cleared)
                                        }
                                    }, kind = ButtonKind.Secondary)
                                }
                                // D-050: the Drive as a network drive in Finder, with its upload cache.
                                if (ctx.app.networkDriveAvailable) SettingsGroup(Res.string.settings_network_drive) {
                                    SettingsRow(stringResource(Res.string.settings_network_drive_switch), stringResource(Res.string.settings_network_drive_hint)) {
                                        Switch(settings.networkDrive, { on -> ctx.app.updateSettings { it.copy(networkDrive = on) } }, colors = SwitchDefaults.colors(checkedTrackColor = Tg.colors.bgActionPrimary))
                                    }
                                    val waiting by ctx.app.networkDriveWaiting.collectAsState()
                                    if (waiting > 0) {
                                        Gap()
                                        Text(pluralStringResource(Res.plurals.settings_network_drive_waiting, waiting, formatCount(waiting)), style = Tg.type.bodyMd, color = Tg.colors.textSecondary)
                                    }
                                    val drive by ctx.app.networkDrive.collectAsState()
                                    drive?.let { address ->
                                        Gap()
                                        TgButton(stringResource(Res.string.settings_network_drive_open), { ctx.platform.revealNetworkDrive(address) }, kind = ButtonKind.Secondary, icon = Lucide.HardDrive)
                                    }
                                }
                                // OFF-2: pinned files live outside the cache above, so clearing the cache never removes them.
                                SettingsGroup(Res.string.settings_offline) {
                                    val offline by ctx.drive.offline.collectAsState()
                                    var offlineBytes by remember { mutableStateOf<Long?>(null) }
                                    LaunchedEffect(offline) { offlineBytes = runCatching { ctx.drive.offlineBytes() }.getOrNull() }
                                    Text(
                                        if (offline.isEmpty()) stringResource(Res.string.settings_offline_empty)
                                        else pluralStringResource(Res.plurals.settings_offline_kept, offline.size, formatCount(offline.size), offlineBytes?.let(::formatBytes) ?: "…"),
                                        style = Tg.type.bodyMd, color = Tg.colors.textSecondary,
                                    )
                                    if (offline.isNotEmpty() || ctx.drive.pins.value.isNotEmpty()) {
                                        Gap()
                                        TgButton(stringResource(Res.string.settings_offline_remove), {
                                            ctx.scope.launch { ctx.drive.clearOffline(); ctx.say(Res.string.settings_offline_removed) }
                                        }, kind = ButtonKind.Secondary)
                                    }
                                }
                            }
                            SettingsPage.Transfers -> SettingsGroup {
                                Text(stringResource(Res.string.settings_transfers_parallel), style = Tg.type.bodyLg, color = Tg.colors.textPrimary)
                                Text(stringResource(Res.string.settings_transfers_hint), style = Tg.type.bodySm, color = Tg.colors.textSecondary)
                                Gap()
                                Choices(listOf(1, 2, 3, 4, 6), settings.parallelTransfers, { it.toString() }) { n -> ctx.app.updateSettings { it.copy(parallelTransfers = n) } }
                                if (ctx.platform.isDesktop) {
                                    Divider()
                                    TgButton(stringResource(Res.string.settings_show_downloads), { ctx.platform.showDownloads() }, kind = ButtonKind.Ghost, inline = true)
                                }
                            }
                            // SYN-1, SYN-3: folders on this computer kept backed up in the Drive.
                            SettingsPage.Backup -> SettingsGroup {
                                val pickFolder = ctx.platform.pickFolder
                                Text(stringResource(Res.string.settings_backup_body), style = Tg.type.bodyMd, color = Tg.colors.textSecondary)
                                val rules by ctx.app.backups.collectAsState()
                                rules.forEach { r -> Gap(); BackupRow(ctx, r) }
                                Gap()
                                if (pickFolder != null) TgButton(stringResource(Res.string.settings_backup_add), {
                                    pickFolder { dir ->
                                        ctx.scope.launch { ctx.say(if (ctx.app.addBackup(dir)) Res.string.settings_backup_added else Res.string.settings_backup_not_added, dir.name) }
                                    }
                                }, kind = ButtonKind.Secondary, icon = Lucide.FolderSync)
                            }
                            SettingsPage.Import -> ImportPage(ctx, importing) { importing = it }
                            // VLT-5: how long an unlocked Vault stays open without use.
                            SettingsPage.Vault -> SettingsGroup {
                                Text(stringResource(Res.string.settings_vault_body), style = Tg.type.bodyMd, color = Tg.colors.textSecondary)
                                Gap()
                                Choices(listOf(1, 5, 15, 60), settings.vaultAutoLockMinutes, { m ->
                                    if (m == 60) stringResource(Res.string.settings_vault_hour) else stringResource(Res.string.settings_vault_minutes, formatCount(m))
                                }) { m -> ctx.app.updateSettings { it.copy(vaultAutoLockMinutes = m) } }
                                val openVaults by ctx.drive.unlockedVaults.collectAsState()
                                if (openVaults.isNotEmpty()) {
                                    Divider()
                                    TgButton(stringResource(Res.string.settings_vault_lock_all), { openVaults.forEach(ctx.drive::lockVault); ctx.say(Res.string.settings_vault_locked) }, kind = ButtonKind.Secondary)
                                }
                            }
                            SettingsPage.Updates -> SettingsGroup { UpdatesBody(ctx, settings.checkUpdates) }
                            SettingsPage.About -> SettingsGroup {
                                Column(Modifier.padding(bottom = Tg.space.spaceStackMd), verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm)) {
                                    com.teragram.ui.components.AppIcon(Modifier.size(Tg.space.sizeAppIcon))
                                    com.teragram.ui.components.Wordmark()
                                }
                                Text(stringResource(Res.string.settings_version, ctx.platform.appVersion), style = Tg.type.bodyLg, color = Tg.colors.textPrimary)
                                Text(stringResource(Res.string.settings_about_body), style = Tg.type.bodyMd, color = Tg.colors.textSecondary)
                                Divider()
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm), verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm)) {
                                    // APP-3: a log to attach to a bug report; it never holds names, numbers or keys.
                                    TgButton(stringResource(Res.string.settings_export_logs), {
                                        ctx.scope.launch { ctx.say(if (ctx.app.exportLogs() != null) Res.string.settings_logs_saved else Res.string.settings_logs_failed) }
                                    }, kind = ButtonKind.Secondary, icon = Lucide.FileText)
                                    TgButton(stringResource(Res.string.settings_terms), { ctx.platform.openLink("https://telegram.org/tos") }, kind = ButtonKind.Ghost)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmSignOut) {
        TgDialog(
            stringResource(Res.string.settings_sign_out_title), { confirmSignOut = false }, stringResource(Res.string.settings_sign_out), danger = true,
            onConfirm = { confirmSignOut = false; ctx.scope.launch { ctx.app.signOut() } },
        ) {
            Text(
                stringResource(Res.string.settings_sign_out_body),
                style = Tg.type.bodyLg, color = Tg.colors.textSecondary,
            )
        }
    }
}

@Composable
private fun BackupRow(ctx: ScreenContext, r: com.teragram.core.backup.BackupRule) {
    // By key, not by English text, so it keeps working in every language (APP-6).
    val guard = r.paused && r.problemText?.key == com.teragram.core.backup.BackupService.GUARD_KEY
    com.teragram.ui.components.Panel(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm)) {
            Text(java.io.File(r.localPath).name.ifEmpty { r.localPath }, style = Tg.type.titleSm, color = Tg.colors.textPrimary)
            MiddleText(r.localPath, style = Tg.type.bodySm, color = Tg.colors.textSecondary)
            Text(
                when {
                    r.problem.isNotEmpty() -> r.problemText?.localized() ?: r.problem
                    r.paused -> stringResource(Res.string.settings_backup_paused)
                    r.uploading > 0 -> pluralStringResource(Res.plurals.settings_backup_uploading, r.uploading, formatCount(r.uploading))
                    r.lastPassAt > 0 -> pluralStringResource(Res.plurals.settings_backup_done, r.files.size, formatCount(r.files.size), formatDate(r.lastPassAt))
                    else -> stringResource(Res.string.settings_backup_starting)
                },
                style = Tg.type.bodySm.copy(fontFeatureSettings = "tnum"), color = if (r.problem.isNotEmpty()) Tg.colors.textWarning else Tg.colors.textSecondary,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm), verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm)) {
                if (guard) TgButton(stringResource(Res.string.settings_backup_allow_removals), { ctx.scope.launch { ctx.app.allowBackupRemovals(r.id) } }, kind = ButtonKind.Secondary)
                TgButton(stringResource(if (r.paused) Res.string.settings_backup_resume else Res.string.settings_backup_pause), { ctx.scope.launch { ctx.app.setBackupPaused(r.id, !r.paused) } }, kind = ButtonKind.Secondary)
                TgButton(stringResource(Res.string.settings_backup_stop), {
                    ctx.scope.launch { ctx.app.removeBackup(r.id); ctx.say(Res.string.settings_backup_stopped) }
                }, kind = ButtonKind.Ghost)
            }
        }
    }
}

/** Opens Settings at a category from elsewhere (Media's poster prompt). */
object SettingsLink {
    var open: String? = null
    fun take(): String? = open.also { open = null }
}

/** Settings' categories, in the order they're listed (docs/SETTINGS.md). */
private enum class SettingsPage(val title: StringResource, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Account(Res.string.settings_account, Lucide.User),
    Appearance(Res.string.settings_appearance, Lucide.Palette),
    Playback(Res.string.settings_playback, Lucide.Film),
    Photos(Res.string.settings_photos, Lucide.Images),
    Storage(Res.string.settings_storage, Lucide.HardDrive),
    Transfers(Res.string.settings_transfers, Lucide.ArrowUpDown),
    Backup(Res.string.settings_backup, Lucide.FolderSync),
    Import(Res.string.settings_import, Lucide.Import),
    Vault(Res.string.settings_vault, Lucide.Lock),
    Updates(Res.string.update_title, Lucide.RefreshCw),
    About(Res.string.settings_about, Lucide.Info),
}

/** The category list: an icon and a name per row; the open one is tinted. */
@Composable
private fun SettingsNavList(pages: List<SettingsPage>, current: SettingsPage?, fill: Boolean, onPick: (SettingsPage) -> Unit) {
    Column(
        (if (fill) Modifier.fillMaxSize() else Modifier.width(Tg.space.space96 * 2 + Tg.space.space48 + Tg.space.space8 + Tg.space.space2).fillMaxHeight())
            .background(Tg.colors.surfaceNav).verticalScroll(rememberScrollState()).padding(Tg.space.spaceInsetSm),
        verticalArrangement = Arrangement.spacedBy(Tg.space.space2),
    ) {
        Text(
            stringResource(Res.string.nav_settings), style = Tg.type.titleLg, color = Tg.colors.textPrimary,
            modifier = Modifier.padding(start = Tg.space.spaceInsetSm, top = Tg.space.spaceInsetSm, bottom = Tg.space.spaceStackMd).semantics { heading() },
        )
        pages.forEach { p ->
            val selected = current == p
            Row(
                Modifier.fillMaxWidth().heightIn(min = Tg.space.sizeControlMd).clip(RoundedCornerShape(Tg.space.radiusControl))
                    .background(if (selected) Tg.colors.bgAccentSubtle else androidx.compose.ui.graphics.Color.Transparent)
                    .selectable(selected, role = Role.Tab) { onPick(p) }
                    .padding(horizontal = Tg.space.spaceInsetSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.material3.Icon(p.icon, null, tint = if (selected) Tg.colors.textAccent else Tg.colors.iconDefault, modifier = Modifier.size(Tg.space.sizeIconSm))
                Spacer(Modifier.width(Tg.space.spaceInlineSm))
                Text(stringResource(p.title), style = Tg.type.bodyMd, color = Tg.colors.textPrimary, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
        }
    }
}

/** A rounded group of settings, with an optional heading above its rows. */
@Composable
private fun SettingsGroup(title: StringResource? = null, content: @Composable () -> Unit) {
    Column {
        if (title != null) Text(
            stringResource(title), style = Tg.type.titleSm, color = Tg.colors.textPrimary,
            modifier = Modifier.padding(start = Tg.space.space4, bottom = Tg.space.spaceStackSm).semantics { heading() },
        )
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(Tg.space.radiusContainer)).background(Tg.colors.surfaceRaised)
                .padding(Tg.space.spaceInsetMd),
        ) { content() }
    }
}

/** One setting: its name and a line of help on the left, its control on the right. */
@Composable
private fun SettingsRow(title: String, hint: String? = null, control: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = Tg.space.spaceInlineMd)) {
            Text(title, style = Tg.type.bodyLg, color = Tg.colors.textPrimary)
            if (hint != null) Text(hint, style = Tg.type.bodySm, color = Tg.colors.textSecondary)
        }
        control()
    }
}

/** A hairline between rows of one group. */
@Composable
private fun Divider() {
    Box(Modifier.padding(vertical = Tg.space.spaceStackSm).fillMaxWidth().height(Tg.space.borderWidth1).background(Tg.colors.borderSubtle))
}

/** A short set of choices, the current one filled. */
@Composable
private fun <T> Choices(options: List<T>, current: T, label: @Composable (T) -> String, onPick: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm), verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm)) {
        options.forEach { o -> TgButton(label(o), { onPick(o) }, kind = if (o == current) ButtonKind.Primary else ButtonKind.Secondary) }
    }
}

/** Import: bring channels and Saved Messages in (D-041). */
@Composable
private fun ImportPage(ctx: ScreenContext, importing: String?, setImporting: (String?) -> Unit) {
    var importingFolders by remember { mutableStateOf(false) }
    Text(stringResource(Res.string.settings_import_body), style = Tg.type.bodyMd, color = Tg.colors.textSecondary)
    SettingsGroup {
        SettingsRow(stringResource(Res.string.settings_import_saved), stringResource(Res.string.settings_import_saved_hint)) {
            TgButton(stringResource(if (importing == "saved") Res.string.settings_importing else Res.string.settings_import_run), {
                setImporting("saved")
                ctx.scope.launch {
                    val n = runCatching { ctx.drive.importSavedMessages() }.getOrElse { ctx.say(Res.string.settings_import_stopped, it.message.toString()); -1 }
                    setImporting(null)
                    if (n == 0) ctx.say(Res.string.settings_import_saved_none)
                    else if (n > 0) ctx.sayPlural(Res.plurals.settings_import_saved_added, n, formatCount(n))
                }
            }, kind = ButtonKind.Secondary, enabled = importing == null)
        }
        Divider()
        SettingsRow(stringResource(Res.string.import_folders), stringResource(Res.string.settings_import_folders_hint)) {
            TgButton(stringResource(Res.string.settings_import_choose), { importingFolders = true }, kind = ButtonKind.Secondary, enabled = importing == null)
        }
    }
    if (importingFolders) LinkChannelDialog(ctx, library = false, onDismiss = { importingFolders = false }, multiple = true)
}

/** Updates: the automatic check, Check now, and what was found. */
@Composable
private fun UpdatesBody(ctx: ScreenContext, auto: Boolean) {
    if (!ctx.app.updatesConfigured) {
        Text(stringResource(Res.string.update_not_configured), style = Tg.type.bodyMd, color = Tg.colors.textSecondary)
        return
    }
    SettingsRow(stringResource(Res.string.update_auto), stringResource(Res.string.update_body)) {
        Switch(auto, { on -> ctx.app.updateSettings { it.copy(checkUpdates = on) } }, colors = SwitchDefaults.colors(checkedTrackColor = Tg.colors.bgActionPrimary))
    }
    Divider()
    val update by ctx.app.update.collectAsState()
    var checking by remember { mutableStateOf(false) }
    var outcome by remember { mutableStateOf<Boolean?>(null) }
    var checked by remember { mutableStateOf(false) }
    update?.let { u ->
        Text(stringResource(Res.string.update_available, u.version), style = Tg.type.titleSm, color = Tg.colors.textPrimary)
        if (u.notes.isNotBlank()) Text(u.notes.take(400), style = Tg.type.bodySm, color = Tg.colors.textSecondary, maxLines = 6, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        Gap()
        TgButton(stringResource(Res.string.update_open), { ctx.platform.openLink(u.pageUrl) }, icon = Lucide.Download)
        Gap()
    }
    if (checked && update == null) {
        Text(stringResource(if (outcome == null) Res.string.update_failed else Res.string.update_latest), style = Tg.type.bodySm, color = Tg.colors.textSecondary)
        Gap()
    }
    TgButton(stringResource(if (checking) Res.string.update_checking else Res.string.update_check_now), {
        checking = true
        ctx.scope.launch { outcome = ctx.app.checkForUpdates(); checking = false; checked = true }
    }, kind = ButtonKind.Secondary, enabled = !checking)
}

/**
 * The six wallpapers as small pictures, then the user's own picture and a tile to choose one
 * (owner, 2026-12-16); the chosen one has an accent ring.
 */
@Composable
private fun WallpaperPicker(ctx: ScreenContext, current: String, onPick: (String) -> Unit) {
    val custom by ctx.app.customWallpaper.collectAsState()
    val isCustom = current == com.teragram.core.app.CUSTOM_WALLPAPER && custom != null
    val choose = {
        ctx.platform.pickFiles { files, _ ->
            val f = files.firstOrNull() ?: return@pickFiles
            ctx.scope.launch {
                // Only a picture this app can draw is taken; the file is copied, the original stays put.
                val readable = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    f.length() in 1..WALLPAPER_PICK_MAX && runCatching { com.teragram.ui.platform.decodeImageBitmap(f.readBytes(), 64) }.getOrNull() != null
                }
                if (!readable || !ctx.app.setCustomWallpaper(f)) ctx.say(Res.string.wallpaper_not_picture)
            }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineMd), verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackMd)) {
        val shape = RoundedCornerShape(Tg.space.radiusControl)
        custom?.let { file ->
            WallpaperTile(stringResource(Res.string.wallpaper_custom), isCustom, shape, { onPick(com.teragram.core.app.CUSTOM_WALLPAPER) }) {
                com.teragram.ui.app.HomeWallpaper(ctx.app, com.teragram.core.app.CUSTOM_WALLPAPER, Modifier.fillMaxSize())
            }
        }
        com.teragram.ui.app.Wallpaper.entries.forEach { w ->
            val chosen = !isCustom && w == com.teragram.ui.app.Wallpaper.of(current)
            WallpaperTile(stringResource(w.label), chosen, shape, { onPick(w.key) }) { com.teragram.ui.app.WallpaperCanvas(w, Modifier.fillMaxSize()) }
        }
        // The last tile picks a picture from this device.
        WallpaperTile(stringResource(Res.string.wallpaper_choose), false, shape, choose) {
            Box(Modifier.fillMaxSize().background(Tg.colors.bgNeutralSubtle), contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(Lucide.ImagePlus, null, tint = Tg.colors.iconDefault, modifier = Modifier.size(Tg.space.sizeIconMd))
            }
        }
    }
}

@Composable
private fun WallpaperTile(label: String, chosen: Boolean, shape: androidx.compose.ui.graphics.Shape, onClick: () -> Unit, picture: @Composable () -> Unit) {
    Column(
        Modifier.width(Tg.space.space80).clip(shape).selectable(chosen, role = Role.RadioButton, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackXs),
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(shape)
                .border(if (chosen) Tg.space.borderWidth2 else Tg.space.borderWidth1, if (chosen) Tg.colors.borderFocus else Tg.colors.borderSubtle, shape),
        ) { picture() }
        Text(label, style = Tg.type.bodySm, color = if (chosen) Tg.colors.textPrimary else Tg.colors.textSecondary, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

/** Pictures bigger than this aren't offered as a wallpaper. */
private const val WALLPAPER_PICK_MAX = 40L * 1024 * 1024

/** Home's Photos card: a slideshow, or the one photo chosen in the photo viewer (owner, 2026-12-16). */
@Composable
private fun HomePhotoSetting(ctx: ScreenContext, homePhoto: String) {
    val state by ctx.drive.state.collectAsState()
    val pinned = state[homePhoto]?.takeIf { it.trashedAt == null }
    SettingsGroup(Res.string.settings_home_photo) {
        SettingsRow(
            pinned?.name ?: stringResource(Res.string.settings_home_photo_slideshow),
            stringResource(Res.string.settings_home_photo_hint),
        ) {
            if (pinned != null) TgButton(stringResource(Res.string.settings_home_photo_use_slideshow), { ctx.app.updateSettings { it.copy(homePhoto = "") } }, kind = ButtonKind.Secondary)
        }
    }
}

/** Every folder that holds pictures, each with a switch: off keeps its pictures (and its subfolders') out of Photos (D-044). */
@Composable
private fun PhotoFolderSwitches(ctx: ScreenContext, hidden: List<String>) {
    val state by ctx.drive.state.collectAsState()
    val folders = remember(state) {
        com.teragram.core.media.MediaLibrary.from(state).photos.mapNotNull { it.parent }.distinct()
            .mapNotNull { state[it] }.filter { it.id != com.teragram.core.drive.DriveState.ROOT }
            .map { f -> f to state.path(f.id) }.sortedWith(compareBy { it.second.lowercase() })
    }
    Column {
        folders.forEach { (f, path) ->
            val hiddenByParent = hidden.any { it != f.id && state.isAncestorOrSelf(it, f.id) }
            Row(Modifier.fillMaxWidth().padding(vertical = Tg.space.space4), verticalAlignment = Alignment.CenterVertically) {
                com.teragram.ui.components.MiddleText(path, style = Tg.type.bodyLg, color = if (hiddenByParent) Tg.colors.textSecondary else Tg.colors.textPrimary, modifier = Modifier.weight(1f))
                Switch(
                    f.id !in hidden && !hiddenByParent,
                    { on -> ctx.app.updateSettings { s -> s.copy(photoHiddenFolders = if (on) s.photoHiddenFolders - f.id else s.photoHiddenFolders + f.id) } },
                    enabled = !hiddenByParent,
                    colors = SwitchDefaults.colors(checkedTrackColor = Tg.colors.bgActionPrimary),
                )
            }
        }
    }
}

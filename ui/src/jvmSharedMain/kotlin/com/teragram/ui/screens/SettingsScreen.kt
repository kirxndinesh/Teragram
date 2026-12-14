package com.teragram.ui.screens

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
import com.composables.icons.lucide.Lucide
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

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Tg.space.spaceInsetXl)) {
        // About 75 characters of 17px body text at most (owner's typography rules).
        Column(Modifier.widthIn(max = Tg.space.space96 * 6 + Tg.space.space64)) {
            PageHeader(stringResource(Res.string.nav_settings))

            SectionTitle(stringResource(Res.string.settings_account))
            Text(accountName, style = Tg.type.bodyLg, color = Tg.colors.textPrimary)
            Text(stringResource(Res.string.settings_account_body), style = Tg.type.bodyLg, color = Tg.colors.textSecondary)
            Gap()
            TgButton(stringResource(Res.string.settings_sign_out), { confirmSignOut = true }, kind = ButtonKind.Secondary, icon = Lucide.LogOut)

            SectionTitle(stringResource(Res.string.settings_import))
            Text(
                stringResource(Res.string.settings_import_body),
                style = Tg.type.bodyLg, color = Tg.colors.textSecondary,
            )
            Gap()
            var decryptingV1 by remember { mutableStateOf(false) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm), verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm)) {
                TgButton(stringResource(if (importing == "saved") Res.string.settings_importing else Res.string.settings_import_saved), {
                    importing = "saved"
                    ctx.scope.launch {
                        val n = runCatching { ctx.drive.importSavedMessages() }.getOrElse { ctx.say(Res.string.settings_import_stopped, it.message.toString()); -1 }
                        importing = null
                        if (n == 0) ctx.say(Res.string.settings_import_saved_none)
                        else if (n > 0) ctx.sayPlural(Res.plurals.settings_import_saved_added, n, formatCount(n))
                    }
                }, kind = ButtonKind.Secondary, enabled = importing == null)
                TgButton(stringResource(if (importing == "v1") Res.string.settings_importing else Res.string.settings_import_v1), {
                    importing = "v1"
                    ctx.scope.launch {
                        val r = runCatching { ctx.drive.importV1() }.getOrElse { ctx.say(Res.string.settings_import_stopped, it.message.toString()); null }
                        importing = null
                        if (r != null) when {
                            r.folders == 0 -> ctx.say(Res.string.settings_import_v1_none)
                            r.skippedEncrypted > 0 -> ctx.say(
                                Res.string.settings_import_v1_added_skipped,
                                formatCount(r.added), formatCount(r.folders), formatCount(r.skippedEncrypted),
                            )
                            else -> ctx.sayPlural(Res.plurals.settings_import_v1_added, r.added, formatCount(r.added), formatCount(r.folders))
                        }
                    }
                }, kind = ButtonKind.Secondary, enabled = importing == null)
                TgButton(stringResource(Res.string.v1_decrypt_button), { decryptingV1 = true }, kind = ButtonKind.Secondary, enabled = importing == null)
            }
            if (decryptingV1) V1DecryptDialog(ctx) { decryptingV1 = false }

            SectionTitle(stringResource(Res.string.settings_appearance))
            Row(horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm)) {
                listOf(
                    Triple("system", Res.string.settings_appearance_system, Lucide.Monitor),
                    Triple("light", Res.string.settings_appearance_light, Lucide.Sun),
                    Triple("dark", Res.string.settings_appearance_dark, Lucide.Moon),
                ).forEach { (key, label, icon) ->
                    TgButton(stringResource(label), { ctx.app.updateSettings { it.copy(appearance = key) } }, kind = if (settings.appearance == key) ButtonKind.Primary else ButtonKind.Secondary, icon = icon)
                }
            }

            SectionTitle(stringResource(Res.string.settings_storage))
            Text(
                stringResource(Res.string.settings_storage_body, cacheSize?.let(::formatBytes) ?: "…", formatBytes(settings.cacheLimitMb * TelegramFiles.MIB)),
                style = Tg.type.bodyLg, color = Tg.colors.textSecondary,
            )
            Gap()
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm), verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm)) {
                listOf(1_024, 2_048, 5_120, 10_240, 20_480).forEach { mb ->
                    TgButton(formatBytes(mb * TelegramFiles.MIB), { ctx.app.updateSettings { it.copy(cacheLimitMb = mb) } }, kind = if (settings.cacheLimitMb == mb) ButtonKind.Primary else ButtonKind.Secondary)
                }
            }
            Gap()
            TgButton(stringResource(Res.string.settings_clear_cache), {
                ctx.scope.launch {
                    ctx.drive.trimCache(0)
                    cacheSize = ctx.drive.cacheSize()
                    ctx.say(Res.string.settings_cache_cleared)
                }
            }, kind = ButtonKind.Ghost)

            // OFF-2: pinned files live outside the cache above, so clearing the cache never removes them.
            SectionTitle(stringResource(Res.string.settings_offline))
            val offline by ctx.drive.offline.collectAsState()
            var offlineBytes by remember { mutableStateOf<Long?>(null) }
            LaunchedEffect(offline) { offlineBytes = runCatching { ctx.drive.offlineBytes() }.getOrNull() }
            Text(
                if (offline.isEmpty()) stringResource(Res.string.settings_offline_empty)
                else pluralStringResource(Res.plurals.settings_offline_kept, offline.size, formatCount(offline.size), offlineBytes?.let(::formatBytes) ?: "…"),
                style = Tg.type.bodyLg, color = Tg.colors.textSecondary,
            )
            if (offline.isNotEmpty() || ctx.drive.pins.value.isNotEmpty()) {
                Gap()
                TgButton(stringResource(Res.string.settings_offline_remove), {
                    ctx.scope.launch {
                        ctx.drive.clearOffline()
                        ctx.say(Res.string.settings_offline_removed)
                    }
                }, kind = ButtonKind.Ghost)
            }

            // SYN-1, SYN-3: folders on this computer kept backed up in the Drive.
            val pickFolder = ctx.platform.pickFolder
            if (ctx.app.backupsAvailable && pickFolder != null) {
                SectionTitle(stringResource(Res.string.settings_backup))
                Text(
                    stringResource(Res.string.settings_backup_body),
                    style = Tg.type.bodyLg, color = Tg.colors.textSecondary,
                )
                val rules by ctx.app.backups.collectAsState()
                rules.forEach { r -> Gap(); BackupRow(ctx, r) }
                Gap()
                TgButton(stringResource(Res.string.settings_backup_add), {
                    pickFolder { dir ->
                        ctx.scope.launch {
                            ctx.say(if (ctx.app.addBackup(dir)) Res.string.settings_backup_added else Res.string.settings_backup_not_added, dir.name)
                        }
                    }
                }, kind = ButtonKind.Secondary, icon = Lucide.FolderSync)
            }

            // VLT-5: how long an unlocked Vault stays open without use.
            SectionTitle(stringResource(Res.string.settings_vault))
            Text(stringResource(Res.string.settings_vault_body), style = Tg.type.bodyLg, color = Tg.colors.textSecondary)
            Gap()
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm), verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm)) {
                listOf(1, 5, 15, 60).forEach { m ->
                    TgButton(if (m == 60) stringResource(Res.string.settings_vault_hour) else stringResource(Res.string.settings_vault_minutes, formatCount(m)), { ctx.app.updateSettings { it.copy(vaultAutoLockMinutes = m) } }, kind = if (settings.vaultAutoLockMinutes == m) ButtonKind.Primary else ButtonKind.Secondary)
                }
            }
            val openVaults by ctx.drive.unlockedVaults.collectAsState()
            if (openVaults.isNotEmpty()) {
                Gap()
                TgButton(stringResource(Res.string.settings_vault_lock_all), { openVaults.forEach(ctx.drive::lockVault); ctx.say(Res.string.settings_vault_locked) }, kind = ButtonKind.Ghost)
            }

            SectionTitle(stringResource(Res.string.settings_transfers))
            Text(stringResource(Res.string.settings_transfers_parallel), style = Tg.type.bodyLg, color = Tg.colors.textSecondary)
            Gap()
            Row(horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm)) {
                listOf(1, 2, 3, 4, 6).forEach { n ->
                    TgButton(n.toString(), { ctx.app.updateSettings { it.copy(parallelTransfers = n) } }, kind = if (settings.parallelTransfers == n) ButtonKind.Primary else ButtonKind.Secondary)
                }
            }
            Text(stringResource(Res.string.settings_transfers_hint), style = Tg.type.bodySm, color = Tg.colors.textTertiary, modifier = Modifier.padding(top = Tg.space.spaceStackXs))
            if (ctx.platform.isDesktop) {
                Gap()
                TgButton(stringResource(Res.string.settings_show_downloads), { ctx.platform.showDownloads() }, kind = ButtonKind.Ghost, inline = true)
            }

            SectionTitle(stringResource(Res.string.settings_playback))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(Res.string.settings_autoplay), style = Tg.type.bodyLg, color = Tg.colors.textPrimary)
                    Text(stringResource(Res.string.settings_autoplay_hint), style = Tg.type.bodySm, color = Tg.colors.textSecondary)
                }
                Switch(
                    settings.autoplayNext, { on -> ctx.app.updateSettings { it.copy(autoplayNext = on) } },
                    colors = SwitchDefaults.colors(checkedTrackColor = Tg.colors.bgActionPrimary),
                )
            }

            // Updates: a notice and a link to the release page; nothing is installed by the app.
            SectionTitle(stringResource(Res.string.update_title))
            if (!ctx.app.updatesConfigured) {
                Text(stringResource(Res.string.update_not_configured), style = Tg.type.bodyLg, color = Tg.colors.textSecondary)
            } else {
                Text(stringResource(Res.string.update_body), style = Tg.type.bodyLg, color = Tg.colors.textSecondary)
                Gap()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.update_auto), style = Tg.type.bodyLg, color = Tg.colors.textPrimary, modifier = Modifier.weight(1f))
                    Switch(
                        settings.checkUpdates, { on -> ctx.app.updateSettings { it.copy(checkUpdates = on) } },
                        colors = SwitchDefaults.colors(checkedTrackColor = Tg.colors.bgActionPrimary),
                    )
                }
                Gap()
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

            SectionTitle(stringResource(Res.string.settings_about))
            Text(stringResource(Res.string.settings_version, ctx.platform.appVersion), style = Tg.type.bodyLg, color = Tg.colors.textPrimary)
            Text(
                stringResource(Res.string.settings_about_body),
                style = Tg.type.bodyLg, color = Tg.colors.textSecondary,
            )
            Gap()
            TgButton(stringResource(Res.string.settings_terms), { ctx.platform.openLink("https://telegram.org/tos") }, kind = ButtonKind.Ghost, inline = true)
            Gap()
            // APP-3: a log to attach to a bug report; it never holds names, numbers or keys.
            TgButton(stringResource(Res.string.settings_export_logs), {
                ctx.scope.launch {
                    val where = ctx.app.exportLogs()
                    ctx.say(if (where != null) Res.string.settings_logs_saved else Res.string.settings_logs_failed)
                }
            }, kind = ButtonKind.Secondary, icon = Lucide.FileText)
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

/** IMP-4: the v1 passphrase, then a run that decrypts and re-uploads v1's encrypted files. */
@Composable
private fun V1DecryptDialog(ctx: ScreenContext, onDone: () -> Unit) {
    var pass by remember { mutableStateOf("") }
    var progress by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val busy = progress != null
    com.teragram.ui.components.TgDialog(
        stringResource(Res.string.v1_decrypt_title), onDismiss = { if (!busy) onDone() },
        confirmText = progress?.let { (d, t) -> stringResource(Res.string.v1_decrypt_running, formatCount(d), formatCount(t)) } ?: stringResource(Res.string.v1_decrypt_start),
        onConfirm = {
            progress = 0 to 0
            val secret = pass.toCharArray()
            ctx.scope.launch {
                val r = ctx.app.decryptV1(secret) { d, t -> progress = d to t }
                secret.fill(' ')
                progress = null
                pass = ""
                when {
                    r == null -> {}
                    r.decrypted + r.wrongPassphrase + r.failed + r.alreadyDone == 0 -> ctx.say(Res.string.v1_decrypt_none)
                    else -> ctx.say(Res.string.v1_decrypt_result, formatCount(r.decrypted), formatCount(r.wrongPassphrase), formatCount(r.failed), formatCount(r.alreadyDone))
                }
                onDone()
            }
        },
        confirmEnabled = pass.isNotEmpty() && !busy,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm)) {
            Text(stringResource(Res.string.v1_decrypt_body), style = Tg.type.bodyLg, color = Tg.colors.textSecondary)
            com.teragram.ui.components.TgTextField(pass, { pass = it }, stringResource(Res.string.v1_decrypt_passphrase), password = true)
            if (!com.teragram.core.v1.Tdenc2.v1VectorsVerified) Text(stringResource(Res.string.v1_decrypt_beta), style = Tg.type.bodySm, color = Tg.colors.textTertiary)
        }
    }
}

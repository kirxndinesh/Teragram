package com.teragram.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.FolderOpen
import com.composables.icons.lucide.Import
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pause
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.RotateCcw
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.Upload
import com.composables.icons.lucide.X
import com.teragram.core.drive.DriveSearch
import com.teragram.core.drive.DriveState
import com.teragram.core.drive.Node
import com.teragram.core.drive.Op
import com.teragram.core.media.FileKind
import com.teragram.core.media.MediaLibrary
import com.teragram.core.media.formatBytes
import com.teragram.core.transfer.Transfer
import com.teragram.core.transfer.TransferKind
import com.teragram.core.transfer.TransferStatus
import com.teragram.ui.components.MiddleText
import com.teragram.ui.app.ScreenContext
import com.teragram.ui.app.Section
import com.teragram.ui.app.formatCount
import com.teragram.ui.components.Badge
import com.teragram.ui.components.ButtonKind
import com.teragram.ui.components.EmptyState
import com.teragram.ui.components.PageHeader
import com.teragram.ui.components.Panel
import com.teragram.ui.components.ProgressLine
import com.teragram.ui.components.SectionTitle
import com.teragram.ui.components.TgButton
import com.teragram.ui.components.TgDialog
import com.teragram.ui.components.TgIconButton
import com.teragram.ui.components.Tone
import com.teragram.ui.res.*
import com.teragram.ui.app.localized
import com.teragram.ui.theme.Tg
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

// ---------------- Home ----------------

/** Home: what's stored, what's playing, what's moving, and the quick actions (PRD §5). */
@Composable
internal fun TransferLine(t: Transfer) {
    Column(verticalArrangement = Arrangement.spacedBy(Tg.space.space4)) {
        MiddleText(t.name, style = Tg.type.bodyMd, color = Tg.colors.textPrimary)
        Text(
            statusText(t), style = Tg.type.bodySm.copy(fontFeatureSettings = "tnum"), maxLines = 2, overflow = TextOverflow.Ellipsis,
            color = if (t.status == TransferStatus.Failed) Tg.colors.textDanger else Tg.colors.textSecondary,
        )
        if (t.status != TransferStatus.Done && t.status != TransferStatus.Cancelled) {
            ProgressLine(if (t.status == TransferStatus.Queued) null else t.fraction, color = if (t.status == TransferStatus.Failed) Tg.colors.bgDangerBold else Tg.colors.bgActionPrimary)
        }
    }
}

@Composable
private fun statusText(t: Transfer): String = when (t.status) {
    TransferStatus.Queued -> stringResource(Res.string.transfers_waiting)
    TransferStatus.Preparing -> stringResource(Res.string.transfers_preparing, formatCount((t.fraction * 100).toInt()))
    TransferStatus.Running -> stringResource(Res.string.transfers_progress, formatBytes(t.done), formatBytes(t.size))
    TransferStatus.Paused -> stringResource(Res.string.transfers_paused)
    TransferStatus.Done -> stringResource(if (t.kind == TransferKind.Upload) Res.string.transfers_uploaded else Res.string.transfers_downloaded)
    TransferStatus.Failed -> t.errorText?.localized() ?: t.error ?: stringResource(Res.string.transfers_failed)
    TransferStatus.Cancelled -> stringResource(Res.string.transfers_cancelled)
}

// ---------------- Transfers ----------------

/** Transfers (TRF-3): every upload and download with progress, pause, resume, retry and cancel. */
@Composable
fun TransfersScreen(ctx: ScreenContext) {
    val items by ctx.transfers.items.collectAsState()
    Column(Modifier.fillMaxSize()) {
        val activeCount = items.count { it.active }
        com.teragram.ui.app.AppHead(stringResource(Res.string.nav_transfers)) {
            if (items.any { !it.active && it.status != TransferStatus.Paused }) TgButton(stringResource(Res.string.transfers_clear_finished), { ctx.scope.launch { ctx.transfers.clearFinished() } }, kind = ButtonKind.Ghost, small = true)
        }
        if (items.isEmpty()) {
            com.teragram.ui.app.SpaceEmpty(Lucide.Upload, stringResource(Res.string.transfers_empty_title), stringResource(Res.string.transfers_empty_body))
            return@Column
        }
        Text(
            pluralStringResource(Res.plurals.transfers_subtitle, activeCount, formatCount(activeCount)), style = Tg.type.bodySm, color = Tg.colors.textSecondary,
            modifier = Modifier.padding(horizontal = Tg.space.spaceInsetLg + Tg.space.space4, vertical = Tg.space.spaceInsetMd),
        )
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = Tg.space.spaceInsetLg + Tg.space.space4), verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackMd), contentPadding = PaddingValues(bottom = Tg.space.spaceSectionSm)) {
            items(items.sortedWith(compareByDescending<Transfer> { it.active }.thenByDescending { it.createdAt }), key = { it.id }) { t ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(
                        if (t.kind == TransferKind.Upload) Lucide.Upload else Lucide.Download,
                        stringResource(if (t.kind == TransferKind.Upload) Res.string.common_upload else Res.string.common_download),
                        tint = if (t.status == TransferStatus.Failed) Tg.colors.textDanger else Tg.colors.iconSubtle,
                        modifier = Modifier.size(Tg.space.sizeIconMd),
                    )
                    Spacer(Modifier.width(Tg.space.spaceInlineMd))
                    Column(Modifier.weight(1f)) { TransferLine(t) }
                    Spacer(Modifier.width(Tg.space.spaceInlineSm))
                    when (t.status) {
                        TransferStatus.Queued, TransferStatus.Preparing, TransferStatus.Running ->
                            TgIconButton(Lucide.Pause, stringResource(Res.string.transfers_pause, t.name), { ctx.scope.launch { ctx.transfers.pause(t.id) } })
                        TransferStatus.Paused -> TgIconButton(Lucide.Play, stringResource(Res.string.transfers_resume, t.name), { ctx.scope.launch { ctx.transfers.resume(t.id) } })
                        TransferStatus.Failed -> TgIconButton(Lucide.RotateCcw, stringResource(Res.string.transfers_retry, t.name), { ctx.scope.launch { ctx.transfers.resume(t.id) } })
                        TransferStatus.Done -> if (t.kind == TransferKind.Download && t.deliveredTo.isNotEmpty()) {
                            TgIconButton(Lucide.FolderOpen, stringResource(Res.string.transfers_open, t.name), { ctx.platform.openDownloaded(t.deliveredTo) })
                        } else TgIconButton(Lucide.Check, stringResource(Res.string.transfers_done), {}, enabled = false)
                        TransferStatus.Cancelled -> {}
                    }
                    if (t.active || t.status == TransferStatus.Paused || t.status == TransferStatus.Failed) {
                        TgIconButton(Lucide.X, stringResource(Res.string.transfers_cancel, t.name), { ctx.scope.launch { ctx.transfers.cancel(t.id) } })
                    }
                }
            }
        }
    }
}

// ---------------- Trash ----------------

/** Trash (DRV-5): restore, or delete forever (which removes the Telegram messages). */
@Composable
fun TrashScreen(ctx: ScreenContext) {
    val state by ctx.drive.state.collectAsState()
    val trashed = state.trash()
    var confirm by remember { mutableStateOf<List<Node>?>(null) }
    Column(Modifier.fillMaxSize()) {
        com.teragram.ui.app.AppHead(stringResource(Res.string.nav_trash)) {
            if (trashed.isNotEmpty()) TgButton(stringResource(Res.string.trash_empty_trash), { confirm = trashed }, kind = ButtonKind.Secondary, icon = Lucide.Trash2, small = true)
        }
        if (trashed.isEmpty()) {
            com.teragram.ui.app.SpaceEmpty(Lucide.Trash2, stringResource(Res.string.trash_empty_title), stringResource(Res.string.trash_empty_body))
            return@Column
        }
        Text(
            stringResource(Res.string.trash_subtitle), style = Tg.type.bodySm, color = Tg.colors.textSecondary,
            modifier = Modifier.padding(horizontal = Tg.space.spaceInsetLg + Tg.space.space4, vertical = Tg.space.spaceInsetMd),
        )
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = Tg.space.spaceInsetMd)) {
            items(trashed, key = { it.id }) { n ->
                FileRow(ctx, n, subtitle = stringResource(Res.string.trash_row_subtitle, folderLabel(state, n.parent), formatDate(n.trashedAt ?: 0)), onClick = {}) { dismiss ->
                    MenuItem(stringResource(Res.string.trash_restore), Lucide.RotateCcw) { dismiss(); ctx.scope.launch { ctx.drive.submit(Op.Restore(n.id)); ctx.say(Res.string.trash_restored, n.name) } }
                    MenuItem(stringResource(Res.string.trash_delete_forever), Lucide.Trash2, danger = true) { dismiss(); confirm = listOf(n) }
                }
            }
        }
    }
    confirm?.let { doomed ->
        val linkedOnly = doomed.all { it.linked }
        TgDialog(
            title = if (doomed.size == 1) stringResource(Res.string.trash_delete_one_title, doomed[0].name)
            else pluralStringResource(Res.plurals.trash_delete_count_title, doomed.size, formatCount(doomed.size)),
            onDismiss = { confirm = null }, confirmText = stringResource(Res.string.trash_delete_forever), dismissText = stringResource(Res.string.common_cancel), danger = true,
            onConfirm = {
                confirm = null
                ctx.scope.launch {
                    doomed.forEach { ctx.drive.deleteForever(it.id) }
                    if (doomed.size == 1) ctx.say(Res.string.trash_deleted_one, doomed[0].name)
                    else ctx.sayPlural(Res.plurals.trash_deleted_count, doomed.size, formatCount(doomed.size))
                }
            },
        ) {
            Text(
                stringResource(if (linkedOnly) Res.string.trash_delete_linked_body else Res.string.trash_delete_body),
                style = Tg.type.bodyMd, color = Tg.colors.textSecondary,
            )
        }
    }
}

// ---------------- Search ----------------

/** Search results (SRC-1, SRC-3): instant, on this device, with a type filter. */
@Composable
fun SearchResults(ctx: ScreenContext, query: String, onDone: () -> Unit) {
    val state by ctx.drive.state.collectAsState()
    var kind by remember { mutableStateOf<FileKind?>(null) }
    val hits = remember(state, query, kind) { DriveSearch.search(state, query, kind) }
    Column(Modifier.fillMaxSize().padding(horizontal = Tg.space.spaceInsetXl)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm), modifier = Modifier.padding(vertical = Tg.space.spaceStackSm)) {
            val kinds = listOf<Pair<FileKind?, StringResource>>(
                null to Res.string.search_kind_everything, FileKind.Folder to Res.string.search_kind_folders, FileKind.Video to Res.string.search_kind_videos,
                FileKind.Image to Res.string.search_kind_photos, FileKind.Pdf to Res.string.search_kind_pdfs, FileKind.Document to Res.string.search_kind_documents,
                FileKind.Audio to Res.string.search_kind_audio,
            )
            items(kinds) { (k, label) -> TgButton(stringResource(label), { kind = k }, kind = if (kind == k) ButtonKind.Primary else ButtonKind.Secondary) }
        }
        if (hits.isEmpty()) {
            EmptyState(Lucide.Search, stringResource(Res.string.search_empty_title, query), stringResource(Res.string.search_empty_body))
            return@Column
        }
        Text(pluralStringResource(Res.plurals.search_results, hits.size, formatCount(hits.size)), style = Tg.type.bodySm, color = Tg.colors.textSecondary)
        LazyColumn(Modifier.fillMaxSize()) {
            items(hits, key = { it.node.id }) { h ->
                FileRow(ctx, h.node, subtitle = "/" + h.path.substringBeforeLast('/', "") + ", " + h.node.facts(), onClick = {
                    if (h.node.folder) { onDone(); ctx.openFolder(h.node.id) } else ctx.open(h.node) { ctx.preview(it, hits.map { h -> h.node }.filter { n -> n.kind() == FileKind.Image }) }
                })
            }
        }
    }
}

@Composable
fun SettingsDivider() = HorizontalDivider(color = Tg.colors.borderSeparator, modifier = Modifier.padding(vertical = Tg.space.spaceStackMd))

@Composable
fun Gap() = Spacer(Modifier.height(Tg.space.spaceStackMd))

/** Where an item lives, for subtitles: "Drive" at the top level, otherwise "/Films/Shows". */
@Composable
fun folderLabel(state: DriveState, parent: String?): String =
    if (parent == null || parent == DriveState.ROOT) stringResource(Res.string.nav_drive) else "/" + state.path(parent)

package com.teragram.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.CircleArrowDown
import com.composables.icons.lucide.CloudOff
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.composables.icons.lucide.ExternalLink
import com.composables.icons.lucide.FolderInput
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.Trash2
import com.teragram.core.drive.DriveState
import com.teragram.core.drive.Node
import com.teragram.core.drive.Op
import com.teragram.core.media.FileKind
import com.teragram.core.media.formatBytes
import com.teragram.core.media.formatDuration
import com.teragram.ui.components.MiddleText
import com.teragram.ui.app.NodeThumbnail
import com.teragram.ui.app.ScreenContext
import com.teragram.ui.components.FileGlyph
import com.teragram.ui.components.ProgressLine
import com.teragram.ui.components.TgButton
import com.teragram.ui.components.TgIconButton
import com.teragram.ui.components.label
import com.teragram.ui.components.FolderIcon
import com.teragram.ui.theme.Tg
import com.teragram.ui.app.formatCount
import com.teragram.ui.res.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.launch

/**
 * The right-hand panel on wide windows (D-022, the owner's reference): the item that was last
 * opened, or this folder at a glance when nothing is. Every action here is also in the row menu,
 * so phones lose nothing.
 */
@Composable
fun DetailPane(
    ctx: ScreenContext,
    state: DriveState,
    folderId: String,
    node: Node?,
    onRename: (Node) -> Unit,
    onMove: (Node) -> Unit,
    onPreview: (Node) -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Tg.space.spaceInsetXl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (node == null) FolderSummary(ctx, state, folderId)
        else ItemDetail(ctx, state, node, onRename, onMove, onPreview)
    }
}

@Composable
private fun FolderSummary(ctx: ScreenContext, state: DriveState, folderId: String) {
    val items = state.children(folderId).filter { it.trashedAt == null }
    // Everything under this folder, subfolders included, so the totals say what it really holds.
    val files = ArrayList<Node>()
    val queue = ArrayDeque(items)
    var guard = 0
    while (queue.isNotEmpty() && guard++ < 200_000) {
        val n = queue.removeFirst()
        if (n.folder) queue.addAll(state.children(n.id).filter { it.trashedAt == null }) else files.add(n)
    }
    Spacer(Modifier.height(Tg.space.spaceStackXl))
    FolderIcon(state[folderId]?.takeIf { folderId != DriveState.ROOT }, state[folderId]?.vault != null, Modifier.size(width = Tg.space.space96, height = Tg.space.space80))
    Spacer(Modifier.height(Tg.space.spaceStackLg))
    Text(
        if (folderId == DriveState.ROOT) stringResource(Res.string.nav_drive) else state[folderId]?.name.orEmpty(),
        style = Tg.type.titleLg, color = Tg.colors.textPrimary, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
    )
    if (state[folderId]?.vault != null) {
        val open by ctx.drive.unlockedVaults.collectAsState()
        Text(stringResource(if (folderId in open) Res.string.vault_status_unlocked else Res.string.vault_status_locked), style = Tg.type.labelLg, color = Tg.colors.textSecondary)
        if (folderId !in open) return
    }
    Text(
        (if (files.isEmpty()) stringResource(Res.string.details_no_files) else pluralStringResource(Res.plurals.count_files, files.size, formatCount(files.size))) +
            if (files.isNotEmpty()) ", ${formatBytes(files.sumOf { it.size })}" else "",
        style = Tg.type.bodyMd.copy(fontFeatureSettings = "tnum"), color = Tg.colors.textSecondary,
    )
    // Where the space goes, by kind, largest first.
    val byKind = files.groupBy { it.kind() }.mapValues { (_, v) -> v.sumOf { it.size } }.entries.sortedByDescending { it.value }
    if (byKind.isNotEmpty()) {
        Spacer(Modifier.height(Tg.space.spaceStackXl))
        val total = byKind.sumOf { it.value }.coerceAtLeast(1)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(Tg.space.radiusContainer - Tg.space.spaceInsetSm)).background(Tg.colors.surfaceSunken).padding(Tg.space.spaceInsetLg),
            verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackMd),
        ) {
            Text(stringResource(Res.string.details_by_type), style = Tg.type.titleSm, color = Tg.colors.textPrimary)
            byKind.forEach { (kind, bytes) ->
                Column(verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackXs)) {
                    Row {
                        Text(kind.label(), style = Tg.type.labelLg, color = Tg.colors.textPrimary, modifier = Modifier.weight(1f))
                        Text(formatBytes(bytes), style = Tg.type.labelLg.copy(fontFeatureSettings = "tnum"), color = Tg.colors.textSecondary)
                    }
                    ProgressLine(bytes.toFloat() / total)
                }
            }
        }
    }
}

@Composable
private fun ItemDetail(
    ctx: ScreenContext,
    state: DriveState,
    node: Node,
    onRename: (Node) -> Unit,
    onMove: (Node) -> Unit,
    onPreview: (Node) -> Unit,
) {
    val kind = node.kind()
    if (kind == FileKind.Image || kind == FileKind.Video) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(Tg.space.radiusContainer - Tg.space.spaceInsetSm)).background(Tg.colors.surfaceSunken), contentAlignment = Alignment.Center) {
            NodeThumbnail(ctx.drive, node, Modifier.fillMaxSize()) { FileGlyph(kind, Tg.space.space64) }
        }
    } else {
        Spacer(Modifier.height(Tg.space.spaceStackXl))
        if (kind == FileKind.Folder) FolderIcon(node, node.vault != null, Modifier.size(width = Tg.space.space96, height = Tg.space.space80))
        else FileGlyph(kind, Tg.space.space96, vault = node.vault != null)
    }
    Spacer(Modifier.height(Tg.space.spaceStackLg))
    MiddleText(node.name, style = Tg.type.titleLg, color = Tg.colors.textPrimary, textAlign = TextAlign.Center, maxLines = 3)
    Text(node.facts(), style = Tg.type.bodyMd.copy(fontFeatureSettings = "tnum"), color = Tg.colors.textSecondary, textAlign = TextAlign.Center)
    if (kind == FileKind.Video && node.durationMs > 0 && node.positionMs > 0) {
        Spacer(Modifier.height(Tg.space.spaceStackMd))
        ProgressLine(node.positionMs.toFloat() / node.durationMs)
        Spacer(Modifier.height(Tg.space.spaceStackXs))
        Text(
            stringResource(Res.string.details_position, formatDuration((node.positionMs / 1000).toInt()), formatDuration((node.durationMs / 1000).toInt())),
            style = Tg.type.bodySm.copy(fontFeatureSettings = "tnum"), color = Tg.colors.textSecondary,
        )
    }
    Spacer(Modifier.height(Tg.space.spaceStackLg))
    // The main action is a full-width pill; the rest are icon buttons beneath it, so all of them fit.
    val main = Modifier.fillMaxWidth()
    when (kind) {
        FileKind.Video, FileKind.Audio -> TgButton(stringResource(if (node.positionMs > 0) Res.string.file_resume else Res.string.file_play), { ctx.platform.play(node) }, main, icon = Lucide.Play)
        FileKind.Folder -> TgButton(stringResource(Res.string.file_open), { ctx.openFolder(node.id) }, main, icon = Lucide.ExternalLink)
        else -> TgButton(stringResource(Res.string.file_open), { ctx.open(node, onPreview) }, main, icon = Lucide.ExternalLink)
    }
    Spacer(Modifier.height(Tg.space.spaceStackSm))
    Row(horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineXs), verticalAlignment = Alignment.CenterVertically) {
        if (!node.folder) TgIconButton(Lucide.Download, stringResource(Res.string.common_download), { ctx.scope.launch { ctx.transfers.download(node); ctx.say(Res.string.file_downloading, node.name) } })
        TgIconButton(Lucide.Star, stringResource(if (node.starred) Res.string.file_remove_star else Res.string.file_star), { ctx.scope.launch { ctx.drive.submit(Op.Star(node.id, !node.starred)) } },
            tint = if (node.starred) Tg.colors.iconAccent else Tg.colors.iconSubtle)
        val pins by ctx.drive.pins.collectAsState()
        val pinned = node.id in pins
        TgIconButton(if (pinned) Lucide.CloudOff else Lucide.CircleArrowDown, stringResource(if (pinned) Res.string.file_dont_keep_offline else Res.string.file_keep_offline), { ctx.drive.setPinned(node.id, !pinned) },
            tint = if (pinned) Tg.colors.iconAccent else Tg.colors.iconSubtle)
        TgIconButton(Lucide.Pencil, stringResource(Res.string.file_rename), { onRename(node) })
        TgIconButton(Lucide.FolderInput, stringResource(Res.string.file_move), { onMove(node) })
        TgIconButton(Lucide.Trash2, stringResource(Res.string.file_move_to_trash), { ctx.trash(listOf(node)) })
    }
    Spacer(Modifier.height(Tg.space.spaceStackXl))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Tg.space.radiusContainer - Tg.space.spaceInsetSm)).background(Tg.colors.surfaceSunken).padding(Tg.space.spaceInsetLg),
        verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackMd)) {
        Fact(stringResource(Res.string.details_type), kind.label())
        if (!node.folder) Fact(stringResource(Res.string.details_size), formatBytes(node.size))
        Fact(stringResource(Res.string.details_location), "/" + state.path(node.parent ?: DriveState.ROOT))
        if (!node.folder) Fact(
            stringResource(Res.string.details_stored_as),
            if (node.parts.size > 1) pluralStringResource(Res.plurals.details_parts, node.parts.size, formatCount(node.parts.size)) else stringResource(Res.string.details_one_message),
        )
        if (node.linked) Fact(stringResource(Res.string.details_origin), stringResource(Res.string.details_origin_chat))
        if (node.encrypted) Fact(stringResource(Res.string.details_encryption), stringResource(Res.string.details_encrypted_file))
        if (node.vault != null) Fact(stringResource(Res.string.details_encryption), stringResource(Res.string.details_encrypted_vault))
        val pinsNow by ctx.drive.pins.collectAsState()
        val offlineNow by ctx.drive.offline.collectAsState()
        Fact(stringResource(Res.string.details_on_device), when (offlineStatus(state, node, pinsNow, offlineNow)) {
            OfflineStatus.Available -> stringResource(if (node.folder) Res.string.file_kept_offline else Res.string.file_available_offline)
            OfflineStatus.Saving -> stringResource(Res.string.file_saving_offline)
            OfflineStatus.None -> stringResource(Res.string.details_streams)
        })
        if (node.sha256.isNotEmpty()) Fact(stringResource(Res.string.details_sha256), node.sha256.take(16) + "…")
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(label, style = Tg.type.labelLg, color = Tg.colors.textSecondary, modifier = Modifier.weight(1f))
        MiddleText(value, style = Tg.type.labelLg.copy(fontFeatureSettings = "tnum"), color = Tg.colors.textPrimary, textAlign = TextAlign.End,
            maxLines = 2, modifier = Modifier.weight(2f))
    }
}

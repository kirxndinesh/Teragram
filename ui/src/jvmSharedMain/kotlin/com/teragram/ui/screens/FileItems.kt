package com.teragram.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.material3.ripple
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.CircleArrowDown
import com.composables.icons.lucide.CircleDashed
import com.composables.icons.lucide.CloudOff
import com.composables.icons.lucide.FolderLock
import androidx.compose.runtime.collectAsState
import com.composables.icons.lucide.CornerLeftUp
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Ellipsis
import com.composables.icons.lucide.Folder
import com.composables.icons.lucide.FolderInput
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Link
import com.composables.icons.lucide.Eye
import com.composables.icons.lucide.Clapperboard
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.Trash2
import com.teragram.core.drive.DriveState
import com.teragram.core.drive.Node
import com.teragram.core.drive.Op
import com.teragram.core.media.FileKind
import com.teragram.core.media.FileKinds
import com.teragram.core.media.formatBytes
import com.teragram.core.transfer.TransferStatus
import com.teragram.ui.components.MiddleText
import com.teragram.ui.app.NodeThumbnail
import com.teragram.ui.app.ScreenContext
import com.teragram.ui.components.FileGlyph
import com.teragram.ui.components.TgDialog
import com.teragram.ui.components.TgIconButton
import com.teragram.ui.components.TgTextField
import com.teragram.ui.components.label
import com.teragram.ui.components.icon
import com.teragram.ui.components.FolderIcon
import com.teragram.ui.theme.Tg
import com.teragram.ui.app.formatCount
import com.teragram.ui.res.*
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

fun Node.kind(): FileKind = FileKinds.of(name, mime, folder)

private val dateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withZone(ZoneId.systemDefault())
fun formatDate(ms: Long): String = if (ms <= 0) "" else dateFormat.format(Instant.ofEpochMilli(ms))

private val timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withZone(ZoneId.systemDefault())
private val dayFormat = DateTimeFormatter.ofPattern("MMM d").withZone(ZoneId.systemDefault())
private const val MINUTE_MS = 60_000L
private const val HOUR_MS = 60 * MINUTE_MS

/**
 * Space's dates (`when()` in its ui.js, D-038): "Just now", "12 min. ago", "Today, 9:41",
 * "Yesterday, 18:02", then the day, with the year only when it isn't this year.
 */
@Composable
fun relativeWhen(ms: Long): String {
    if (ms <= 0) return ""
    val now = System.currentTimeMillis()
    val diff = now - ms
    val zone = ZoneId.systemDefault()
    val day = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    return when {
        diff in 0 until MINUTE_MS -> stringResource(Res.string.when_just_now)
        diff in 0 until HOUR_MS -> (diff / MINUTE_MS).toInt().let { m -> pluralStringResource(Res.plurals.when_minutes_ago, m, m) }
        day == today -> stringResource(Res.string.when_today, timeFormat.format(Instant.ofEpochMilli(ms)))
        day == today.minusDays(1) -> stringResource(Res.string.when_yesterday, timeFormat.format(Instant.ofEpochMilli(ms)))
        day.year == today.year -> dayFormat.format(Instant.ofEpochMilli(ms))
        else -> formatDate(ms)
    }
}

/** "1.4 GB, 12 Mar 2026" */
@Composable
fun Node.facts(): String = listOfNotNull(
    if (folder) null else formatBytes(size),
    formatDate(addedAt).ifEmpty { null },
    if (linked) stringResource(Res.string.file_linked) else null,
    if (folder && chat != 0L) stringResource(Res.string.channel_folder_fact) else null,
).joinToString(", ")

/**
 * What happens when a file is opened: folders open, videos and audio play, photos, small text
 * files and PDFs preview in the app ([onPreview]), anything else downloads and opens in the system app.
 */
fun ScreenContext.open(node: Node, onPreview: (Node) -> Unit) {
    when (node.kind()) {
        FileKind.Folder -> openFolder(node.id)
        FileKind.Video, FileKind.Audio -> platform.play(node)
        FileKind.Image -> onPreview(node)
        FileKind.Text -> if (node.size <= TEXT_PREVIEW_LIMIT && node.parts.size == 1) onPreview(node) else downloadAndOpen(node)
        // Vault PDFs aren't previewed: the PDF readers need a file, and a Vault never writes plaintext to one.
        FileKind.Pdf -> if (!node.encrypted && node.size <= PDF_PREVIEW_LIMIT && node.parts.size == 1) onPreview(node) else downloadAndOpen(node)
        else -> downloadAndOpen(node)
    }
}

const val TEXT_PREVIEW_LIMIT = 2L * 1024 * 1024

/** Downloads [node] and opens it with the system app when done (PRV-3). */
fun ScreenContext.downloadAndOpen(node: Node) {
    scope.launch {
        transfers.download(node)
        // A Vault file opened in another app needs a decrypted copy on disk: say so plainly (VAULT_FORMAT.md §7).
        say(if (node.encrypted) Res.string.file_decrypting_to_open else Res.string.file_downloading_to_open, node.name)
        val done = transfers.items.first { list ->
            list.lastOrNull { it.nodeId == node.id }?.status.let { it == TransferStatus.Done || it == TransferStatus.Failed || it == TransferStatus.Cancelled }
        }.lastOrNull { it.nodeId == node.id }
        if (done?.status == TransferStatus.Done) platform.openDownloaded(done.deliveredTo)
        else if (done?.status == TransferStatus.Failed) say(Res.string.file_download_failed, node.name, done.error ?: getString(Res.string.file_unknown_error))
    }
}

fun ScreenContext.trash(nodes: List<Node>) {
    scope.launch {
        val at = System.currentTimeMillis()
        nodes.forEach { drive.submit(Op.Trash(it.id, at)) }
        val undo: suspend () -> Unit = { nodes.forEach { drive.submit(Op.Restore(it.id)) } }
        if (nodes.size == 1) say(Res.string.file_trashed_one, nodes[0].name, undo = undo)
        else sayPlural(Res.plurals.file_trashed_count, nodes.size, formatCount(nodes.size), undo = undo)
    }
}

/** One file or folder as a list row (DRV-2). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileRow(
    ctx: ScreenContext,
    node: Node,
    subtitle: String = node.facts(),
    selected: Boolean = false,
    selecting: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onToggleSelect: () -> Unit = {},
    menu: (@Composable (dismiss: () -> Unit) -> Unit)? = null,
) {
    val kind = node.kind()
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier.fillMaxWidth().heightIn(min = Tg.space.sizeRowTwoLine).clip(RoundedCornerShape(Tg.space.radiusNested))
            .background(if (selected) Tg.colors.bgAccentSubtlePressed else if (hovered) Tg.colors.bgNeutralSubtle else Color.Transparent)
            .combinedClickable(interactionSource = interaction, indication = ripple(), role = Role.Button, onClick = { if (selecting) onToggleSelect() else onClick() }, onLongClick = onLongClick)
            .padding(horizontal = Tg.space.spaceInsetSm, vertical = Tg.space.spaceInsetXs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selecting) {
            Checkbox(selected, { onToggleSelect() }, colors = CheckboxDefaults.colors(checkedColor = Tg.colors.bgActionPrimary))
        }
        Box(Modifier.size(Tg.space.sizeControlLg).clip(CircleShape)) {
            // The row's round 40 dp picture is too small for a readable type tag; tiles carry it (D-064).
            if (com.teragram.core.media.FileKinds.thumbnailable(node.name, node.mime)) {
                NodeThumbnail(ctx.drive, node, Modifier.fillMaxSize(), maxDimension = 160) { RowGlyph(node, kind, selected) }
            } else RowGlyph(node, kind, selected)
        }
        Spacer(Modifier.width(Tg.space.spaceInlineMd))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MiddleText(node.name, style = Tg.type.titleSm, color = Tg.colors.textPrimary, modifier = Modifier.weight(1f, fill = false))
                if (node.starred) Icon(Lucide.Star, stringResource(Res.string.file_starred), tint = Tg.colors.iconAccent, modifier = Modifier.padding(start = Tg.space.space4).size(Tg.space.sizeIconSm))
                OfflineMark(ctx, node)
            }
            if (subtitle.isNotEmpty()) Text(subtitle, style = Tg.type.bodySm.copy(fontFeatureSettings = "tnum"), color = Tg.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (menu != null && !selecting) {
            var open by remember { mutableStateOf(false) }
            Box {
                TgIconButton(Lucide.Ellipsis, stringResource(Res.string.file_more_actions, node.name), { open = true })
                com.teragram.ui.app.SpaceMenu(open, { open = false }) { menu { open = false } }
            }
        } else if (node.folder && !selecting) {
            Icon(Lucide.ChevronRight, null, tint = Tg.colors.iconSubtle, modifier = Modifier.size(Tg.space.sizeIconMd))
        }
    }
}

/** One file or folder as a grid tile (DRV-2). */
@Composable
fun FileTile(ctx: ScreenContext, node: Node, selected: Boolean, onClick: () -> Unit) {
    val kind = node.kind()
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Column(
        Modifier.clip(RoundedCornerShape(Tg.space.radiusContainer))
            .background(if (selected) Tg.colors.bgAccentSubtlePressed else if (hovered) Tg.colors.bgNeutralSubtle else Color.Transparent)
            .clickable(interactionSource = interaction, indication = ripple(), role = Role.Button, onClick = onClick).padding(Tg.space.spaceInsetSm),
        verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(Tg.space.radiusContainer - Tg.space.spaceInsetSm)).background(Tg.colors.surfaceSunken), contentAlignment = Alignment.Center) {
            if (com.teragram.core.media.FileKinds.thumbnailable(node.name, node.mime)) {
                NodeThumbnail(ctx.drive, node, Modifier.fillMaxSize()) { FileGlyph(kind, Tg.space.sizeControlLg) }
                TypeTag(node, Modifier.align(Alignment.BottomStart).padding(Tg.space.space8))
            } else if (kind == FileKind.Folder) FolderIcon(node, node.vault != null, Modifier.size(width = Tg.space.space64, height = Tg.space.space48))
            else FileGlyph(kind, Tg.space.sizeControlLg, vault = node.vault != null)
        }
        Text(remember(node.name) { com.teragram.core.media.NameBreaks.wrappable(node.name) }, style = Tg.type.titleSm, color = Tg.colors.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(node.facts(), style = Tg.type.bodySm, color = Tg.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * The file's type in a corner of its picture ("PSD", "HEIC"), for formats whose picture alone
 * doesn't say what the file is (D-064). The same coloured badge the file's icon carries (owner, 2026-12-16).
 */
@Composable
fun TypeTag(node: Node, modifier: Modifier = Modifier) {
    if (com.teragram.core.media.FileKinds.typeTag(node.name) == null) return
    com.teragram.ui.components.ExtensionBadge(
        com.teragram.ui.components.extensionLabel(node.name), com.teragram.ui.components.fileTone(node.kind(), node.name), modifier,
    )
}

/** A menu row in Space's style (D-038). */
@Composable
fun MenuItem(text: String, icon: ImageVector, danger: Boolean = false, onClick: () -> Unit) =
    com.teragram.ui.app.SpaceMenuItem(text, icon, danger = danger, onClick = onClick)

/** The actions every Drive item offers (DRV-1, DRV-3, DRV-6), in Space's order. */
@Composable
fun NodeMenu(
    ctx: ScreenContext,
    node: Node,
    dismiss: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onDetails: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onPhoto: (Node) -> Unit,
) {
    val kind = node.kind()
    when (kind) {
        FileKind.Video, FileKind.Audio -> MenuItem(stringResource(Res.string.file_play), Lucide.Play) { dismiss(); ctx.platform.play(node) }
        FileKind.Folder -> MenuItem(stringResource(Res.string.file_open), Lucide.Folder) { dismiss(); ctx.openFolder(node.id) }
        else -> MenuItem(stringResource(Res.string.file_open), Lucide.Eye) { dismiss(); ctx.open(node, onPhoto) }
    }
    if (!node.folder) MenuItem(stringResource(Res.string.common_download), Lucide.Download) {
        dismiss()
        ctx.scope.launch { ctx.transfers.download(node); ctx.say(Res.string.file_downloading, node.name) }
    }
    com.teragram.ui.app.SpaceMenuSeparator()
    MenuItem(stringResource(Res.string.file_rename), Lucide.Pencil) { dismiss(); onRename() }
    MenuItem(stringResource(Res.string.file_move_to), Lucide.FolderInput) { dismiss(); onMove() }
    MenuItem(stringResource(if (node.starred) Res.string.file_remove_star else Res.string.file_star), Lucide.Star) {
        dismiss(); ctx.scope.launch { ctx.drive.submit(Op.Star(node.id, !node.starred)) }
    }
    val pins by ctx.drive.pins.collectAsState()
    if (node.id in pins) MenuItem(stringResource(Res.string.file_dont_keep_offline), Lucide.CloudOff) { dismiss(); ctx.drive.setPinned(node.id, false) }
    else MenuItem(stringResource(Res.string.file_keep_offline), Lucide.CircleArrowDown) {
        dismiss(); ctx.drive.setPinned(node.id, true)
        ctx.say(if (node.folder) Res.string.file_keeping_folder else Res.string.file_saving_file, node.name)
    }
    MenuItem(stringResource(Res.string.files_get_info), Lucide.Info) { dismiss(); onDetails() }
    // Any folder outside a Vault can feed the Media library (D-040).
    if (node.folder && node.id != com.teragram.core.drive.DriveState.ROOT && node.vault == null && ctx.drive.state.value.vaultOf(node.id) == null) {
        MenuItem(stringResource(if (node.library) Res.string.media_hide else Res.string.media_show), Lucide.Clapperboard) {
            dismiss()
            ctx.scope.launch {
                if (ctx.drive.submit(Op.Library(node.id, !node.library)) || ctx.drive.state.value[node.id]?.library != node.library) {
                    ctx.say(if (node.library) Res.string.media_hidden_snack else Res.string.media_shown_snack, node.name)
                }
            }
        }
    }
    com.teragram.ui.app.SpaceMenuSeparator()
    MenuItem(stringResource(Res.string.file_move_to_trash), Lucide.Trash2, danger = true) { dismiss(); ctx.trash(listOf(node)) }
    if (node.folder && onDelete != null && !holdsVault(ctx.drive.state.value, node.id)) MenuItem(stringResource(Res.string.folder_delete), Lucide.Trash2, danger = true) { dismiss(); onDelete() }
}

/**
 * Whether [moving] may go into folder [at]: items stay on their side of a Vault's edge, a Vault never
 * goes inside another, nothing goes inside itself, and at least one item actually moves.
 */
fun canMoveInto(state: com.teragram.core.drive.DriveState, moving: List<Node>, at: String): Boolean =
    moving.isNotEmpty() && state[at]?.folder != false &&
        moving.all { n -> state.vaultOf(n.id).takeIf { it != n.id } == state.vaultOf(at) } &&
        moving.none { it.vault != null && state.vaultOf(at) != null } &&
        moving.none { state.isAncestorOrSelf(it.id, at) } && moving.any { it.parent != at }

/** A Vault keeps its own warnings in the Trash, so Delete folder isn't offered on one or on a folder holding one. */
fun holdsVault(state: com.teragram.core.drive.DriveState, folderId: String): Boolean =
    state.nodes.values.any { it.vault != null && state.isAncestorOrSelf(folderId, it.id) }

/**
 * Deleting a folder for good asks once (D-042): what leaves the Drive and that it can't be undone.
 * Files Teragram uploaded are deleted from Telegram; linked posts stay. A "[TG]" channel goes to the
 * Recycle Bin channel first, then is deleted.
 */
@Composable
fun DeleteFolderDialog(ctx: ScreenContext, folder: Node, onDone: (deleted: Boolean) -> Unit) {
    var busy by remember { mutableStateOf(false) }
    val state by ctx.drive.state.collectAsState()
    val inside = remember(state, folder.id) { state.nodes.values.count { it.id != folder.id && state.isAncestorOrSelf(folder.id, it.id) } }
    val channel = folder.chat != 0L && folder.post
    TgDialog(
        stringResource(Res.string.folder_delete_title, folder.name), { onDone(false) },
        stringResource(Res.string.folder_delete_confirm), {
            busy = true
            ctx.scope.launch {
                val ok = runCatching { ctx.drive.deleteForever(folder.id) }.getOrDefault(false)
                busy = false
                ctx.say(if (ok) Res.string.folder_deleted_snack else Res.string.folder_delete_failed, folder.name)
                onDone(ok)
            }
        },
        danger = true, confirmEnabled = !busy,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm)) {
            Text(
                if (inside == 0) stringResource(Res.string.folder_delete_body)
                else pluralStringResource(Res.plurals.folder_delete_body_count, inside, com.teragram.ui.app.formatCount(inside)),
                style = Tg.type.bodyMd, color = Tg.colors.textSecondary,
            )
            if (channel) Text(
                stringResource(Res.string.folder_delete_sure_channel, com.teragram.core.telegram.ChannelNames.title(folder.name)),
                style = Tg.type.bodyMd, color = Tg.colors.textSecondary,
            )
        }
    }
}

// ---- Dialogs ----

@Composable
fun NameDialog(title: String, initial: String, confirm: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    TgDialog(title, onDismiss, confirm, { if (name.isNotBlank()) onConfirm(name.trim()) }, confirmEnabled = name.isNotBlank()) {
        TgTextField(name, { name = it }, stringResource(Res.string.file_name_label), onDone = { if (name.isNotBlank()) onConfirm(name.trim()) })
    }
}

/** Pick a destination folder by walking the tree (DRV-1 move). */
@Composable
fun MoveDialog(state: DriveState, moving: List<Node>, onDismiss: () -> Unit, onMove: (String) -> Unit) {
    // Items stay on their side of a Vault's edge: moving in or out would mean re-encrypting or
    // revealing names (VAULT_FORMAT.md §5). A Vault folder itself can't go inside another Vault.
    val home = moving.firstOrNull()?.let { n -> state.vaultOf(n.id).takeIf { it != n.id } }
    var at by remember { mutableStateOf(home ?: DriveState.ROOT) }
    val blocked = moving.map { it.id }.toSet()
    val folders = state.children(at).filter { it.folder && it.trashedAt == null && it.id !in blocked }
    val sameSide = moving.all { n -> state.vaultOf(n.id).takeIf { it != n.id } == state.vaultOf(at) } && moving.none { it.vault != null && state.vaultOf(at) != null }
    TgDialog(
        title = if (moving.size == 1) stringResource(Res.string.move_title_one, moving[0].name) else pluralStringResource(Res.plurals.move_title_count, moving.size, formatCount(moving.size)),
        onDismiss = onDismiss, confirmText = stringResource(Res.string.move_here), onConfirm = { onMove(at) },
        confirmEnabled = sameSide && moving.none { state.isAncestorOrSelf(it.id, at) } && moving.any { it.parent != at },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackXs)) {
            MiddleText("/" + state.path(at), style = Tg.type.bodySm, color = Tg.colors.textSecondary)
            if (!sameSide) Text(
                stringResource(if (home != null) Res.string.move_within_vault_only else Res.string.move_not_into_vault),
                style = Tg.type.bodySm, color = Tg.colors.textWarning,
            )
            if (at != DriveState.ROOT) {
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) { at = state[at]?.parent ?: DriveState.ROOT }.padding(vertical = Tg.space.spaceInsetSm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.CornerLeftUp, null, tint = Tg.colors.iconAccent, modifier = Modifier.size(Tg.space.sizeIconSm))
                    Spacer(Modifier.width(Tg.space.spaceInlineSm))
                    Text(stringResource(Res.string.move_up_level), style = Tg.type.bodyMd, color = Tg.colors.textAccent)
                }
            }
            val openFolderLabel = stringResource(Res.string.move_open_folder)
            LazyColumn(Modifier.heightIn(max = Tg.space.space96 * 3)) {
                items(folders, key = { it.id }) { f ->
                    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = openFolderLabel) { at = f.id }.padding(vertical = Tg.space.spaceInsetSm), verticalAlignment = Alignment.CenterVertically) {
                        FileGlyph(FileKind.Folder, Tg.space.sizeControlSm, vault = f.vault != null)
                        Spacer(Modifier.width(Tg.space.spaceInlineSm))
                        Text(f.name, style = Tg.type.bodyMd, color = Tg.colors.textPrimary, modifier = Modifier.weight(1f))
                        Icon(Lucide.ChevronRight, null, tint = Tg.colors.iconSubtle, modifier = Modifier.size(Tg.space.sizeIconSm))
                    }
                }
            }
            if (folders.isEmpty()) Text(stringResource(Res.string.move_no_folders), style = Tg.type.bodySm, color = Tg.colors.textTertiary)
        }
    }
}

/** File details (DRV-7). */
@Composable
fun DetailsDialog(state: DriveState, node: Node, onDismiss: () -> Unit) {
    TgDialog(node.name, onDismiss, stringResource(Res.string.common_close), onDismiss, dismissText = null) {
        Column(verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm)) {
            Detail(stringResource(Res.string.details_type), node.kind().label())
            if (!node.folder) Detail(stringResource(Res.string.details_size), formatBytes(node.size))
            Detail(stringResource(Res.string.details_location), "/" + state.path(node.parent ?: DriveState.ROOT))
            if (node.addedAt > 0) Detail(stringResource(Res.string.details_added), formatDate(node.addedAt))
            if (!node.folder) Detail(
                stringResource(Res.string.details_stored_as),
                if (node.parts.size > 1) pluralStringResource(Res.plurals.details_parts_split, node.parts.size, formatCount(node.parts.size)) else stringResource(Res.string.details_one_message),
            )
            if (node.linked) Detail(stringResource(Res.string.details_origin), stringResource(Res.string.details_origin_saved_messages))
            if (node.sha256.isNotEmpty()) Detail(stringResource(Res.string.details_sha256), node.sha256)
            if (node.tags.isNotEmpty()) Detail(stringResource(Res.string.details_tags), node.tags.joinToString(", "))
        }
    }
}

@Composable
private fun Detail(label: String, value: String) {
    Column {
        Text(label, style = Tg.type.labelMd, color = Tg.colors.textSecondary)
        Text(value, style = Tg.type.bodyMd, color = Tg.colors.textPrimary)
    }
}

@Composable
fun LinkedHint() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Lucide.Link, null, tint = Tg.colors.iconSubtle, modifier = Modifier.size(Tg.space.sizeIconSm))
        Spacer(Modifier.width(Tg.space.space4))
        Text(stringResource(Res.string.file_linked_hint), style = Tg.type.bodySm, color = Tg.colors.textSecondary)
    }
}

/** On a selected row the icon circle turns white, so it stays visible on the selection fill. */
@Composable
private fun RowGlyph(node: Node, kind: FileKind, selected: Boolean) {
    val vault = node.vault != null
    // Folders are style 5's two-tone folder, the same one Home shows; files keep their round glyph.
    if (kind == FileKind.Folder) Box(Modifier.size(Tg.space.sizeControlLg), contentAlignment = Alignment.Center) {
        FolderIcon(node, vault, Modifier.size(width = Tg.space.space32 + Tg.space.space4, height = Tg.space.space32 - Tg.space.space4))
    } else if (selected) {
        Box(Modifier.size(Tg.space.sizeControlLg).clip(CircleShape).background(Tg.colors.surfaceRaised), contentAlignment = Alignment.Center) {
            Icon(if (vault) Lucide.FolderLock else kind.icon(), null, tint = Tg.colors.iconDefault, modifier = Modifier.size(Tg.space.sizeControlLg * 0.5f))
        }
    } else FileGlyph(kind, Tg.space.sizeControlLg, vault = vault)
}

/** Where a node stands on this device (OFF-2). */
enum class OfflineStatus { None, Saving, Available }

fun offlineStatus(state: com.teragram.core.drive.DriveState, node: Node, pins: Set<String>, offline: Set<String>): OfflineStatus {
    if (node.folder) return if (node.id in pins) OfflineStatus.Available else OfflineStatus.None
    if (node.id in offline) return OfflineStatus.Available
    var cur: Node? = node
    var guard = 0
    while (cur != null && guard++ < 64) {
        if (cur.id in pins) return OfflineStatus.Saving
        cur = cur.parent?.let { state[it] }
    }
    return OfflineStatus.None
}

/** A small mark after a name: kept on this device, or being saved there. */
@Composable
fun OfflineMark(ctx: ScreenContext, node: Node) {
    val pins by ctx.drive.pins.collectAsState()
    val offline by ctx.drive.offline.collectAsState()
    if (pins.isEmpty() && offline.isEmpty()) return
    val state by ctx.drive.state.collectAsState()
    when (offlineStatus(state, node, pins, offline)) {
        OfflineStatus.Available -> Icon(Lucide.CircleArrowDown, stringResource(if (node.folder) Res.string.file_kept_offline else Res.string.file_available_offline), tint = Tg.colors.iconSubtle, modifier = Modifier.padding(start = Tg.space.space4).size(Tg.space.sizeIconSm))
        OfflineStatus.Saving -> Icon(Lucide.CircleDashed, stringResource(Res.string.file_saving_offline), tint = Tg.colors.iconSubtle, modifier = Modifier.padding(start = Tg.space.space4).size(Tg.space.sizeIconSm))
        OfflineStatus.None -> {}
    }
}

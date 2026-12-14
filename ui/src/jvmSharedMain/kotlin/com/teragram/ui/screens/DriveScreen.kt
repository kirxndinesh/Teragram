package com.teragram.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.FolderLock
import com.composables.icons.lucide.KeyRound
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.FolderInput
import com.composables.icons.lucide.FolderPlus
import com.composables.icons.lucide.FolderUp
import com.composables.icons.lucide.LayoutGrid
import com.composables.icons.lucide.List
import com.composables.icons.lucide.ListChecks
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.Upload
import com.composables.icons.lucide.X
import com.teragram.core.drive.DriveState
import com.teragram.core.drive.Node
import com.teragram.core.drive.NodeIds
import com.teragram.core.drive.Op
import com.teragram.ui.app.ScreenContext
import com.teragram.ui.app.LocalWideLayout
import com.teragram.ui.components.FloatingPanel
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import com.teragram.ui.components.ButtonKind
import com.teragram.ui.components.EmptyState
import com.teragram.ui.components.TgButton
import com.teragram.ui.components.TgIconButton
import com.teragram.ui.theme.Tg
import com.teragram.ui.app.formatCount
import com.teragram.ui.res.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.launch

/** Drive (DRV-1…8): folders, list/grid, selection, rename, move, trash, upload. */
@Composable
fun DriveScreen(ctx: ScreenContext) {
    val state by ctx.drive.state.collectAsState()
    val settings by ctx.app.settings.collectAsState()
    var folderId by ctx.folder
    if (state[folderId] == null || state.isTrashed(folderId)) folderId = DriveState.ROOT
    val children = state.children(folderId).filter { it.trashedAt == null }
    // Counted once per Drive change, not once per row (large libraries: impeccable audit).
    val childCounts = remember(state) { state.nodes.values.filter { it.trashedAt == null }.groupingBy { it.parent }.eachCount() }
    // Vault (VLT-1, VLT-5): which Vault this folder is in, and whether its key is in memory.
    val unlockedVaults by ctx.drive.unlockedVaults.collectAsState()
    val vaultId = state.vaultOf(folderId)
    val vaultLocked = vaultId != null && vaultId !in unlockedVaults
    var creatingVault by remember { mutableStateOf(false) }
    var changingPassphrase by remember { mutableStateOf(false) }

    var selecting by remember { mutableStateOf(false) }
    var selected by remember(folderId) { mutableStateOf(setOf<String>()) }
    var naming by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Node?>(null) }
    var moving by remember { mutableStateOf<List<Node>?>(null) }
    var details by remember { mutableStateOf<Node?>(null) }
    var photo by remember { mutableStateOf<Node?>(null) }
    // The item shown in the detail pane on wide windows: the last one opened in this folder.
    var focusedId by remember(folderId) { mutableStateOf(ctx.initialFocus?.takeIf { state[it]?.parent == folderId }) }
    val wide = LocalWideLayout.current
    fun openNode(n: Node) { if (vaultId != null) ctx.drive.touchVault(); focusedId = n.id; ctx.open(n) { photo = it } }
    val grid = settings.driveLayout == "grid"
    val newFolderAsk by ctx.newFolderRequests
    var seenNewFolderAsk by remember { mutableStateOf(newFolderAsk) }
    androidx.compose.runtime.LaunchedEffect(newFolderAsk) { if (newFolderAsk != seenNewFolderAsk) { seenNewFolderAsk = newFolderAsk; naming = true } }

    fun toggle(id: String) { selected = if (id in selected) selected - id else selected + id }
    fun upload() = ctx.platform.pickFiles { files, deleteAfter ->
        ctx.scope.launch { ctx.transfers.upload(files, folderId, deleteAfter); ctx.sayUploading(files) }
    }

    val list: @Composable () -> Unit = { Column(Modifier.fillMaxSize().padding(horizontal = Tg.space.spaceInsetXl)) {
        Breadcrumbs(state, folderId) { folderId = it; selecting = false }
        Row(Modifier.fillMaxWidth().padding(vertical = Tg.space.spaceStackSm), verticalAlignment = Alignment.CenterVertically) {
            if (selecting) {
                Text(pluralStringResource(Res.plurals.drive_selected, selected.size, formatCount(selected.size)), style = Tg.type.titleMd, color = Tg.colors.textPrimary, modifier = Modifier.weight(1f))
                val picked = children.filter { it.id in selected }
                TgIconButton(Lucide.Download, stringResource(Res.string.drive_download_selected), { picked.filter { !it.folder }.forEach { ctx.scope.launch { ctx.transfers.download(it) } }; selecting = false }, enabled = picked.any { !it.folder })
                TgIconButton(Lucide.FolderInput, stringResource(Res.string.drive_move_selected), { moving = picked }, enabled = picked.isNotEmpty())
                TgIconButton(Lucide.Trash2, stringResource(Res.string.drive_trash_selected), { ctx.trash(picked); selecting = false; selected = emptySet() }, enabled = picked.isNotEmpty())
                TgIconButton(Lucide.X, stringResource(Res.string.drive_stop_selecting), { selecting = false; selected = emptySet() })
            } else if (vaultLocked) {
                Spacer(Modifier.weight(1f))
            } else {
                // Wraps instead of cutting a label when text is large (WCAG 1.4.4).
                FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm), verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm)) {
                    TgButton(stringResource(Res.string.common_upload), ::upload, icon = Lucide.Upload)
                    ctx.platform.pickFolder?.let { pick ->
                        TgButton(stringResource(Res.string.drive_upload_folder), {
                            pick { dir -> ctx.scope.launch { ctx.transfers.upload(listOf(dir), folderId); ctx.say(Res.string.drive_uploading_folder, dir.name) } }
                        }, kind = ButtonKind.Secondary, icon = Lucide.FolderUp)
                    }
                    TgButton(stringResource(Res.string.drive_new_folder), { naming = true }, kind = ButtonKind.Secondary, icon = Lucide.FolderPlus)
                    if (vaultId == null) TgButton(stringResource(Res.string.vault_new), { creatingVault = true }, kind = ButtonKind.Secondary, icon = Lucide.FolderLock)
                }
                if (vaultId != null) {
                    TgIconButton(Lucide.KeyRound, stringResource(Res.string.vault_change_passphrase_label), { changingPassphrase = true })
                    TgIconButton(Lucide.Lock, stringResource(Res.string.vault_lock), { ctx.drive.lockVault(vaultId); folderId = vaultId; ctx.say(Res.string.vault_locked_snack) })
                }
                TgIconButton(Lucide.ListChecks, stringResource(Res.string.drive_select), { selecting = true }, enabled = children.isNotEmpty())
                TgIconButton(
                    if (grid) Lucide.List else Lucide.LayoutGrid, if (grid) stringResource(Res.string.drive_show_list) else stringResource(Res.string.drive_show_grid),
                    { ctx.app.updateSettings { it.copy(driveLayout = if (grid) "list" else "grid") } },
                )
            }
        }

        if (vaultLocked && vaultId != null) {
            VaultUnlock(ctx, vaultId, state[vaultId]?.name ?: stringResource(Res.string.vault_this_vault))
        } else if (children.isEmpty() && vaultId != null) {
            EmptyState(
                Lucide.Lock,
                if (folderId == vaultId) stringResource(Res.string.vault_ready_title) else stringResource(Res.string.drive_folder_empty_title),
                stringResource(Res.string.vault_empty_body),
            ) { TgButton(stringResource(Res.string.drive_upload_files), ::upload, icon = Lucide.Upload) }
        } else if (children.isEmpty()) {
            EmptyState(
                Lucide.Upload,
                if (folderId == DriveState.ROOT) stringResource(Res.string.drive_empty_title) else stringResource(Res.string.drive_folder_empty_title),
                stringResource(Res.string.drive_empty_body),
            ) { TgButton(stringResource(Res.string.drive_upload_files), ::upload, icon = Lucide.Upload) }
        } else if (grid) {
            LazyVerticalGrid(
                GridCells.Adaptive(Tg.space.space96 * 2), Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = Tg.space.spaceSectionSm),
                horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineMd), verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackMd),
            ) {
                items(children, key = { it.id }) { n ->
                    FileTile(ctx, n, n.id in selected || (wide && n.id == focusedId)) { if (selecting) toggle(n.id) else openNode(n) }
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Tg.space.spaceSectionSm)) {
                items(children, key = { it.id }) { n ->
                    FileRow(
                        ctx, n,
                        subtitle = when {
                            n.vault != null && n.id !in unlockedVaults -> stringResource(Res.string.vault_status_locked)
                            n.folder -> (childCounts[n.id] ?: 0).let { c ->
                                val count = if (c == 0) stringResource(Res.string.count_empty) else pluralStringResource(Res.plurals.count_items, c, formatCount(c))
                                if (n.vault != null) stringResource(Res.string.vault_status_prefix, count) else count
                            }
                            else -> n.facts()
                        },
                        selected = n.id in selected || (wide && !selecting && n.id == focusedId), selecting = selecting,
                        onClick = { openNode(n) },
                        onLongClick = { selecting = true; toggle(n.id) },
                        onToggleSelect = { toggle(n.id) },
                    ) { dismiss -> NodeMenu(ctx, n, dismiss, { renaming = n }, { moving = listOf(n) }, { if (wide) focusedId = n.id else details = n }) { photo = it } }
                }
            }
        }
    } }

    if (wide) {
        Row(Modifier.fillMaxSize()) {
            FloatingPanel(Modifier.weight(1f).fillMaxHeight()) { Box(Modifier.padding(top = Tg.space.spaceInsetLg)) { list() } }
            Spacer(Modifier.width(Tg.space.spaceInsetLg))
            FloatingPanel(Modifier.width(Tg.space.space96 * 4).fillMaxHeight()) {
                DetailPane(
                    ctx, state, folderId, focusedId?.let { state[it] }?.takeIf { it.trashedAt == null && it.parent == folderId },
                    onRename = { renaming = it }, onMove = { moving = listOf(it) }, onPreview = { photo = it },
                )
            }
        }
    } else list()

    if (creatingVault) CreateVaultDialog(ctx, folderId) { id ->
        creatingVault = false
        if (id != null) { folderId = id; ctx.say(Res.string.vault_created_snack) }
    }
    if (changingPassphrase && vaultId != null) ChangePassphraseDialog(ctx, vaultId) { changingPassphrase = false }
    if (naming) NameDialog(stringResource(Res.string.drive_new_folder), "", stringResource(Res.string.drive_create), { naming = false }) { name ->
        naming = false
        ctx.scope.launch { ctx.drive.submit(Op.CreateFolder(NodeIds.new(), folderId, name)) }
    }
    renaming?.let { n ->
        NameDialog(stringResource(Res.string.file_rename), n.name, stringResource(Res.string.file_rename), { renaming = null }) { name ->
            renaming = null
            ctx.scope.launch { ctx.drive.submit(Op.Rename(n.id, name)) }
        }
    }
    moving?.let { nodes ->
        MoveDialog(state, nodes, { moving = null }) { target ->
            moving = null; selecting = false; selected = emptySet()
            ctx.scope.launch {
                nodes.forEach { ctx.drive.submit(Op.Move(it.id, target)) }
                if (nodes.size == 1) ctx.say(Res.string.move_done_one, nodes[0].name)
                else ctx.sayPlural(Res.plurals.move_done_count, nodes.size, formatCount(nodes.size))
            }
        }
    }
    details?.let { DetailsDialog(state, it) { details = null } }
    photo?.let { p ->
        val images = children.filter { it.kind() == com.teragram.core.media.FileKind.Image }
        Preview(ctx, p, images) { photo = null }
    }
}

@Composable
private fun Breadcrumbs(state: DriveState, folderId: String, onOpen: (String) -> Unit) {
    val chain = ArrayList<Node>()
    var cur = state[folderId]
    var guard = 0
    while (cur != null && cur.id != DriveState.ROOT && guard++ < 64) {
        chain.add(0, cur)
        cur = cur.parent?.let { state[it] }
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = Tg.space.spaceStackSm), verticalAlignment = Alignment.CenterVertically) {
        Crumb(stringResource(Res.string.nav_drive), chain.isEmpty()) { onOpen(DriveState.ROOT) }
        chain.forEachIndexed { i, n ->
            Text(" / ", style = Tg.type.headlineSm, color = Tg.colors.textTertiary)
            Crumb(n.name, i == chain.lastIndex) { onOpen(n.id) }
        }
    }
}

@Composable
private fun Crumb(name: String, current: Boolean, onClick: () -> Unit) {
    val goTo = stringResource(Res.string.drive_go_to, name)
    Text(
        name, style = Tg.type.headlineSm, color = if (current) Tg.colors.textPrimary else Tg.colors.textSecondary,
        maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = if (current) Modifier.semantics { heading() } else Modifier.clickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = goTo, onClick = onClick),
    )
}

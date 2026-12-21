package com.teragram.core.backup

import com.teragram.core.UserText
import com.teragram.core.drive.DriveService
import com.teragram.core.drive.DriveState
import com.teragram.core.drive.DriveStatus
import com.teragram.core.drive.NodeIds
import com.teragram.core.drive.Op
import com.teragram.core.store.JsonStore
import com.teragram.core.transfer.TransferQueue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption

/** One folder on this device backed up into a Drive folder (SYN-1). Kept per account, per device. */
@Serializable
data class BackupRule(
    val id: String,
    val localPath: String,
    val driveFolderId: String,
    val paused: Boolean = false,
    /** Why it stopped by itself (mass-delete guard, folder missing); empty when running normally. */
    val problem: String = "",
    /** The same, translatable (APP-6). Key [BackupService.GUARD_KEY] marks the mass-delete guard. */
    val problemText: com.teragram.core.UserText? = null,
    /** Lets one pass remove more than half the files, after the user confirmed it. */
    val allowMassRemovalOnce: Boolean = false,
    val files: Map<String, BackedUp> = emptyMap(),
    val folders: Map<String, String> = emptyMap(),
    val lastPassAt: Long = 0,
    val uploading: Int = 0,
)

/**
 * Desktop folder backup (SYN-1, SYN-3). Every minute it compares each folder with what it backed
 * up last, queues new and changed files, and moves the Drive copies of removed or replaced files
 * to the Trash. It polls rather than watching for events, so it catches up after sleep, after a
 * disk comes back, or after the app was closed. Nothing is ever deleted for good.
 */
class BackupService(
    private val drive: DriveService,
    private val transfers: TransferQueue,
    accountDir: File,
    private val scope: CoroutineScope,
) {
    private val store = JsonStore(File(accountDir, "backups.json"), ListSerializer(BackupRule.serializer())) { emptyList() }
    private val _rules = MutableStateFlow(store.read())
    val rules: StateFlow<List<BackupRule>> = _rules.asStateFlow()
    private val lock = Mutex()

    fun start() {
        scope.launch {
            while (true) {
                delay(5_000)
                if (drive.status.value == DriveStatus.Ready) runCatching { passAll() }
                delay(PASS_EVERY_MS)
            }
        }
    }

    /** Starts backing up [folder] into a new Drive folder under "Backups". Returns the rule. */
    suspend fun add(folder: File): BackupRule? {
        if (!folder.isDirectory) return null
        // The Drive's network drive, or any network drive: backing it up would copy the Drive into itself.
        if (runCatching { Files.getFileStore(folder.toPath()).type().lowercase() }.getOrNull() in NETWORK_FILE_SYSTEMS) return null
        val path = folder.canonicalPath
        if (_rules.value.any { it.localPath == path }) return null
        val parent = folderNamed(DriveState.ROOT, BACKUPS_FOLDER) ?: return null
        val target = NodeIds.new()
        if (!drive.submit(Op.CreateFolder(target, parent, folder.name.ifBlank { "Folder" }))) return null
        val rule = BackupRule(NodeIds.new(), path, target)
        edit { it + rule }
        scope.launch { runCatching { pass(rule.id) } }
        return rule
    }

    suspend fun setPaused(id: String, paused: Boolean) = edit { list -> list.map { if (it.id == id) it.copy(paused = paused, problem = if (paused) it.problem else "", problemText = if (paused) it.problemText else null) else it } }

    /** After the guard stopped a pass: go ahead with the removals once. */
    suspend fun allowRemovals(id: String) = edit { list -> list.map { if (it.id == id) it.copy(paused = false, problem = "", problemText = null, allowMassRemovalOnce = true) else it } }

    /** Stops backing up; files already in the Drive stay there. */
    suspend fun remove(id: String) = edit { list -> list.filter { it.id != id } }

    private suspend fun passAll() {
        for (r in _rules.value) if (!r.paused) pass(r.id)
    }

    private suspend fun pass(ruleId: String) = lock.withLock {
        val rule = _rules.value.firstOrNull { it.id == ruleId } ?: return@withLock
        val root = File(rule.localPath)
        val state = drive.state.value
        if (state[rule.driveFolderId] == null || state.isTrashed(rule.driveFolderId)) {
            update(ruleId) { it.copy(paused = true, problem = "The Drive folder for this backup was moved to the Trash. Restore it, or remove this backup.", problemText = UserText("core_backup_target_trashed", english = "The Drive folder for this backup was moved to the Trash. Restore it, or remove this backup.")) }
            return@withLock
        }
        // A missing folder (an unplugged disk) must never read as "everything was deleted".
        if (!root.isDirectory) {
            update(ruleId) { it.copy(problem = "Can't find ${root.path}. The backup continues when it's back.", problemText = UserText("core_backup_folder_missing", listOf(root.path), "Can't find ${root.path}. The backup continues when it's back.")) }
            return@withLock
        }
        val local = withContext(Dispatchers.IO) { scan(root) } ?: run {
            update(ruleId) { it.copy(problem = "This folder has more than ${formatLimit()} files; only smaller folders can be backed up for now.", problemText = UserText("core_backup_too_many", listOf(formatLimit()), "This folder has more than ${formatLimit()} files; only smaller folders can be backed up for now.")) }
            return@withLock
        }
        val live = state.nodes.values.filter { it.trashedAt == null && !state.isTrashed(it.id) }.map { it.id }.toSet()
        val inFlight = transfers.items.value.filter { it.active || it.status == com.teragram.core.transfer.TransferStatus.Paused }.map { it.sourcePath }.toSet()
        val plan = BackupPlan.diff(local.filter { File(root, it.path).absolutePath !in inFlight }, rule.files.filterKeys { File(root, it).absolutePath !in inFlight }, live)

        if (plan.guardTripped && !rule.allowMassRemovalOnce) {
            val total = rule.files.size
            val gone = rule.files.keys.count { k -> local.none { it.path == k } }
            update(ruleId) {
                it.copy(
                    paused = true,
                    problem = "Paused: $gone of $total files were removed from the folder. Check it, then resume to remove them from the Drive too.",
                    problemText = UserText(GUARD_KEY, listOf("$gone", "$total"), "Paused: $gone of $total files were removed from the folder. Check it, then resume to remove them from the Drive too."),
                )
            }
            com.teragram.core.log.AppLog.warn("backup", "mass-delete guard: $gone of $total gone, paused")
            return@withLock
        }
        // The user confirmed the mass removal: do what the guard held back, this once.
        val localPaths = local.map { it.path }.toSet()
        val removals = if (plan.guardTripped) rule.files.filter { (p, b) -> p !in localPaths && b.nodeId in live }.map { it.value.nodeId } else plan.removed

        var folders = rule.folders.filterValues { it in live }
        var files = rule.files
        for (dir in BackupPlan.folders(plan.upload.map { it.path })) {
            if (dir in folders) continue
            val parentId = dir.substringBeforeLast('/', "").let { if (it.isEmpty()) rule.driveFolderId else folders[it] } ?: rule.driveFolderId
            val id = NodeIds.new()
            if (drive.submit(Op.CreateFolder(id, parentId, dir.substringAfterLast('/')))) folders = folders + (dir to id)
        }
        val at = System.currentTimeMillis()
        for (e in plan.upload) {
            val parentId = e.path.substringBeforeLast('/', "").let { if (it.isEmpty()) rule.driveFolderId else folders[it] } ?: continue
            val t = transfers.uploadOne(File(root, e.path), parentId)
            files = files + (e.path to BackedUp(e.size, e.modified, t.nodeId))
            // The earlier version goes to the Trash, where it can be restored (RULES.md §2).
            plan.replaced[e.path]?.let { old -> drive.submit(Op.Trash(old, at)) }
        }
        val removedIds = removals.toSet()
        for (id in removedIds) drive.submit(Op.Trash(id, at))
        files = files.filterValues { it.nodeId !in removedIds }
        update(ruleId) {
            it.copy(files = files, folders = folders, problem = "", problemText = null, allowMassRemovalOnce = false, lastPassAt = System.currentTimeMillis(), uploading = plan.upload.size)
        }
        if (plan.upload.isNotEmpty() || removedIds.isNotEmpty()) {
            com.teragram.core.log.AppLog.info("backup", "pass: ${plan.upload.size} queued, ${plan.replaced.size} replaced, ${removedIds.size} to Trash, ${local.size} local files")
        }
    }

    /** Every file under [root] (no symlinks followed, clutter skipped), or null if there are too many. */
    private fun scan(root: File): List<LocalEntry>? {
        val out = ArrayList<LocalEntry>()
        val base = root.toPath()
        // Stay on the folder's own disk (like `find -xdev`): a drive mounted inside it is not part of
        // it — above all the Drive's own network drive (D-050), which would be uploaded into itself.
        val home = runCatching { Files.getFileStore(base) }.getOrNull()
        val stack = ArrayDeque(listOf(root))
        while (stack.isNotEmpty()) {
            val dir = stack.removeLast()
            val children = dir.listFiles() ?: continue
            for (f in children) {
                if (BackupPlan.ignored(f.name) || Files.isSymbolicLink(f.toPath())) continue
                if (Files.isDirectory(f.toPath(), LinkOption.NOFOLLOW_LINKS)) {
                    if (home == null || runCatching { Files.getFileStore(f.toPath()) }.getOrNull() == home) stack.add(f)
                }
                else if (f.isFile && f.length() > 0) {
                    out += LocalEntry(base.relativize(f.toPath()).joinToString("/"), f.length(), f.lastModified())
                    if (out.size > MAX_FILES) return null
                }
            }
        }
        return out
    }

    private suspend fun folderNamed(parent: String, name: String): String? {
        drive.state.value.children(parent).firstOrNull { it.folder && it.name == name && it.trashedAt == null && it.vault == null }?.let { return it.id }
        val id = NodeIds.new()
        return if (drive.submit(Op.CreateFolder(id, parent, name))) id else null
    }

    private suspend fun edit(change: (List<BackupRule>) -> List<BackupRule>) {
        val next = change(_rules.value)
        _rules.value = next
        withContext(Dispatchers.IO) { store.write(next) }
    }

    private suspend fun update(id: String, change: (BackupRule) -> BackupRule) = edit { list -> list.map { if (it.id == id) change(it) else it } }

    private fun formatLimit() = java.text.NumberFormat.getIntegerInstance().format(MAX_FILES)

    companion object {
        const val BACKUPS_FOLDER = "Backups"
        /** File-system types never backed up (D-050): network drives, the Teragram drive among them. */
        private val NETWORK_FILE_SYSTEMS = setOf("webdav", "smbfs", "nfs", "afpfs", "ftp")
        /** The problem key when the mass-delete guard paused a backup (SYN-3). */
        const val GUARD_KEY = "core_backup_guard"
        const val PASS_EVERY_MS = 60_000L
        const val MAX_FILES = 200_000
    }
}

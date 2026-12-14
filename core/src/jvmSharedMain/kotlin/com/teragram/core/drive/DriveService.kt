package com.teragram.core.drive

import com.teragram.core.app.ImportResult
import com.teragram.core.media.FileKinds
import com.teragram.core.store.JsonStore
import com.teragram.core.stream.ByteSource
import com.teragram.core.stream.DownloadOwners
import com.teragram.core.stream.PartedSource
import com.teragram.core.stream.TdFileStream
import com.teragram.core.telegram.DriveChannelKind
import com.teragram.core.telegram.DriveChannels
import com.teragram.core.telegram.MessageMedia
import com.teragram.core.telegram.TdIndexChannel
import com.teragram.core.telegram.TelegramFiles
import com.teragram.core.telegram.TelegramSession
import com.teragram.core.telegram.writeOwnerOnly
import dev.g000sha256.tdl.TdlResult
import dev.g000sha256.tdl.dto.MessageDocument
import dev.g000sha256.tdl.dto.SearchMessagesFilterAudio
import dev.g000sha256.tdl.dto.SearchMessagesFilterDocument
import dev.g000sha256.tdl.dto.SearchMessagesFilterPhoto
import dev.g000sha256.tdl.dto.SearchMessagesFilterVideo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import java.io.File
import java.io.IOException

/** Where the Drive lives in Telegram for this account. */
@Serializable
data class DriveLocation(val indexChatId: Long = 0, val storageChatId: Long = 0, val remoteSnapshotOpId: Long = 0, val opsSinceRemoteSnapshot: Int = 0)

/** Whether this account has a Drive yet (ONB-1). */
sealed interface DriveStatus {
    data object Unknown : DriveStatus
    data object Looking : DriveStatus
    /** No Teragram channels in this account yet: show the first-run setup. */
    data object NeedsSetup : DriveStatus
    data object Ready : DriveStatus
    data class Failed(val message: String) : DriveStatus
}

/**
 * The Drive for one signed-in account: channels, sync, local cache, snapshots, purges and
 * streaming access to file bytes (ARCHITECTURE.md §4–§6).
 */
class DriveService(
    private val session: TelegramSession,
    val files: TelegramFiles,
    private val accountDir: File,
    private val scope: CoroutineScope,
) : com.teragram.core.app.DriveApi {
    private val locationStore = JsonStore(File(accountDir, "drive-location.json"), DriveLocation.serializer()) { DriveLocation() }
    private val cacheStore = JsonStore(File(accountDir, "drive-cache.json"), DriveState.serializer()) { DriveState() }
    private val outboxStore = JsonStore(File(accountDir, "drive-outbox.json"), ListSerializer(Op.serializer())) { emptyList() }
    private val streamOwners = DownloadOwners()
    val offlineStore = com.teragram.core.offline.OfflineStore(accountDir)

    private var location = locationStore.read()
    private var sync: DriveSync? = null
    private val syncJobs = mutableListOf<kotlinx.coroutines.Job>()
    /** Confirmed ops since the last remote snapshot, before this sync started (persisted). */
    private var opsBase = location.opsSinceRemoteSnapshot

    private val _status = MutableStateFlow<DriveStatus>(DriveStatus.Unknown)
    override val status: StateFlow<DriveStatus> = _status.asStateFlow()

    /** The Drive as synced (confirmed + pending changes), Vault contents still sealed. Shows the local cache at once. */
    private val _plain = MutableStateFlow(outboxStore.read().fold(cacheStore.read()) { s, op -> s.applyLocal(op) })

    /** What the screens see: [_plain] plus the contents of every unlocked Vault, opened in memory. */
    private val _state = MutableStateFlow(_plain.value)
    override val state: StateFlow<DriveState> = _state.asStateFlow()

    // ---- Vault (VLT-1…5, docs/VAULT_FORMAT.md) ----

    private class VaultKeys(val master: ByteArray, val ops: ByteArray) {
        fun wipe() = com.teragram.core.vault.VaultCrypto.wipe(master, ops)
    }

    private val vaultKeys = java.util.concurrent.ConcurrentHashMap<String, VaultKeys>()
    /** Opened sealed ops by ciphertext, so a state change doesn't decrypt everything again. Cleared on lock. */
    private val openedOps = java.util.concurrent.ConcurrentHashMap<String, java.util.Optional<Op>>()
    private val _unlocked = MutableStateFlow<Set<String>>(emptySet())
    override val unlockedVaults: StateFlow<Set<String>> = _unlocked.asStateFlow()
    @Volatile private var lastVaultUse = 0L

    init {
        scope.launch {
            kotlinx.coroutines.flow.combine(_plain, _unlocked) { plain, open -> withVaults(plain, open) }.collect { _state.value = it }
        }
    }

    private fun withVaults(plain: DriveState, open: Set<String>): DriveState {
        // Nothing but opened sealed ops may put nodes inside a Vault (VAULT_FORMAT.md §5).
        var s = plain.withoutVaultContents()
        for (vaultId in open) {
            val keys = vaultKeys[vaultId] ?: continue
            // Each seal has a random nonce, so a repeated nonce is a replayed message: apply it once.
            // (Compare decoded nonces, not base64 text, which has more than one spelling.)
            val ops = plain.sealed.filter { it.vault == vaultId }.distinctBy { sealNonce(it.c) }.mapNotNull { e ->
                openedOps.getOrPut("$vaultId:${e.c}") {
                    java.util.Optional.ofNullable(com.teragram.core.vault.VaultCrypto.openOp(keys.ops, e.c, vaultId)?.let(Wire::opFromJson))
                }.orElse(null)
            }
            s = VaultMerge.merge(s, vaultId, ops)
        }
        return s
    }

    private fun sealNonce(c: String): String =
        runCatching { com.teragram.core.vault.VaultCrypto.unb64(c).copyOf(12).joinToString("") { "%02x".format(it) } }.getOrDefault(c)

    /** Turns the empty folder [folderId] into a Vault. Returns the recovery key to show once, or null. */
    override suspend fun createVault(folderId: String, passphrase: CharArray): String? = withContext(Dispatchers.Default) {
        val folder = _plain.value[folderId] ?: return@withContext null
        if (!folder.folder || folder.vault != null || _plain.value.vaultOf(folderId) != null || state.value.children(folderId).isNotEmpty()) return@withContext null
        val v = com.teragram.core.vault.VaultCrypto
        val master = v.randomKey()
        val recovery = v.randomKey()
        val params = v.newKdfParams()
        val passKey = v.passphraseKey(passphrase, params)
        val recKey = v.recoveryKey(recovery, folderId)
        val op = Op.VaultCreate(
            folderId, VaultKdf(params.memoryKib, params.passes, params.parallelism, params.salt),
            pass = v.wrapSlot(passKey, master, folderId, "pass"), recovery = v.wrapSlot(recKey, master, folderId, "recovery"),
            check = v.masterCheck(master, folderId),
        )
        v.wipe(passKey, recKey)
        if (!submit(op)) { v.wipe(master, recovery); return@withContext null }
        remember(folderId, master)
        v.formatRecovery(recovery).also { v.wipe(recovery) }
    }

    override suspend fun unlockVault(vaultId: String, passphrase: CharArray): Boolean = withContext(Dispatchers.Default) {
        val current = _plain.value[vaultId]?.vault ?: return@withContext false
        val v = com.teragram.core.vault.VaultCrypto
        // Newest slot first; an older one still opens if a newer one is bogus (VAULT_FORMAT.md §3).
        for (slots in listOf(current) + current.older) {
            val kek = runCatching {
                v.passphraseKey(passphrase, v.newKdfParams().copy(memoryKib = slots.kdf.memoryKib, passes = slots.kdf.passes, parallelism = slots.kdf.parallelism, salt = slots.kdf.salt))
            }.getOrNull() ?: continue
            val master = v.unwrapSlot(kek, slots.pass, vaultId, "pass")
            v.wipe(kek)
            // Only the master key the Vault was created with (its commitment) is accepted.
            if (master != null && v.checksOut(master, vaultId, current.check)) { remember(vaultId, master); return@withContext true }
            v.wipe(master)
        }
        false
    }

    override suspend fun unlockVaultWithRecovery(vaultId: String, recoveryText: String): Boolean = withContext(Dispatchers.Default) {
        val current = _plain.value[vaultId]?.vault ?: return@withContext false
        val v = com.teragram.core.vault.VaultCrypto
        val recovery = v.parseRecovery(recoveryText) ?: return@withContext false
        val kek = v.recoveryKey(recovery, vaultId)
        val master = (listOf(current) + current.older).firstNotNullOfOrNull { slots ->
            v.unwrapSlot(kek, slots.recovery, vaultId, "recovery")?.takeIf { v.checksOut(it, vaultId, current.check) }
        }
        v.wipe(recovery, kek)
        if (master == null) return@withContext false
        remember(vaultId, master)
        true
    }

    /** A new passphrase for an unlocked Vault (the recovery key stays the same). */
    override suspend fun changeVaultPassphrase(vaultId: String, passphrase: CharArray): Boolean = withContext(Dispatchers.Default) {
        val keys = vaultKeys[vaultId] ?: return@withContext false
        val slots = _plain.value[vaultId]?.vault ?: return@withContext false
        val v = com.teragram.core.vault.VaultCrypto
        val params = v.newKdfParams()
        val passKey = v.passphraseKey(passphrase, params)
        val op = Op.VaultCreate(vaultId, VaultKdf(params.memoryKib, params.passes, params.parallelism, params.salt), v.wrapSlot(passKey, keys.master, vaultId, "pass"), slots.recovery, slots.check)
        v.wipe(passKey)
        submit(op)
    }

    private fun remember(vaultId: String, master: ByteArray) {
        com.teragram.core.log.AppLog.info("vault", "unlocked")
        vaultKeys.put(vaultId, VaultKeys(master, com.teragram.core.vault.VaultCrypto.opsKey(master)))?.wipe()
        touchVault()
        _unlocked.value = _unlocked.value + vaultId
    }

    override fun lockVault(vaultId: String) {
        if (vaultId in _unlocked.value) com.teragram.core.log.AppLog.info("vault", "locked")
        vaultKeys.remove(vaultId)?.wipe()
        openedOps.keys.removeIf { it.startsWith("$vaultId:") }
        _unlocked.value = _unlocked.value - vaultId
    }

    fun lockAllVaults() = _unlocked.value.forEach(::lockVault)

    override fun touchVault() { lastVaultUse = System.currentTimeMillis() }

    /** Locks every Vault after [idleMs] without use (VLT-5). */
    fun lockIfIdle(idleMs: Long) {
        if (_unlocked.value.isNotEmpty() && System.currentTimeMillis() - lastVaultUse > idleMs) lockAllVaults()
    }

    /** The file key for an unlocked Vault file, or null. */
    fun fileKey(node: Node): ByteArray? = node.key.takeIf { it.isNotEmpty() && state.value.vaultOf(node.id)?.let(vaultKeys::containsKey) == true }
        ?.let { com.teragram.core.vault.VaultCrypto.unb64(it) }

    /** Seals a file key for a transfer record on disk (never stored in the clear), and opens it again. */
    fun sealFileKey(vaultId: String, key: ByteArray): String? =
        vaultKeys[vaultId]?.let { com.teragram.core.vault.VaultCrypto.sealOp(it.ops, com.teragram.core.vault.VaultCrypto.b64(key), "$vaultId/filekey") }

    fun openFileKey(vaultId: String, sealed: String): ByteArray? =
        vaultKeys[vaultId]?.let { com.teragram.core.vault.VaultCrypto.openOp(it.ops, sealed, "$vaultId/filekey") }?.let { com.teragram.core.vault.VaultCrypto.unb64(it) }

    private fun carriesKey(op: Op): Boolean = when (op) {
        is Op.CreateFile -> op.k.isNotEmpty()
        is Op.Batch -> op.ops.any(::carriesKey)
        else -> false
    }

    private sealed interface Target {
        data object Plain : Target
        data class Vault(val id: String) : Target
        data object Refuse : Target
    }

    /** Where an op belongs: plain, sealed for one Vault, or refused (it would cross a Vault's edge). */
    private fun targetOf(st: DriveState, op: Op): Target {
        fun inVault(id: String?): String? = id?.let { st.vaultOf(it) }
        // Unknown ids or parents might be inside a locked Vault: never guess "plain" for them.
        val known = when (op) {
            is Op.CreateFolder -> st[op.parent] != null
            is Op.CreateFile -> st[op.parent] != null
            is Op.Move -> st[op.id] != null && st[op.parent] != null
            is Op.Batch, is Op.VaultCreate, is Op.Sealed -> true
            else -> st[op.id] != null
        }
        if (!known) return Target.Refuse
        return when (op) {
            is Op.VaultCreate, is Op.Sealed -> Target.Plain
            is Op.CreateFolder -> inVault(op.parent)?.let { Target.Vault(it) } ?: Target.Plain
            is Op.CreateFile -> inVault(op.parent)?.let { Target.Vault(it) } ?: Target.Plain
            is Op.Move -> {
                val from = inVault(op.id).takeIf { it != op.id }
                val to = inVault(op.parent)
                when {
                    st[op.id]?.vault != null -> if (to == null) Target.Plain else Target.Refuse // a Vault inside a Vault
                    from != to -> Target.Refuse
                    from != null -> Target.Vault(from)
                    else -> Target.Plain
                }
            }
            is Op.Batch -> {
                val targets = op.ops.map { targetOf(st, it) }.distinct()
                targets.singleOrNull() ?: Target.Refuse
            }
            else -> inVault(op.id)?.takeIf { it != op.id }?.let { Target.Vault(it) } ?: Target.Plain
        }
    }


    private val _pending = MutableStateFlow(0)
    override val pending: StateFlow<Int> = _pending.asStateFlow()

    val storageChatId: Long get() = location.storageChatId

    /** Finds the channels (creating them only when [create]); then starts syncing. */
    /**
     * Finds the channels (creating them only when [create]), then starts syncing.
     *
     * Runs in this service's own scope and only waits for it here, so a screen that closes while
     * setup is running (the setup screen disappears as soon as it starts) can't cancel it halfway.
     */
    override suspend fun connect(create: Boolean) {
        val running = connectJob?.takeIf { it.isActive }
        // "Set up my Drive" replaces a lookup that is still running; a second lookup just waits for the first.
        val job = if (running != null && !create) running else {
            running?.cancel()
            scope.launch { doConnect(create) }.also { connectJob = it }
        }
        job.join()
    }

    private var connectJob: kotlinx.coroutines.Job? = null

    private suspend fun doConnect(create: Boolean) {
        _status.value = DriveStatus.Looking
        try {
            if (location.indexChatId == 0L || location.storageChatId == 0L || create) {
                val channels = DriveChannels(session)
                val index = channels.find(DriveChannelKind.Index, create)
                val storage = channels.find(DriveChannelKind.Storage, create)
                if (index == null || storage == null) {
                    _status.value = DriveStatus.NeedsSetup
                    return
                }
                if (index != location.indexChatId) {
                    // A different Index than the cached one (new device, or channels re-created): start clean.
                    cacheStore.write(DriveState())
                }
                location = location.copy(indexChatId = index, storageChatId = storage)
                locationStore.write(location)
            }
            startSync()
            _status.value = DriveStatus.Ready
            com.teragram.core.log.AppLog.info("drive", "ready, ${_plain.value.nodes.size} nodes, ${_pending.value} pending")
        } catch (e: kotlinx.coroutines.CancellationException) {
            if (_status.value == DriveStatus.Looking) _status.value = DriveStatus.Unknown
            throw e // being stopped is not a failure to show
        } catch (e: Exception) {
            com.teragram.core.log.AppLog.error("drive", "connect failed", e)
            _status.value = DriveStatus.Failed(e.message ?: e.toString())
        }
    }

    @OptIn(FlowPreview::class)
    private suspend fun startSync() {
        sync?.stop()
        syncJobs.forEach { it.cancel() }
        syncJobs.clear()
        opsBase = location.opsSinceRemoteSnapshot
        var snapshot = cacheStore.read()
        if (snapshot.lastOpId == 0L) loadRemoteSnapshot()?.let { snapshot = it }
        val s = DriveSync(TdIndexChannel(session, location.indexChatId, scope), scope, snapshot, outboxStore.read())
        sync = s
        syncJobs += scope.launch { s.state.collect { _plain.value = it } }
        syncJobs += scope.launch { s.pending.collect { _pending.value = it } }
        // Save locally a moment after changes settle.
        syncJobs += scope.launch {
            s.state.debounce(1_000).collect {
                val (confirmed, outbox) = s.persistable()
                cacheStore.write(confirmed)
                outboxStore.write(outbox)
                location = location.copy(opsSinceRemoteSnapshot = opsBase + s.opsSinceSnapshot)
                locationStore.write(location)
            }
        }
        s.start()
        // Changes that couldn't be sent (offline, Telegram busy) retry by themselves.
        syncJobs += scope.launch {
            while (true) {
                kotlinx.coroutines.delay(30_000)
                if (_pending.value > 0) runCatching { s.flush() }
            }
        }
        maybeWriteRemoteSnapshot(s)
    }

    /** Applies a change everywhere (UI updates at once; sync follows). */
    override suspend fun submit(op: Op): Boolean {
        val s = sync ?: return false
        val wire = when (val t = targetOf(state.value, op)) {
            // A file key must never leave the device in the clear.
            Target.Plain -> if (carriesKey(op)) return false else op
            Target.Refuse -> return false
            is Target.Vault -> {
                val keys = vaultKeys[t.id] ?: return false // locked: nothing about the Vault can change
                touchVault()
                Op.Sealed(t.id, com.teragram.core.vault.VaultCrypto.sealOp(keys.ops, Wire.opJson(op), t.id))
            }
        }
        val ok = s.submit(wire)
        maybeWriteRemoteSnapshot(s)
        return ok
    }

    override suspend fun retryPending(): Int = sync?.flush() ?: 0

    override suspend fun downloadSmall(fileId: Int): String? = files.downloadSmall(fileId)
    override val pins: StateFlow<Set<String>> get() = offlineStore.pins
    override val offline: StateFlow<Set<String>> get() = offlineStore.present
    override fun setPinned(nodeId: String, pinned: Boolean) = offlineStore.setPinned(nodeId, pinned)
    /** Plain files only: a Vault file's offline copy is ciphertext and is read through [open] or [readSmall]. */
    override fun offlinePath(node: Node): String? = if (node.encrypted) null else offlineStore.fileFor(node.id, node.size)?.absolutePath

    private fun offlineFile(node: Node): java.io.File? =
        offlineStore.fileFor(node.id, if (node.encrypted) com.teragram.core.vault.RecordCipher.cipherLength(node.size) else node.size)

    override suspend fun readSmall(node: Node, limit: Long): ByteArray? = withContext(Dispatchers.IO) {
        if (node.folder || node.size > limit) return@withContext null
        if (!node.encrypted) {
            val path = offlinePath(node) ?: node.parts.singleOrNull()?.let { files.media(it) }?.fileId?.let { files.downloadSmall(it) }
            return@withContext path?.let { runCatching { java.io.File(it).readBytes() }.getOrNull() }
        }
        // Vault: decrypt in memory, never to a file (VAULT_FORMAT.md §7).
        runCatching { open(node).use { src -> ByteArray(src.size.toInt()).also { buf -> var at = 0; while (at < buf.size) { val n = src.read(at.toLong(), buf, at, buf.size - at); if (n < 0) break; at += n } } } }.getOrNull()
    }
    override suspend fun offlineBytes(): Long = withContext(Dispatchers.IO) { offlineStore.totalBytes() }
    override suspend fun clearOffline() = withContext(Dispatchers.IO) { offlineStore.clear() }

    override suspend fun cacheSize(): Long = files.cacheSize()
    override suspend fun trimCache(limitBytes: Long) = files.trimCache(limitBytes)

    // ---- Explicit, destructive actions (RULES.md §2) ----

    /**
     * Delete forever: removes the node (and everything under it) from the Drive and deletes the
     * stored Telegram messages. Linked files (imported in place) keep their original messages.
     */
    override suspend fun deleteForever(nodeId: String): Boolean {
        val st = state.value
        val doomed = st.nodes.values.filter { st.isAncestorOrSelf(nodeId, it.id) }
        val ok = submit(Op.Purge(nodeId))
        // Only once the purge is recorded: otherwise the Drive would point at deleted messages.
        if (!ok) return false
        doomed.filter { !it.linked }.flatMap { it.parts }.groupBy { it.chat }.forEach { (chat, parts) ->
            if (chat == location.storageChatId) files.deleteMessages(chat, parts.map { it.msg })
        }
        return ok
    }

    /** Empties the Trash for good. */
    suspend fun emptyTrash() {
        for (n in state.value.trash()) deleteForever(n.id)
    }

    // ---- Snapshots (ARCHITECTURE.md §4.3) ----

    private suspend fun maybeWriteRemoteSnapshot(s: DriveSync) {
        val since = opsBase + s.opsSinceSnapshot
        if (since < SNAPSHOT_EVERY) return
        val (confirmed, _) = s.persistable()
        if (confirmed.lastOpId <= location.remoteSnapshotOpId) return
        val tmp = File(accountDir, "snapshot-${confirmed.lastOpId}.json")
        tmp.writeOwnerOnly(Wire.encodeSnapshot(confirmed).toByteArray())
        try {
            val pending = files.sendDocument(location.indexChatId, tmp.absolutePath, "$SNAPSHOT_TAG${confirmed.lastOpId}") ?: return
            val id = files.awaitSent(pending.tempMessageId, timeoutMs = 10 * 60_000) ?: return
            session.td.pinChatMessage(chatId = location.indexChatId, messageId = id, disableNotification = true, onlyForSelf = false)
            opsBase = -s.opsSinceSnapshot
            location = location.copy(remoteSnapshotOpId = confirmed.lastOpId, opsSinceRemoteSnapshot = 0)
            locationStore.write(location)
        } finally {
            tmp.delete()
        }
    }

    private suspend fun loadRemoteSnapshot(): DriveState? {
        val pinned = (session.td.getChatPinnedMessage(chatId = location.indexChatId) as? TdlResult.Success)?.result ?: return null
        val doc = pinned.content as? MessageDocument ?: return null
        if (!doc.caption.text.startsWith(SNAPSHOT_TAG)) return null
        val path = files.downloadSmall(doc.document.document.id) ?: return null
        return Wire.decodeSnapshot(File(path).readText())
    }

    // ---- Reading file bytes ----

    /** A byte source over the whole file (all parts), for players and the loopback server. */
    fun open(node: Node): ByteSource {
        require(!node.folder && node.parts.isNotEmpty()) { "Not a stored file" }
        val key = if (node.encrypted) (fileKey(node) ?: throw IOException("The Vault is locked")) else null
        try {
            touchIf(key)
            // An offline copy plays from disk, with or without a connection (OFF-2).
            val base = offlineFile(node)?.let { com.teragram.core.stream.LocalFileSource(it) } ?: openRemote(node)
            if (key == null) return base
            val src = com.teragram.core.vault.DecryptingSource(base, key, node.id)
            // The header's length is checked by every record's tag, but only when a record is read:
            // refuse a mismatch with the sealed size up front, before anyone sizes a buffer by it.
            if (src.size != node.size) { src.close(); throw com.teragram.core.vault.VaultCrypto.VaultException("This Vault file has the wrong size.") }
            return src
        } finally {
            key?.let { com.teragram.core.vault.VaultCrypto.wipe(it) }
        }
    }

    private fun touchIf(key: ByteArray?) { if (key != null) touchVault() }

    private fun openRemote(node: Node): ByteSource {
        val parts = node.parts.sortedBy { it.n }
        val ids = runBlocking { parts.map { files.media(it)?.fileId ?: throw IOException("Part ${it.n} of ${node.name} is not available") } }
        val sizes = parts.map { it.size }
        return if (ids.size == 1) TdFileStream(session, ids[0], scope, streamOwners)
        else PartedSource(sizes) { i -> TdFileStream(session, ids[i], scope, streamOwners) }
    }

    /** Bytes of [node] already on disk, contiguous from byte [from] (the player's downloaded range). */
    suspend fun bufferedBytes(node: Node, from: Long): Long {
        val parts = node.parts.sortedBy { it.n }
        if (parts.isEmpty()) return 0
        val ids = parts.map { files.media(it)?.fileId ?: return 0 }
        return com.teragram.core.stream.BufferedSpan.contiguous(parts.map { it.size }, from) { i, offset ->
            session.downloadedPrefixSize(ids[i], offset)
        }
    }

    /** The first part's media facts (thumbnail, dimensions). */
    override suspend fun media(node: Node): MessageMedia? = node.parts.minByOrNull { it.n }?.let { files.media(it) }

    // ---- Import (IMP-1, IMP-2) ----

    /** Sends many changes as few Index messages as fit (imports, folder uploads). */
    suspend fun submitAll(ops: List<Op>) {
        val sealed = ops.firstOrNull()?.let { targetOf(state.value, it) } is Target.Vault
        val packed = if (sealed) Wire.pack(ops, Wire.SEALED_BUDGET) { it.encodeToByteArray().size } else Wire.pack(ops)
        for (op in packed) submit(op)
    }

    /**
     * Adds every file in Saved Messages to the Drive by reference (nothing is re-uploaded or
     * changed), into a "Saved Messages" folder. Already-imported messages are skipped.
     * Returns how many files were added.
     */
    override suspend fun importSavedMessages(onProgress: (Int) -> Unit): Int {
        val chat = files.savedMessagesChatId() ?: return 0
        val folderId = folderNamed(DriveState.ROOT, SAVED_FOLDER)
        return importChat(chat, folderId, onProgress).added
    }

    /**
     * Brings in Teragram v1 / Telegram-Drive channels as linked files, one folder per channel under
     * "Teragram v1" (IMP-1). Encrypted v1 files (TDENC2) are counted, not imported.
     */
    override suspend fun importV1(onProgress: (Int) -> Unit): ImportResult {
        val folders = DriveChannels(session).findV1Folders()
        if (folders.isEmpty()) return ImportResult(0, 0, 0)
        val parent = folderNamed(DriveState.ROOT, V1_FOLDER)
        var added = 0
        var skipped = 0
        for ((chat, name) in folders) {
            val r = importChat(chat, folderNamed(parent, name)) { onProgress(added + it) }
            added += r.added
            skipped += r.skippedEncrypted
        }
        return ImportResult(added, folders.size, skipped)
    }

    /** v1's encrypted files (TDENC2), with the Drive folder each belongs in, for migration (IMP-4). */
    suspend fun v1EncryptedFiles(): List<Pair<String, MessageMedia>> {
        val out = ArrayList<Pair<String, MessageMedia>>()
        val folders = DriveChannels(session).findV1Folders()
        if (folders.isEmpty()) return out
        val parent = folderNamed(DriveState.ROOT, V1_FOLDER)
        for ((chat, name) in folders) {
            val target = folderNamed(parent, name)
            files.searchAll(chat, SearchMessagesFilterDocument()).distinctBy { it.id }.forEach { m ->
                val media = files.mediaOf(m) ?: return@forEach
                if (media.caption.startsWith("TDENC") || media.name.endsWith(".tdenc")) out += target to media
            }
        }
        return out
    }

    private suspend fun folderNamed(parent: String, name: String): String =
        state.value.children(parent).firstOrNull { it.folder && it.name == DriveState.cleanName(name) && it.trashedAt == null }?.id
            ?: NodeIds.new().also { submit(Op.CreateFolder(it, parent, name)) }

    private suspend fun importChat(chat: Long, folderId: String, onProgress: (Int) -> Unit): ImportResult {
        val known = state.value.nodes.values.flatMap { n -> n.parts.map { it.chat to it.msg } }.toHashSet()
        val messages = listOf(SearchMessagesFilterDocument(), SearchMessagesFilterVideo(), SearchMessagesFilterPhoto(), SearchMessagesFilterAudio())
            .flatMap { files.searchAll(chat, it) }
            .distinctBy { it.id }
        val ops = ArrayList<Op>()
        var skipped = 0
        for (m in messages.sortedBy { it.id }) {
            if ((chat to m.id) in known) continue
            val media = files.mediaOf(m) ?: continue
            if (media.size <= 0) continue
            if (media.caption.startsWith("TDENC") || media.name.endsWith(".tdenc")) { skipped++; continue }
            ops += Op.CreateFile(
                id = NodeIds.new(), parent = folderId, name = media.name, size = media.size,
                mime = media.mime.ifBlank { FileKinds.mimeFor(media.name) },
                parts = listOf(PartRef(chat, m.id, 1, media.size)), linked = true, at = media.date,
            )
        }
        for (batch in ops.chunked(200)) {
            submitAll(batch)
            onProgress(ops.indexOf(batch.last()) + 1)
        }
        return ImportResult(ops.size, 1, skipped)
    }

    fun stop() {
        lockAllVaults()
        sync?.stop()
        syncJobs.forEach { it.cancel() }
    }

    companion object {
        const val SNAPSHOT_EVERY = 500
        const val SNAPSHOT_TAG = "#tgs1 "
        const val SAVED_FOLDER = "Saved Messages"
        const val V1_FOLDER = "Teragram v1"
    }
}

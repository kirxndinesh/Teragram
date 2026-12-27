package com.teragram.core.drive

import com.teragram.core.app.ImportResult
import com.teragram.core.media.FileKinds
import com.teragram.core.store.JsonStore
import com.teragram.core.stream.ByteSource
import com.teragram.core.stream.DownloadOwners
import com.teragram.core.stream.PartedSource
import com.teragram.core.stream.TdFileStream
import com.teragram.core.telegram.ChannelInfo
import com.teragram.core.telegram.ChannelNames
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import java.io.File
import java.io.IOException

/** Where the Drive lives in Telegram for this account. */
@Serializable
data class DriveLocation(
    val indexChatId: Long = 0,
    val storageChatId: Long = 0,
    val remoteSnapshotOpId: Long = 0,
    val opsSinceRemoteSnapshot: Int = 0,
    /** The Movies channel, once this device has made sure the Drive has its folder (D-040). */
    val moviesChatId: Long = 0,
    /** Per channel folder: the newest message already brought in, so a file deleted for good stays gone. */
    val channelMarks: Map<Long, Long> = emptyMap(),
    /**
     * Folder channels being emptied into the Recycle Bin, with when that started (epoch seconds), so a
     * restart picks the job up without forwarding anything twice (D-042, RULES.md §2).
     */
    val recycling: Map<Long, Long> = emptyMap(),
    /**
     * Which version of the channel lookup chose these channels. An older one is looked up again on
     * the next start (D-069: version 1 could pick an empty duplicate Index after a fresh sign-in).
     */
    val lookup: Int = 0,
)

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
            if (location.indexChatId == 0L || location.storageChatId == 0L || create || location.lookup < LOOKUP_VERSION) {
                val channels = DriveChannels(session)
                val index = channels.find(DriveChannelKind.Index, create)
                val storage = channels.find(DriveChannelKind.Storage, create)
                if (index == null || storage == null) {
                    _status.value = DriveStatus.NeedsSetup
                    return
                }
                location = if (index != location.indexChatId) {
                    // A different Index than the cached one (new device, channels re-created, or a
                    // wrong pick corrected by D-069): everything known about the old one is dropped,
                    // nothing in Telegram is touched, and the Drive is read again from the Index.
                    if (location.indexChatId != 0L) com.teragram.core.log.AppLog.warn("drive", "switching to a different Index channel; reading the Drive again")
                    cacheStore.write(DriveState())
                    outboxStore.write(emptyList())
                    _plain.value = DriveState()
                    DriveLocation(indexChatId = index, storageChatId = storage, lookup = LOOKUP_VERSION)
                } else {
                    location.copy(storageChatId = storage, lookup = LOOKUP_VERSION)
                }
                locationStore.write(location)
            }
            startSync()
            _status.value = DriveStatus.Ready
            syncJobs += scope.launch { setUpChannels() }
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
        // A channel Teragram made follows its folder's name (D-040).
        if (op is Op.Rename) state.value[op.id]?.takeIf { it.folder && it.chat != 0L }?.let { folder ->
            scope.launch { runCatching { DriveChannels(session).renameFolderChannel(folder.chat, op.name) } }
        }
        return ok
    }

    // ---- Channel folders (D-040) ----

    /**
     * Makes a folder. A top-level folder gets its own "Name [TG]" channel, and uploads into it go
     * there; folders inside it use the same channel. If Telegram won't make the channel (offline,
     * too many channels), it becomes an ordinary folder in the Storage channel.
     */
    override suspend fun createFolder(parentId: String, name: String): String? {
        val id = NodeIds.new()
        val chat = if (parentId == DriveState.ROOT && state.value.vaultOf(parentId) == null) {
            runCatching { DriveChannels(session).createFolderChannel(name) }.getOrNull()
        } else null
        submit(Op.CreateFolder(id, parentId, name, chat = chat ?: 0, post = chat != null))
        // The sync engine applies the folder at once, but [state] follows a step later. Finder asks
        // for a new folder the moment it has made it, and copies files into it: if the send failed
        // fast (it waits in the outbox), the folder could look missing and Finder stopped the copy
        // with error -8062 (D-050, suspected from the code). Wait briefly until it shows.
        val shown = kotlinx.coroutines.withTimeoutOrNull(SHOW_WAIT_MS) { state.first { it[id] != null } }
        return id.takeIf { shown != null }
    }


    override suspend fun linkableChannels(): List<ChannelInfo> {
        val ours = setOf(location.storageChatId, location.indexChatId)
        return DriveChannels(session).linkable().filter { it.chatId !in ours }.sortedBy { it.title.lowercase() }
    }

    /**
     * Shows an existing channel as a top-level folder and brings its files in, linked in place
     * (nothing is re-uploaded or changed). Uploads go to it only if the user created it.
     */
    override suspend fun linkChannel(chatId: Long, library: Boolean): String? {
        if (chatId == 0L || chatId == location.storageChatId || chatId == location.indexChatId) return null
        state.value.boundChats()[chatId]?.let { existing ->
            if (library && state.value[existing]?.library != true) submit(Op.Library(existing, true))
            return existing
        }
        val channels = DriveChannels(session)
        val title = channels.title(chatId) ?: return null
        val id = NodeIds.new()
        submit(Op.CreateFolder(id, DriveState.ROOT, ChannelNames.folderName(title), chat = chatId, post = channels.canPost(chatId), lib = library))
        if (state.value[id] == null) return null
        // A new folder for this channel brings in all of it, even if an earlier folder for it was deleted.
        if (location.channelMarks.containsKey(chatId)) {
            location = location.copy(channelMarks = location.channelMarks - chatId)
            locationStore.write(location)
        }
        syncJobs += scope.launch { runCatching { importChannel(chatId, id) } }
        return id
    }

    private suspend fun setUpChannels() {
        runCatching { ensureMovies() }.onFailure { com.teragram.core.log.AppLog.error("drive", "movies channel", it) }
        location.recycling.keys.forEach { chat -> scope.launch { recycleChannel(chat) } }
        syncJobs += scope.launch { watchChannels() }
        for ((chat, folder) in state.value.boundChats()) {
            runCatching { importChannel(chat, folder) }.onFailure { com.teragram.core.log.AppLog.error("drive", "channel import", it) }
        }
    }

    private val locationLock = Any()

    private fun editLocation(change: (DriveLocation) -> DriveLocation) = synchronized(locationLock) {
        location = change(location)
        locationStore.write(location)
    }

    /**
     * Empties a deleted folder's channel into the Recycle Bin, then deletes its messages and the channel
     * (D-042). Every step is checked: if any post can't be forwarded, the channel stays as it is and the
     * job is tried again on the next start. Posts already in the Bin from an earlier try aren't sent again.
     */
    private suspend fun recycleChannel(chat: Long) {
        val since = location.recycling[chat] ?: return
        try {
            val channels = DriveChannels(session)
            if (!channels.isTeragramFolder(chat)) { editLocation { it.copy(recycling = it.recycling - chat) }; return }
            val bin = channels.find(DriveChannelKind.Bin, create = true) ?: return
            val posts = files.history(chat)?.filterNot { files.isService(it) } ?: return
            val already = files.history(bin)?.filter { it.date >= since - BIN_CLOCK_SLACK_S }
                ?.mapNotNull { (it.forwardInfo?.origin as? dev.g000sha256.tdl.dto.MessageOriginChannel)?.takeIf { o -> o.chatId == chat }?.messageId }
                ?.toSet() ?: return
            val todo = posts.map { it.id }.filter { it !in already }
            if (!files.forward(bin, chat, todo)) {
                com.teragram.core.log.AppLog.warn("drive", "recycle: a post couldn't be forwarded; the channel stays")
                return
            }
            files.deleteMessages(chat, posts.map { it.id })
            if (channels.deleteFolderChannel(chat)) {
                editLocation { it.copy(recycling = it.recycling - chat, channelMarks = it.channelMarks - chat) }
                com.teragram.core.log.AppLog.info("drive", "recycle: ${posts.size} posts kept, channel deleted")
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            com.teragram.core.log.AppLog.error("drive", "recycle", e)
        }
    }

    /** The Media library's channel and folder, made once (at setup, or on the first start after D-040). */
    private suspend fun ensureMovies() {
        if (location.moviesChatId != 0L) return
        val chat = DriveChannels(session).find(DriveChannelKind.Movies, create = true) ?: return
        // The synced state itself, not [state], which follows it a moment later: on a fresh start
        // [state] can still be empty here, and the Movies folder would be made a second time.
        val current = sync?.state?.value ?: return
        if (current.nodes.values.none { it.folder && it.chat == chat }) {
            submit(Op.CreateFolder(NodeIds.new(), DriveState.ROOT, MOVIES_FOLDER, chat = chat, post = true, lib = true))
        }
        location = location.copy(moviesChatId = chat)
        locationStore.write(location)
    }

    /** Brings in what's new in a channel folder since the last time (messages forwarded or posted in Telegram). */
    private suspend fun importChannel(chat: Long, folderId: String) {
        val inDrive = state.value.nodes.values.flatMap { n -> n.parts.filter { it.chat == chat }.map { it.msg } }.maxOrNull() ?: 0L
        val after = maxOf(location.channelMarks[chat] ?: 0L, inDrive)
        val newest = importChat(chat, folderId, {}, after = after).newest
        if (newest > (location.channelMarks[chat] ?: 0L)) {
            location = location.copy(channelMarks = location.channelMarks + (chat to newest))
            locationStore.write(location)
        }
    }

    /** New posts in channel folders show up while the app runs, a couple of seconds later. */
    @OptIn(FlowPreview::class)
    private suspend fun watchChannels() {
        val bound = java.util.concurrent.atomic.AtomicReference(state.value.boundChats())
        syncJobs += scope.launch { state.map { it.boundChats() }.distinctUntilChanged().collect { bound.set(it) } }
        session.td.newMessageUpdates
            .mapNotNull { it.message }
            .filter { it.sendingState == null && bound.get().containsKey(it.chatId) }
            .map { it.chatId }
            .collect { chat ->
                touchedChats += chat
                importSoon.trySend(Unit)
            }
    }

    private val touchedChats = java.util.concurrent.ConcurrentHashMap.newKeySet<Long>()
    private val importSoon = kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)

    init {
        scope.launch {
            for (tick in importSoon) {
                kotlinx.coroutines.delay(CHANNEL_SETTLE_MS) // let a burst of forwards arrive first
                val chats = touchedChats.toList().also { touchedChats.removeAll(it.toSet()) }
                val bound = state.value.boundChats()
                for (chat in chats) bound[chat]?.let { folder -> runCatching { importChannel(chat, folder) } }
            }
        }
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
    override suspend fun readHead(node: Node, count: Int): ByteArray? = withContext(Dispatchers.IO) {
        if (node.folder || node.parts.isEmpty() || count <= 0) return@withContext null
        runCatching {
            open(node).use { src ->
                val buf = ByteArray(minOf(count.toLong(), if (src.size > 0) src.size else node.size).toInt())
                var at = 0
                while (at < buf.size) { val n = src.read(at.toLong(), buf, at, buf.size - at); if (n <= 0) break; at += n }
                if (at == buf.size) buf else buf.copyOf(at)
            }
        }.getOrNull()
    }
    override suspend fun offlineBytes(): Long = withContext(Dispatchers.IO) { offlineStore.totalBytes() }
    override suspend fun clearOffline() = withContext(Dispatchers.IO) { offlineStore.clear() }

    override suspend fun cacheSize(): Long = files.cacheSize()
    override suspend fun trimCache(limitBytes: Long) = files.trimCache(limitBytes)

    // ---- Explicit, destructive actions (RULES.md §2) ----

    /**
     * Delete forever: removes the node (and everything under it) from the Drive and deletes the
     * stored Telegram messages. Linked files (imported in place) keep their original messages, and so
     * does any message a copy elsewhere in the Drive still uses (D-058).
     */
    override suspend fun deleteForever(nodeId: String): Boolean {
        val st = state.value
        val doomed = st.nodes.values.filter { st.isAncestorOrSelf(nodeId, it.id) }
        val ok = submit(Op.Purge(nodeId))
        // Only once the purge is recorded: otherwise the Drive would point at deleted messages.
        if (!ok) return false
        val channels = DriveChannels(session)
        // A deleted folder's own "[TG]" channel is emptied into the Recycle Bin and then deleted (D-042):
        // everything in it, Teragram's uploads and anything posted there, is kept there first.
        val stillBound = state.value.boundChats().keys
        val recycle = doomed.filter { it.folder && it.chat != 0L && it.chat !in stillBound }.map { it.chat }.distinct()
            .filter { runCatching { channels.isTeragramFolder(it) }.getOrDefault(false) }
        if (recycle.isNotEmpty()) {
            val now = System.currentTimeMillis() / 1000
            editLocation { l -> l.copy(recycling = l.recycling + recycle.filter { it !in l.recycling }.associateWith { now }) }
            recycle.forEach { chat -> scope.launch { recycleChannel(chat) } }
        }
        // A message another entry still uses (a copy, D-058) stays: only the last entry over it deletes it.
        SharedParts.releasable(st.nodes.values, doomed).filter { it.chat !in recycle }.groupBy { it.chat }.forEach { (chat, parts) ->
            // Teragram's own uploads: in the Storage channel, or in a channel the user created (D-040).
            // Checked now, not taken from the Drive, so a channel run by someone else is never touched.
            val ours = chat == location.storageChatId || runCatching { channels.isCreator(chat) }.getOrDefault(false)
            if (ours) files.deleteMessages(chat, parts.map { it.msg })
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
            val id = files.awaitSent(pending.chatId, pending.tempMessageId, timeoutMs = 10 * 60_000) ?: return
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
    /** Opens [node] for reading. [shortReadsFirst]: see TdFileStream's claimOnRead (the network drive). */
    fun open(node: Node, shortReadsFirst: Boolean = false): ByteSource {
        require(!node.folder && node.parts.isNotEmpty()) { "Not a stored file" }
        val key = if (node.encrypted) (fileKey(node) ?: throw IOException("The Vault is locked")) else null
        try {
            touchIf(key)
            // An offline copy plays from disk, with or without a connection (OFF-2).
            val base = offlineFile(node)?.let { com.teragram.core.stream.LocalFileSource(it) } ?: openRemote(node, shortReadsFirst)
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

    private fun openRemote(node: Node, shortReadsFirst: Boolean = false): ByteSource {
        val parts = node.parts.sortedBy { it.n }
        val ids = runBlocking { parts.map { files.media(it)?.fileId ?: throw IOException("Part ${it.n} of ${node.name} is not available") } }
        val sizes = parts.map { it.size }
        return if (ids.size == 1) TdFileStream(session, ids[0], scope, streamOwners, shortReadsFirst)
        else PartedSource(sizes) { i -> TdFileStream(session, ids[i], scope, streamOwners, shortReadsFirst) }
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
        var parent: String? = null
        val bound = state.value.boundChats()
        for ((chat, name) in folders) {
            // Next to the plain files when Import folders already brought the channel in (D-041).
            val target = bound[chat] ?: folderNamed(parent ?: folderNamed(DriveState.ROOT, V1_FOLDER).also { parent = it }, name)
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

    private data class ChatImport(val result: ImportResult, val newest: Long)

    private suspend fun importChat(chat: Long, folderId: String, onProgress: (Int) -> Unit): ImportResult =
        importChat(chat, folderId, onProgress, after = 0).result

    /** Adds [chat]'s files newer than message [after] to [folderId], linked in place. */
    private suspend fun importChat(chat: Long, folderId: String, onProgress: (Int) -> Unit, after: Long): ChatImport {
        val known = state.value.nodes.values.flatMap { n -> n.parts.map { it.chat to it.msg } }.toHashSet()
        val messages = listOf(SearchMessagesFilterDocument(), SearchMessagesFilterVideo(), SearchMessagesFilterPhoto(), SearchMessagesFilterAudio())
            .flatMap { files.searchAll(chat, it, after = after) }
            .distinctBy { it.id }
            .filter { it.id > after }
        val ops = ArrayList<Op>()
        var skipped = 0
        for (m in messages.sortedBy { it.id }) {
            if ((chat to m.id) in known) continue
            val media = files.mediaOf(m) ?: continue
            if (media.size <= 0) continue
            // A part Teragram sent here belongs to a file in the Drive (or an upload still running), never a
            // file of its own. Forwarded in from elsewhere (a film from the Storage channel into Movies), a
            // whole one-part file is the user's own copy; a single part of a split file can't stand alone.
            val tag = CaptionTag.parse(media.caption)
            if (tag != null && (m.forwardInfo == null || tag.parts > 1)) continue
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
        return ChatImport(ImportResult(ops.size, 1, skipped), messages.maxOfOrNull { it.id } ?: 0L)
    }

    fun stop() {
        lockAllVaults()
        sync?.stop()
        syncJobs.forEach { it.cancel() }
    }

    companion object {
        const val SNAPSHOT_EVERY = 500
        const val SNAPSHOT_TAG = "#tgs1 "
        /** D-069: bump when the channel lookup changes, so every device looks again once. */
        const val LOOKUP_VERSION = 2
        const val SAVED_FOLDER = "Saved Messages"
        const val V1_FOLDER = "Teragram v1"
        const val MOVIES_FOLDER = "Movies"
        const val CHANNEL_SETTLE_MS = 2_000L
        /** Longest a new folder waits to show in [state]. */
        const val SHOW_WAIT_MS = 3_000L
        /** Posts forwarded a moment before the job's clock said it started still count as already in the Bin. */
        const val BIN_CLOCK_SLACK_S = 300L
    }
}

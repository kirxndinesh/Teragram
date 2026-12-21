package com.teragram.core.app

import com.teragram.core.auth.AuthState
import com.teragram.core.drive.DriveService
import com.teragram.core.drive.Node
import com.teragram.core.drive.Op
import com.teragram.core.media.FileKinds
import com.teragram.core.settings.Settings
import com.teragram.core.store.JsonStore
import com.teragram.core.stream.LoopbackServer
import com.teragram.core.telegram.DatabaseKey
import com.teragram.core.telegram.SessionConfig
import com.teragram.core.telegram.TelegramFiles
import com.teragram.core.telegram.TelegramSession
import com.teragram.core.telegram.restrictToOwner
import com.teragram.core.transfer.TransferPlatform
import com.teragram.core.transfer.TransferQueue
import dev.g000sha256.tdl.TdlResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException

/** How this device describes itself to Telegram. */
data class DeviceInfo(val model: String, val system: String, val appVersion: String)

/** Everything that belongs to the signed-in account. Replaced on sign-out / sign-in. */
class Account(
    val userId: Long,
    val drive: DriveService,
    val transfers: TransferQueue,
    internal val scope: CoroutineScope,
    val backups: com.teragram.core.backup.BackupService?,
    /** Desktop: the Drive as Finder sees it, and its upload cache (D-050). */
    val inbox: com.teragram.core.dav.DriveDav? = null,
)

/**
 * The app's object graph, shared by the desktop and Android apps (ARCHITECTURE.md §2): Telegram
 * session, settings, the signed-in account's Drive and transfers, and the loopback stream server.
 */
class TeragramCore(
    private val dataDir: File,
    databaseKey: DatabaseKey,
    private val deviceInfo: DeviceInfo,
    private val platform: TransferPlatform,
    /** Desktop: back up local folders (SYN-1). Android has no folder backup yet. */
    private val folderBackup: Boolean = false,
    /** macOS: the Drive as a network drive Finder mounts (D-050). Windows and Android: not yet. */
    private val driveInFileManager: Boolean = false,
) : AppApi {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val session = TelegramSession(
        SessionConfig(
            dataDirectory = File(dataDir, "telegram").restrictToOwner(),
            databaseKey = databaseKey,
            deviceModel = deviceInfo.model,
            systemVersion = deviceInfo.system,
            applicationVersion = deviceInfo.appVersion,
        ),
        scope,
    )

    private val settingsStore = JsonStore(File(dataDir, "settings.json"), Settings.serializer()) { Settings() }
    private val tmdb by lazy { com.teragram.core.media.Tmdb(File(dataDir, "cache").restrictToOwner()) }

    // The wallpaper picture lives in the app's own folder under a new name each time, so the
    // screen sees the change; the older copy is removed once the new one is in place.
    private val wallpaperDir = File(dataDir, "wallpaper")
    private val _customWallpaper = kotlinx.coroutines.flow.MutableStateFlow(
        wallpaperDir.listFiles { f -> f.isFile && f.name.startsWith("custom-") }?.maxByOrNull { it.name }
    )
    override val customWallpaper: kotlinx.coroutines.flow.StateFlow<File?> = _customWallpaper

    override suspend fun setCustomWallpaper(source: File): Boolean = kotlinx.coroutines.withContext(Dispatchers.IO) {
        if (!source.isFile || source.length() == 0L || source.length() > MAX_WALLPAPER_BYTES) return@withContext false
        runCatching {
            wallpaperDir.mkdirs(); wallpaperDir.restrictToOwner()
            val next = File(wallpaperDir, "custom-${System.currentTimeMillis()}")
            val tmp = File(wallpaperDir, "incoming.tmp")
            source.copyTo(tmp, overwrite = true)
            java.nio.file.Files.move(tmp.toPath(), next.toPath(), java.nio.file.StandardCopyOption.ATOMIC_MOVE)
            wallpaperDir.listFiles { f -> f.isFile && f != next }?.forEach { it.delete() }
            _customWallpaper.value = next
            updateSettings { it.copy(wallpaper = CUSTOM_WALLPAPER) }
            true
        }.getOrDefault(false)
    }

    override val tmdbBuiltIn: Boolean get() = com.teragram.core.telegram.BuildCredentials.TMDB_KEY.isNotBlank()
    /** The user's own key wins; otherwise the app's (D-053). Empty when posters are off. */
    private fun tmdbKey(): String = settings.value.let { s ->
        // D-062: only the app's own key, built in from local.properties; a key once typed into Settings is no longer used.
        if (!s.tmdbPosters) "" else com.teragram.core.telegram.BuildCredentials.TMDB_KEY
    }
    override suspend fun tmdbArt(title: String, year: Int?, show: Boolean) = tmdb.art(title, year, show, tmdbKey())
    override suspend fun tmdbImage(path: String, size: String) = if (tmdbKey().isBlank()) null else tmdb.image(path, size)
    private val _settings = MutableStateFlow(settingsStore.read())
    override val settings: StateFlow<Settings> = _settings.asStateFlow()

    override val accountName: StateFlow<String> = session.authState
        .map { (it as? AuthState.Ready)?.displayName.orEmpty() }
        .stateIn(scope, kotlinx.coroutines.flow.SharingStarted.Eagerly, "")

    private val _account = MutableStateFlow<Account?>(null)
    val account: StateFlow<Account?> = _account.asStateFlow()

    val server = LoopbackServer { key -> openStream(key) }

    fun start() {
        com.teragram.core.log.AppLog.init(File(dataDir, "logs").restrictToOwner())
        com.teragram.core.log.AppLog.info("app", "start ${deviceInfo.appVersion} on ${deviceInfo.system}")
        session.start()
        scope.launch { session.authState.collect { com.teragram.core.log.AppLog.info("auth", it::class.simpleName ?: "state") } }
        scope.launch {
            session.authState.map { it is AuthState.Ready }.distinctUntilChanged().collect { ready ->
                if (ready) openAccount() else closeAccount()
            }
        }
        // A newer release? At most once a day, and only if the user leaves it on.
        scope.launch {
            delay(20_000)
            while (true) {
                val s = settings.value
                if (updater.enabled && s.checkUpdates && System.currentTimeMillis() - s.lastUpdateCheck > com.teragram.core.update.UpdateChecker.EVERY_MS) checkForUpdates()
                delay(60 * 60_000L)
            }
        }
        // Lock Vaults left unused (VLT-5).
        scope.launch {
            while (true) {
                delay(15_000)
                _account.value?.drive?.lockIfIdle(settings.value.vaultAutoLockMinutes.coerceIn(1, 24 * 60) * 60_000L)
            }
        }
        // Keep Telegram's cache within the limit (OFF-1): at start, then hourly.
        scope.launch {
            while (true) {
                delay(30_000)
                _account.value?.drive?.files?.trimCache(settings.value.cacheLimitMb.toLong() * TelegramFiles.MIB)
                delay(60 * 60_000L)
            }
        }
    }

    // ---- Network drive (D-050) ----

    override val networkDriveAvailable: Boolean get() = driveInFileManager
    private val _networkDrive = MutableStateFlow<com.teragram.core.dav.DriveAddress?>(null)
    override val networkDrive: StateFlow<com.teragram.core.dav.DriveAddress?> = _networkDrive.asStateFlow()
    /** The running server, so sign-out can stop it before rescuing the cache. */
    @Volatile private var davServer: com.teragram.core.dav.DavServer? = null
    private val _networkDriveWaiting = MutableStateFlow(0)
    override val networkDriveWaiting: StateFlow<Int> = _networkDriveWaiting.asStateFlow()

    /** Runs the WebDAV server while the setting is on; the desktop app mounts its address. */
    private suspend fun serveNetworkDrive(drive: DriveService, inbox: com.teragram.core.dav.DriveDav, accountScope: CoroutineScope) {
        accountScope.launch {
            while (true) { _networkDriveWaiting.value = inbox.waiting.size; delay(1_000) }
        }
        // Finder gives up on a drive that answers "not ready" while mounting: publish it once the Drive is loaded.
        drive.status.first { it == com.teragram.core.drive.DriveStatus.Ready }
        try {
            settings.map { it.networkDrive }.distinctUntilChanged().collect { on ->
                // Unpublish first so the desktop app ejects the drive, then stop the server.
                _networkDrive.value = null
                davServer?.let { delay(2_000); it.close() }
                davServer = null
                if (on) davServer = com.teragram.core.dav.DavServer(inbox).also { _networkDrive.value = it.address }
            }
        } finally {
            _networkDrive.value = null
            davServer?.close()
            davServer = null
            _networkDriveWaiting.value = 0
        }
    }

    private fun davDrive(drive: DriveService) = object : com.teragram.core.dav.DavDrive {
        override val state get() = drive.state
        override val pending get() = drive.pending
        override fun ready() = drive.status.value == com.teragram.core.drive.DriveStatus.Ready
        override suspend fun submit(op: Op) = drive.submit(op)
        override suspend fun createFolder(parentId: String, name: String) = drive.createFolder(parentId, name)
        override fun open(node: Node) = drive.open(node, shortReadsFirst = true)
    }

    private fun davUploads(transfers: TransferQueue) = object : com.teragram.core.dav.DavUploads {
        override val items get() = transfers.items
        override suspend fun upload(file: File, folderId: String) = transfers.uploadOne(file, folderId, deleteAfter = false)
        override suspend fun cancel(id: String) = transfers.cancel(id)
    }

    // ---- Folder backup (SYN-1) ----

    override val backupsAvailable: Boolean get() = folderBackup

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override val backups: StateFlow<List<com.teragram.core.backup.BackupRule>> = _account
        .flatMapLatest { it?.backups?.rules ?: kotlinx.coroutines.flow.flowOf(emptyList()) }
        .stateIn(scope, kotlinx.coroutines.flow.SharingStarted.Eagerly, emptyList())

    /** Writes the local log to Downloads for the user to send with a bug report (APP-3). Returns where. */
    override suspend fun exportLogs(): String? = kotlinx.coroutines.withContext(Dispatchers.IO) {
        val text = "Teragram ${deviceInfo.appVersion} · ${deviceInfo.system}\nFile names, phone numbers and keys are never logged.\n\n" + com.teragram.core.log.AppLog.export()
        val tmp = File.createTempFile("teragram-logs", ".txt").apply { writeText(text) }
        val stamp = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"))
        runCatching { platform.deliver(tmp, "teragram-logs-$stamp.txt", "text/plain") }.getOrNull().also { tmp.delete() }
    }

    override suspend fun addBackup(folder: File): Boolean = _account.value?.backups?.add(folder) != null
    override suspend fun setBackupPaused(id: String, paused: Boolean) { _account.value?.backups?.setPaused(id, paused) }
    override suspend fun allowBackupRemovals(id: String) { _account.value?.backups?.allowRemovals(id) }
    override suspend fun removeBackup(id: String) { _account.value?.backups?.remove(id) }

    override suspend fun decryptV1(passphrase: CharArray, onProgress: (done: Int, total: Int) -> Unit): com.teragram.core.v1.V1DecryptResult? {
        val a = _account.value ?: return null
        // In the account's scope: leaving Settings mustn't stop a migration halfway.
        return kotlinx.coroutines.withContext(a.scope.coroutineContext) {
            com.teragram.core.v1.V1Migration(a.drive, a.transfers, File(dataDir, "accounts/${a.userId}")).run(passphrase, onProgress)
        }
    }

    // ---- Updates ----

    private val updater = com.teragram.core.update.UpdateChecker(com.teragram.core.telegram.BuildCredentials.UPDATE_REPO, deviceInfo.appVersion)
    override val updatesConfigured: Boolean get() = updater.enabled
    private val _update = MutableStateFlow<com.teragram.core.update.ReleaseInfo?>(null)
    override val update: StateFlow<com.teragram.core.update.ReleaseInfo?> = _update.asStateFlow()

    override suspend fun checkForUpdates(): Boolean? {
        val r = updater.check().getOrElse { return null }
        updateSettings { it.copy(lastUpdateCheck = System.currentTimeMillis()) }
        _update.value = r
        return r != null
    }

    override fun updateSettings(change: (Settings) -> Settings) {
        val next = change(_settings.value)
        _settings.value = next
        settingsStore.write(next)
        _account.value?.transfers?.parallel = next.parallelTransfers.coerceIn(1, 8)
    }

    private suspend fun openAccount() {
        val me = (session.td.getMe() as? TdlResult.Success)?.result ?: return
        closeAccount()
        val accountScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val dir = File(dataDir, "accounts/${me.id}").restrictToOwner()
        val drive = DriveService(session, TelegramFiles(session, accountScope), dir, accountScope)
        val transfers = TransferQueue(drive, platform, dir, accountScope, settings.value.parallelTransfers)
        val backups = if (folderBackup) com.teragram.core.backup.BackupService(drive, transfers, dir, accountScope).also { it.start() } else null
        // The upload cache runs whether or not the drive is mounted, so files copied in always finish.
        val inbox = if (driveInFileManager) com.teragram.core.dav.DriveDav(davDrive(drive), davUploads(transfers), dir).also { it.start(accountScope) } else null
        _account.value = Account(me.id, drive, transfers, accountScope, backups, inbox)
        if (inbox != null) accountScope.launch { serveNetworkDrive(drive, inbox, accountScope) }
        accountScope.launch { drive.connect(create = false) }
        accountScope.launch { keepOfflineCopies(drive, transfers) }
    }

    /**
     * Keeps this device's offline copies matching the pins (OFF-2): fetches what's missing, drops
     * copies nothing pins any more. Waits for the Drive to be loaded, so a still-empty Drive never
     * reads as "nothing is pinned". Failed or cancelled fetches aren't retried on their own; they
     * stay in Transfers until cleared, then are tried again.
     */
    @OptIn(kotlinx.coroutines.FlowPreview::class)
    private suspend fun keepOfflineCopies(drive: DriveService, transfers: TransferQueue) {
        kotlinx.coroutines.flow.combine(drive.status, drive.state, drive.offlineStore.pins, drive.offlineStore.present, transfers.items) { status, state, pins, present, items ->
            if (status != com.teragram.core.drive.DriveStatus.Ready) return@combine null
            val expected = com.teragram.core.offline.OfflinePins.expand(state, pins)
            val inFlight = items.filter { it.offline && it.status != com.teragram.core.transfer.TransferStatus.Done }.map { it.nodeId }.toSet()
            Triple(state, com.teragram.core.offline.OfflinePins.plan(expected, present, inFlight), expected)
        }.debounce(1_000).collect { r ->
            val (state, plan) = r ?: return@collect
            plan.drop.forEach { drive.offlineStore.drop(it) }
            plan.fetch.forEach { id -> state[id]?.let { transfers.download(it, offline = true) } }
        }
    }

    private fun closeAccount() {
        _account.value?.let {
            it.drive.stop()
            it.scope.cancel()
        }
        _account.value = null
    }

    /** Signs out and removes everything this app stored for the account on this device (AUTH-5). */
    override suspend fun signOut() {
        // In the app's own scope: the screen that asked closes as soon as the account does.
        scope.launch {
            val userId = _account.value?.userId
            val inbox = _account.value?.inbox
            // D-050: stop taking files in and let requests in flight finish, then close the account.
            inbox?.close()
            davServer?.close()
            closeAccount()
            // Files copied in through Finder that haven't uploaded go to Downloads, not away.
            val rescue = inbox?.rescue { file, name -> platform.deliver(file, name, "application/octet-stream") }
            if (rescue != null && rescue.moved > 0) com.teragram.core.log.AppLog.info("drive-inbox", "sign-out: ${rescue.moved} waiting files moved to Downloads")
            if (rescue != null && rescue.failed > 0) {
                // Couldn't move some: keep the cache beside the app's data rather than delete the only copy.
                val kept = File(dataDir, "drive-inbox-unsent-${System.currentTimeMillis()}")
                runCatching { java.nio.file.Files.move(inbox.cacheDir.toPath(), kept.toPath()) }
                com.teragram.core.log.AppLog.warn("drive-inbox", "sign-out: ${rescue.failed} waiting files kept in the app's data folder")
            }
            session.logOut()
            if (userId != null) File(dataDir, "accounts/$userId").deleteRecursively()
        }.join()
    }

    // ---- Streaming (MED-1, MED-9, MED-10) ----

    /** A loopback URL that plays [node] while it downloads. */
    fun streamUrl(node: Node): String =
        server.urlFor(node.id, node.mime.ifBlank { FileKinds.mimeFor(node.name) }, FileKinds.extension(node.name))

    private fun openStream(key: String) = _account.value?.drive?.let { d ->
        val node = d.state.value[key] ?: throw IOException("Unknown file")
        d.open(node)
    } ?: throw IOException("Not signed in")

    /**
     * How many milliseconds after [positionMs] are already downloaded, so the player can draw the
     * downloaded range (even-bitrate estimate). 0 when unknown.
     */
    suspend fun bufferedAheadMs(node: Node, positionMs: Long, durationMs: Long): Long {
        val drive = _account.value?.drive ?: return 0
        val total = node.size
        val from = com.teragram.core.stream.BufferedSpan.byteAt(positionMs, durationMs, total)
        val bytes = runCatching { drive.bufferedBytes(node, from) }.getOrDefault(0)
        return com.teragram.core.stream.BufferedSpan.toMillis(bytes, total, durationMs)
    }

    /** Saves where playback stopped, if it moved meaningfully (synced as a small op). */
    private val lastSaved = java.util.concurrent.ConcurrentHashMap<String, Long>()

    suspend fun savePosition(node: Node, positionMs: Long, durationMs: Long) {
        val drive = _account.value?.drive ?: return
        if (kotlin.math.abs(positionMs - node.positionMs) < 15_000 && node.durationMs == durationMs) return
        // Closing a player can ask twice for the same spot; send it once.
        if (lastSaved.put(node.id, positionMs / 1000) == positionMs / 1000) return
        drive.submit(Op.Position(node.id, positionMs, durationMs, System.currentTimeMillis()))
    }

    fun close() {
        closeAccount()
        server.close()
        scope.cancel()
    }
}

/** Pictures bigger than this aren't taken as a wallpaper (a wallpaper never needs more). */
private const val MAX_WALLPAPER_BYTES = 40L * 1024 * 1024

/** The `wallpaper` setting's value for the user's own picture. */
const val CUSTOM_WALLPAPER = "custom"

package com.teragram.ui.demo

import com.teragram.core.app.AppApi
import com.teragram.core.app.DriveApi
import com.teragram.core.app.TransferApi
import com.teragram.core.drive.DriveState
import com.teragram.core.drive.DriveStatus
import com.teragram.core.drive.LoggedOp
import com.teragram.core.drive.Node
import com.teragram.core.drive.NodeIds
import com.teragram.core.drive.Op
import com.teragram.core.drive.PartRef
import com.teragram.core.settings.Settings
import com.teragram.core.telegram.MessageMedia
import com.teragram.core.transfer.Transfer
import com.teragram.core.transfer.TransferKind
import com.teragram.core.transfer.TransferStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Sample data for looking at every screen without a Telegram account: the demo window
 * (`./gradlew :app-desktop:demo`) and the screenshot renderer use it. It deliberately includes
 * worst cases (break-ui): very long and non-Latin names, a split 9 GB film, a failed transfer.
 */
object DemoData {
    private const val GB = 1024L * 1024 * 1024
    private const val MB = 1024L * 1024
    private val now = System.currentTimeMillis()
    private const val DAY = 86_400_000L
    private var msg = 1000L

    private fun file(id: String, parent: String, name: String, size: Long, daysAgo: Int, parts: Int = 1, mime: String = "") =
        Op.CreateFile(
            id, parent, name, size, mime,
            sha256 = "9a41c0d2e3f40516" + "0".repeat(48),
            parts = List(parts) { i -> PartRef(-100, ++msg, i + 1, size / parts) },
            at = now - daysAgo * DAY,
        )

    fun state(): DriveState = DriveState.replay(
        listOf(
            Op.CreateFolder("docs", "root", "Documents"),
            Op.CreateFolder("photos", "root", "Photos"),
            Op.CreateFolder("trip", "photos", "Goa trip 2025"),
            Op.CreateFolder("films", "root", "Movies", chat = DEMO_MOVIES_CHAT, post = true, lib = true),
            Op.CreateFolder("shows", "root", "Shows", chat = DEMO_SHOWS_CHAT, lib = true),
            Op.CreateFolder("empty", "root", "Empty folder"),
            Op.CreateFolder("vault", "root", "Private"),
            Op.VaultCreate("vault", com.teragram.core.drive.VaultKdf(65_536, 3, 1, "ZGVtbw=="), "demo", "demo"),
            Op.CreateFolder("long", "root", "A folder with a very long name that keeps going to see how the layout copes with it"),
            file("f1", "films", "Arrival.2016.1080p.BluRay.x264.mkv", 9 * GB + 300 * MB, 3, parts = 5, mime = "video/x-matroska"),
            file("f2", "films", "Interstellar (2014) 2160p.mkv", 38 * GB, 12, parts = 10),
            file("f3", "films", "Family wedding — full ceremony.mp4", 4 * GB, 40, parts = 2),
            file("s1", "shows", "Dark.S01E01.Secrets.1080p.mkv", 1_400 * MB, 9),
            file("s2", "shows", "Dark.S01E02.Lies.1080p.mkv", 1_350 * MB, 9),
            file("s3", "shows", "Dark.S01E03.Past.and.Present.1080p.mkv", 1_380 * MB, 9),
            file("s4", "shows", "Dark.S02E01.Beginnings.and.Endings.1080p.mkv", 1_500 * MB, 2),
            file("s5", "shows", "The.Office.US.S03E10.mkv", 350 * MB, 30),
            file("p1", "trip", "IMG_4012.HEIC", 3 * MB, 1),
            file("p2", "trip", "IMG_4013.HEIC", 4 * MB, 1),
            file("p3", "trip", "IMG_4019.jpg", 5 * MB, 1),
            file("p4", "photos", "Screenshot 2026-11-28 at 21.04.11.png", 900_000, 3),
            file("p5", "photos", "পরিবারের ছবি — Durga Puja.jpg", 6 * MB, 50),
            file("d1", "docs", "Passport scan.pdf", 2 * MB, 100),
            file("d2", "docs", "Tax return 2025–26 final FINAL (2).pdf", 800_000, 20),
            file("d3", "docs", "بطاقة الهوية.pdf", 1 * MB, 60),
            file("d4", "docs", "notes.md", 4_000, 5),
            file("d6", "docs", "Poster final v3.psd", 180 * MB, 4),
            file("d7", "docs", "Brand guide 2026.ai", 24 * MB, 7),
            file("d8", "docs", "logo-mark.svg", 6_000, 2),
            file("d9", "docs", "FontPack-3-0-2.zip", 7_500_000, 1),
            file("d5", "docs", "Project backup 2026-11.zip", 14 * GB, 6, parts = 4),
            file("r1", "root", "Read me first.txt", 2_000, 0),
            file("t1", "docs", "Old invoice.pdf", 300_000, 200),
            Op.Trash("t1", now - DAY),
            Op.Star("d1", true),
            Op.Position("f1", ms = 52 * 60_000, dur = 116 * 60_000, at = now - 3_600_000),
            Op.Position("s1", ms = 59 * 60_000, dur = 60 * 60_000, at = now - 2 * DAY),
            Op.Position("s2", ms = 21 * 60_000, dur = 58 * 60_000, at = now - DAY),
        ).mapIndexed { i, op -> LoggedOp(i + 1L, op) },
    )

    /**
     * break-ui for Home: a folder name near the 255-character limit, a one-letter name, Arabic and
     * Cyrillic names, a folder holding 1,284 files, a chain 12 folders deep, a 1.2 TB backup, a
     * 10-hour recording half watched, a zero-byte file, and 600 empty folders for the tree.
     */
    fun worstState(): DriveState {
        val ops = ArrayList<Op>()
        val longName = "Kozhikode family wedding — haldi, mehendi, sangeet, ceremony and reception — every camera (Canon R6, Sony A7 IV, two iPhones, the drone) — raw files and the edits Anjali sent back in January"
        ops += Op.CreateFolder("w-long", "root", longName, lib = true)
        ops += file("wl1", "w-long", "DSC09876.JPG", 12 * MB, 0)
        ops += file("wl2", "w-long", "2026-12-01 Reception — full uncut recording from the balcony camera (part 3 of 7).mp4", 61 * GB, 0, parts = 31)
        ops += Op.Position("wl2", ms = 5 * 3_600_000L, dur = 10 * 3_600_000L + 4 * 60_000, at = now)
        ops += Op.CreateFolder("w-j", "root", "J")
        ops += file("wj1", "w-j", "IMG_0001.HEIC", 3 * MB, 1)
        ops += Op.CreateFolder("w-ar", "root", "صور العائلة في دبي ٢٠٢٦")
        ops += file("wa1", "w-ar", "صورة جماعية بعد العشاء في بيت جدتي.jpg", 4 * MB, 1)
        ops += file("wa2", "w-ar", "IMG_7781.jpg", 4 * MB, 2)
        ops += Op.CreateFolder("w-ru", "root", "Отчёты для налоговой инспекции")
        repeat(1284) { i -> ops += file("wr$i", "w-ru", "Счёт-фактура № ${10_000 + i}.pdf", 180_000, 3 + i % 40) }
        var parent = "root"
        for (level in 1..12) {
            val id = "w-deep$level"
            ops += Op.CreateFolder(id, parent, if (level == 1) "Archive" else "Level $level — ${2014 + level}")
            parent = id
        }
        ops += file("wd1", parent, "IMG_20141224_235959_HDR_PORTRAIT_BOKEH_FINAL_EDIT_v3.jpg", 8 * MB, 2)
        ops += file("wt1", "root", "Full disk backup — MacBook Pro (2021) — before reinstalling macOS.dmg", 1_200 * GB, 0, parts = 600)
        ops += file("wt2", "root", "Annual_Report_2025_Consolidated_Financial_Statements_and_Notes_to_the_Accounts_FINAL_signed_v12.pdf", 31 * MB, 0)
        ops += file("wt3", "root", "empty.txt", 0, 0)
        ops += file("wt4", "w-deep12", "تقرير الربع الثالث.docx", 2 * MB, 1)
        repeat(600) { i -> ops += Op.CreateFolder("w-many$i", "root", "Folder ${(i + 1).toString().padStart(3, '0')}") }
        ops += Op.Star("wt2", true)
        return DriveState.replay(ops.mapIndexed { i, op -> LoggedOp(i + 1L, op) })
    }

    /** break-ui for Home: one folder holding one photo, so every count reads 1. */
    fun oneState(): DriveState = DriveState.replay(
        listOf(Op.CreateFolder("o1", "root", "Notes"), file("o2", "o1", "IMG_0001.HEIC", 3 * MB, 0)).mapIndexed { i, op -> LoggedOp(i + 1L, op) },
    )

    /** break-ui: a queue far longer than anyone expects, to stress badges and counts. */
    fun manyTransfers(): List<Transfer> = List(128) { i ->
        Transfer("m$i", TransferKind.Upload, "IMG_${6000 + i}.HEIC", 3 * MB, if (i == 0) TransferStatus.Running else TransferStatus.Queued, done = if (i == 0) MB else 0, createdAt = now)
    } + transfers()

    /** What the demo Vault holds once "unlocked" (the passphrase in the demo is "demo"). */
    fun vaultOps(): List<Op> = listOf(
        Op.CreateFolder("vdocs", "vault", "Identity"),
        file("v1", "vdocs", "Passport scan.pdf", 2 * MB, 30).copy(k = "ZGVtbw=="),
        file("v2", "vault", "Bank statements 2026.zip", 48 * MB, 4).copy(k = "ZGVtbw=="),
        file("v3", "vault", "Medical report — Dec 2026.pdf", 900_000, 1).copy(k = "ZGVtbw=="),
    )

    fun transfers(): List<Transfer> = listOf(
        Transfer("u1", TransferKind.Upload, "Family wedding — raw footage.mov", 18 * GB, TransferStatus.Running, done = 7 * GB, createdAt = now),
        Transfer("u2", TransferKind.Upload, "IMG_5001.HEIC", 3 * MB, TransferStatus.Queued, createdAt = now),
        Transfer("d1", TransferKind.Download, "Passport scan.pdf", 2 * MB, TransferStatus.Done, done = 2 * MB, createdAt = now - 60_000, deliveredTo = "/tmp/x.pdf"),
        Transfer("u3", TransferKind.Upload, "a-file-with-an-extremely-long-name-that-should-be-truncated-in-the-middle-not-the-end.mp4", 700 * MB, TransferStatus.Failed, done = 120 * MB, error = "Telegram asked us to wait 40 s. Retry to continue.", createdAt = now - 120_000),
    )
}

class DemoApp(updateAvailable: Boolean = false) : AppApi {
    private val _settings = MutableStateFlow(Settings())
    override val settings: StateFlow<Settings> = _settings.asStateFlow()
    override fun updateSettings(change: (Settings) -> Settings) { _settings.value = change(_settings.value) }
    override val accountName: StateFlow<String> = MutableStateFlow("Demo account")
    override suspend fun signOut() {}
    override val backupsAvailable = true
    // D-050: the Settings group as it looks with a mounted drive and two copies waiting (no server in the demo).
    override val networkDriveAvailable = true
    // Shipped builds carry the app's own TMDB key (D-053), so the demo shows that version of Settings.
    override val tmdbBuiltIn = true
    override val networkDrive: StateFlow<com.teragram.core.dav.DriveAddress?> = MutableStateFlow(com.teragram.core.dav.DriveAddress("demo", "demo", "demo"))
    override val networkDriveWaiting: StateFlow<Int> = MutableStateFlow(2)
    override val backups: StateFlow<List<com.teragram.core.backup.BackupRule>> = MutableStateFlow(
        listOf(
            com.teragram.core.backup.BackupRule("b1", "/Users/demo/Documents/Work", "docs", files = List(214) { "f$it" to com.teragram.core.backup.BackedUp(1, 1, "x") }.toMap(), lastPassAt = System.currentTimeMillis() - 120_000),
            com.teragram.core.backup.BackupRule("b2", "/Volumes/Camera/DCIM", "photos", paused = true, problem = "Paused: 312 of 480 files were removed from the folder. Check it, then resume to remove them from the Drive too.", problemText = com.teragram.core.UserText(com.teragram.core.backup.BackupService.GUARD_KEY, listOf("312", "480"), "Paused: 312 of 480 files were removed."), files = emptyMap()),
        ),
    )
    override suspend fun addBackup(folder: File) = true
    override suspend fun setBackupPaused(id: String, paused: Boolean) {}
    override suspend fun allowBackupRemovals(id: String) {}
    override suspend fun removeBackup(id: String) {}
    override suspend fun exportLogs(): String? = "/tmp/teragram-logs.txt"
    override suspend fun decryptV1(passphrase: CharArray, onProgress: (Int, Int) -> Unit) = com.teragram.core.v1.V1DecryptResult(12, 0, 1, 0)
    override val updatesConfigured = true
    override val update: StateFlow<com.teragram.core.update.ReleaseInfo?> = MutableStateFlow(
        if (updateAvailable) com.teragram.core.update.ReleaseInfo("1.1.0", "https://github.com/demo/teragram/releases/tag/v1.1.0", "Faster thumbnails and Vault sharing.") else null,
    )
    override suspend fun checkForUpdates(): Boolean? = true
}

const val DEMO_MOVIES_CHAT = -1001L
const val DEMO_SHOWS_CHAT = -1002L

/** [videoFrames] false: videos come without a frame, like a file Telegram stored as a plain document. */
class DemoDrive(initial: DriveState = DemoData.state(), pendingOps: Int = 0, vaultOpen: Boolean = false, private val videoFrames: Boolean = true) : DriveApi {
    private val _state = MutableStateFlow(initial)
    override val status: StateFlow<DriveStatus> = MutableStateFlow(DriveStatus.Ready)
    override val state: StateFlow<DriveState> = _state.asStateFlow()
    override val pending: StateFlow<Int> = MutableStateFlow(pendingOps)
    private var next = 10_000L
    override suspend fun connect(create: Boolean) {}
    override suspend fun submit(op: Op): Boolean { _state.value = _state.value.apply(LoggedOp(next++, op)); return true }
    override suspend fun retryPending() = 0
    override suspend fun deleteForever(nodeId: String) = submit(Op.Purge(nodeId))
    override suspend fun importSavedMessages(onProgress: (Int) -> Unit): Int {
        submit(Op.CreateFile(NodeIds.new(), "root", "Forwarded clip.mp4", 80L * 1024 * 1024, "video/mp4", parts = listOf(PartRef(1, 1, 1, 1)), linked = true, at = System.currentTimeMillis()))
        return 1
    }
    override suspend fun importV1(onProgress: (Int) -> Unit) = com.teragram.core.app.ImportResult(0, 0, 0)

    override suspend fun createFolder(parentId: String, name: String): String? {
        val id = NodeIds.new()
        val chat = if (parentId == DriveState.ROOT) -next else 0L
        submit(Op.CreateFolder(id, parentId, name, chat = chat, post = chat != 0L))
        return id
    }

    override suspend fun linkableChannels(): List<com.teragram.core.telegram.ChannelInfo> = listOf(
        com.teragram.core.telegram.ChannelInfo(DEMO_MOVIES_CHAT, "Movies [TG]", 1, creator = true),
        com.teragram.core.telegram.ChannelInfo(DEMO_SHOWS_CHAT, "Shows", 3, creator = false),
        com.teragram.core.telegram.ChannelInfo(-1003, "Classic cinema archive", 1, creator = true),
        com.teragram.core.telegram.ChannelInfo(-1005, "Tax papers [TD]", 1, creator = true, v1 = true),
        com.teragram.core.telegram.ChannelInfo(-1004, "Malayalam New Releases HD — official channel for every weekly release, trailers and songs", 1_284_311, creator = false),
    )

    override suspend fun linkChannel(chatId: Long, library: Boolean): String? {
        _state.value.boundChats()[chatId]?.let { id -> if (library) submit(Op.Library(id, true)); return id }
        val channel = linkableChannels().firstOrNull { it.chatId == chatId } ?: return null
        val id = NodeIds.new()
        submit(Op.CreateFolder(id, DriveState.ROOT, com.teragram.core.telegram.ChannelNames.folderName(channel.title), chat = chatId, post = channel.creator, lib = library))
        submit(Op.CreateFile(NodeIds.new(), id, "Nayakan (1987).mkv", 3L * 1024 * 1024 * 1024, "video/x-matroska", parts = listOf(PartRef(chatId, 1, 1, 1)), linked = true, at = System.currentTimeMillis()))
        return id
    }
    // Made-up thumbnails, so pictures and their shapes show in the demo and the renders.
    private val thumbs = java.util.concurrent.ConcurrentHashMap<Int, Triple<Int, Int, Int>>()

    override suspend fun media(node: Node): MessageMedia? {
        val kind = com.teragram.core.media.FileKinds.of(node.name, node.mime, node.folder)
        // PDF, PSD and AI get a made-up picture too, as the app makes them from the file (D-064).
        val tagged = com.teragram.core.media.FileKinds.typeTag(node.name) != null
        if (kind != com.teragram.core.media.FileKind.Image && kind != com.teragram.core.media.FileKind.Video && !tagged || node.encrypted) return null
        if (kind == com.teragram.core.media.FileKind.Video && !videoFrames) return null
        val (w, h) = DemoImages.shape(node.id, kind == com.teragram.core.media.FileKind.Video)
        val fileId = (node.id.hashCode() and 0x7fffffff) % 1_000_000 + 1
        thumbs[fileId] = Triple(node.id.hashCode(), w, h)
        return MessageMedia(1, 1, fileId, node.size, node.name, node.mime, node.addedAt, width = w * 6, height = h * 6, durationSec = (node.durationMs / 1000).toInt(), thumbnailFileId = fileId)
    }

    override suspend fun downloadSmall(fileId: Int): String? = thumbs[fileId]?.let { (seed, w, h) -> DemoImages.file(seed, w, h).absolutePath }
    override suspend fun cacheSize() = 1_234L * 1024 * 1024
    private val _pins = MutableStateFlow(setOf("s1", "s2", "trip"))
    override val pins: StateFlow<Set<String>> = _pins.asStateFlow()
    private val _offline = MutableStateFlow(setOf("s1", "p1", "p2"))
    override val offline: StateFlow<Set<String>> = _offline.asStateFlow()
    override fun setPinned(nodeId: String, pinned: Boolean) { _pins.value = if (pinned) _pins.value + nodeId else _pins.value - nodeId }
    override fun offlinePath(node: Node): String? = null
    override suspend fun offlineBytes() = 1_408L * 1024 * 1024
    override suspend fun clearOffline() { _pins.value = emptySet(); _offline.value = emptySet() }
    private val _unlocked = MutableStateFlow(if (vaultOpen) setOf("vault") else emptySet())

    init {
        if (vaultOpen) _state.value = com.teragram.core.drive.VaultMerge.merge(_state.value, "vault", DemoData.vaultOps())
    }
    override val unlockedVaults: StateFlow<Set<String>> = _unlocked.asStateFlow()
    override suspend fun createVault(folderId: String, passphrase: CharArray): String? {
        submit(Op.VaultCreate(folderId, com.teragram.core.drive.VaultKdf(65_536, 3, 1, "ZGVtbw=="), "demo", "demo"))
        _unlocked.value = _unlocked.value + folderId
        return "abcd-efgh-ijkl-mnop-qrst-uvwx-yz23-4567-abcd-efgh-ijkl-mnop-qrst-uvw"
    }
    override suspend fun unlockVault(vaultId: String, passphrase: CharArray): Boolean {
        val ok = passphrase.concatToString() == "demo"
        if (ok) {
            _state.value = com.teragram.core.drive.VaultMerge.merge(_state.value, vaultId, DemoData.vaultOps())
            _unlocked.value = _unlocked.value + vaultId
        }
        return ok
    }
    override suspend fun unlockVaultWithRecovery(vaultId: String, recoveryText: String) = false
    override suspend fun changeVaultPassphrase(vaultId: String, passphrase: CharArray) = true
    override fun lockVault(vaultId: String) {
        val s = _state.value
        _state.value = s.copy(nodes = s.nodes.filterKeys { it == vaultId || !s.isAncestorOrSelf(vaultId, it) })
        _unlocked.value = _unlocked.value - vaultId
    }
    override fun touchVault() {}
    override suspend fun readSmall(node: Node, limit: Long): ByteArray? = null
    override suspend fun trimCache(limitBytes: Long) {}
}

class DemoTransfers(initial: List<Transfer> = DemoData.transfers()) : TransferApi {
    private val _items = MutableStateFlow(initial)
    override val items: StateFlow<List<Transfer>> = _items.asStateFlow()
    override suspend fun upload(paths: List<File>, folderId: String, deleteSourcesAfter: Boolean) {
        _items.value = _items.value + paths.map { Transfer(NodeIds.new(), TransferKind.Upload, it.name, it.length(), createdAt = System.currentTimeMillis()) }
    }
    override suspend fun download(node: Node, offline: Boolean) {
        _items.value = _items.value + Transfer(NodeIds.new(), TransferKind.Download, node.name, node.size, createdAt = System.currentTimeMillis(), offline = offline)
    }
    private fun set(id: String, s: TransferStatus) { _items.value = _items.value.map { if (it.id == id) it.copy(status = s) else it } }
    override suspend fun pause(id: String) = set(id, TransferStatus.Paused)
    override suspend fun resume(id: String) = set(id, TransferStatus.Queued)
    override suspend fun cancel(id: String) = set(id, TransferStatus.Cancelled)
    override suspend fun clearFinished() { _items.value = _items.value.filter { it.active || it.status == TransferStatus.Paused } }
}

package com.teragram.core.app

import com.teragram.core.drive.DriveState
import com.teragram.core.drive.DriveStatus
import com.teragram.core.drive.Node
import com.teragram.core.drive.Op
import com.teragram.core.settings.Settings
import com.teragram.core.telegram.MessageMedia
import com.teragram.core.transfer.Transfer
import kotlinx.coroutines.flow.StateFlow
import java.io.File

/**
 * What the screens need from the Drive. `DriveService` implements it over Telegram; the demo
 * (sample data, no account) implements it in memory, so every screen can be seen and tested.
 */
interface DriveApi {
    val status: StateFlow<DriveStatus>
    val state: StateFlow<DriveState>
    val pending: StateFlow<Int>
    suspend fun connect(create: Boolean)
    suspend fun submit(op: Op): Boolean
    suspend fun retryPending(): Int
    suspend fun deleteForever(nodeId: String): Boolean
    suspend fun importSavedMessages(onProgress: (Int) -> Unit = {}): Int
    suspend fun importV1(onProgress: (Int) -> Unit = {}): ImportResult
    /** Makes a folder; a top-level one gets its own Telegram channel (D-040). Returns its ID. */
    suspend fun createFolder(parentId: String, name: String): String?
    /** Channels this account could show as folders (D-040). */
    suspend fun linkableChannels(): List<com.teragram.core.telegram.ChannelInfo>
    /** Shows a channel as a folder, in the Media library too when [library]. Returns the folder's ID. */
    suspend fun linkChannel(chatId: Long, library: Boolean): String?
    suspend fun media(node: Node): MessageMedia?
    /** Downloads a small file (a thumbnail or photo) fully; returns its local path. */
    suspend fun downloadSmall(fileId: Int): String?
    suspend fun cacheSize(): Long
    suspend fun trimCache(limitBytes: Long)

    // ---- Offline pins (OFF-2), per device ----
    /** Files and folders pinned on this device. */
    val pins: StateFlow<Set<String>>
    /** Files with a complete copy on this device. */
    val offline: StateFlow<Set<String>>
    fun setPinned(nodeId: String, pinned: Boolean)
    /** The local path of [node]'s offline copy, or null. */
    fun offlinePath(node: Node): String?
    /** Bytes the offline copies use on this device. */
    suspend fun offlineBytes(): Long
    /** Unpins everything and deletes the offline copies (they stay in Telegram). */
    suspend fun clearOffline()

    // ---- Vault (VLT-1…5) ----
    /** Vault folders unlocked right now (keys in memory only). */
    val unlockedVaults: StateFlow<Set<String>>
    /** Makes the empty folder a Vault; returns the recovery key to show once, or null. */
    suspend fun createVault(folderId: String, passphrase: CharArray): String?
    suspend fun unlockVault(vaultId: String, passphrase: CharArray): Boolean
    suspend fun unlockVaultWithRecovery(vaultId: String, recoveryText: String): Boolean
    suspend fun changeVaultPassphrase(vaultId: String, passphrase: CharArray): Boolean
    fun lockVault(vaultId: String)
    /** Marks the Vault as in use, so auto-lock waits (VLT-5). */
    fun touchVault()
    /**
     * A small file's bytes for an in-app preview (text, photos): from the offline copy or Telegram,
     * decrypted in memory for Vault files. Null if it can't be read or is over [limit].
     */
    suspend fun readSmall(node: Node, limit: Long): ByteArray?
    /**
     * The first [count] bytes of a file of any size (D-064): only that much is fetched from
     * Telegram. Vault files are decrypted in memory. Null if it can't be read.
     */
    suspend fun readHead(node: Node, count: Int): ByteArray? = null
}

/** What an import added: files, source folders, and encrypted v1 files left out. */
data class ImportResult(val added: Int, val folders: Int, val skippedEncrypted: Int)

/** What the screens need from transfers (TransferQueue, or the demo). */
interface TransferApi {
    val items: StateFlow<List<Transfer>>
    suspend fun upload(paths: List<File>, folderId: String, deleteSourcesAfter: Boolean = false)
    /** Downloads [node] to the Downloads folder, or as an offline copy when [offline]. */
    suspend fun download(node: Node, offline: Boolean = false)
    suspend fun pause(id: String)
    suspend fun resume(id: String)
    suspend fun cancel(id: String)
    suspend fun clearFinished()
}

/** App-wide things the screens use (TeragramCore, or the demo). */
interface AppApi {
    val settings: StateFlow<Settings>
    fun updateSettings(change: (Settings) -> Settings)
    /** The signed-in account's name, for Settings. */
    val accountName: StateFlow<String>
    suspend fun signOut()

    // ---- Folder backup (SYN-1, SYN-3), desktop ----
    val backupsAvailable: Boolean
    val backups: StateFlow<List<com.teragram.core.backup.BackupRule>>
    suspend fun addBackup(folder: File): Boolean
    suspend fun setBackupPaused(id: String, paused: Boolean)
    /** After the mass-delete guard paused a backup: remove the files from the Drive too, this once. */
    suspend fun allowBackupRemovals(id: String)
    suspend fun removeBackup(id: String)

    // ---- Network drive (D-050), desktop ----
    val networkDriveAvailable: Boolean get() = false
    /** The address to mount while the network drive is on and the Drive is open; null otherwise. */
    val networkDrive: StateFlow<com.teragram.core.dav.DriveAddress?> get() = kotlinx.coroutines.flow.MutableStateFlow(null)
    /** Files copied in through the network drive that are waiting for or in upload. */
    val networkDriveWaiting: StateFlow<Int> get() = kotlinx.coroutines.flow.MutableStateFlow(0)

    /** The user's own wallpaper picture, copied into the app's folder (owner, 2026-12-16); null when none. */
    val customWallpaper: StateFlow<File?> get() = kotlinx.coroutines.flow.MutableStateFlow(null)
    /** Copies [source] in as the wallpaper and selects it. False if it can't be read or is too big. */
    suspend fun setCustomWallpaper(source: File): Boolean = false

    /** Whether this build carries its own TMDB key, so posters need no key from the user (D-053). */
    val tmdbBuiltIn: Boolean get() = false

    /** TMDB pictures for a title, when the user turned posters on (MED-11); null otherwise or offline. */
    suspend fun tmdbArt(title: String, year: Int?, show: Boolean): com.teragram.core.media.TmdbArt? = null
    /** A TMDB image's bytes ("w500" posters, "w1280" backdrops). */
    suspend fun tmdbImage(path: String, size: String): ByteArray? = null

    /** Saves the app's log (no names, numbers or keys) to Downloads; returns where, or null (APP-3). */
    suspend fun exportLogs(): String?

    /** Decrypts Teragram v1's encrypted files with the v1 passphrase and uploads them again (IMP-4). Null if signed out. */
    suspend fun decryptV1(passphrase: CharArray, onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }): com.teragram.core.v1.V1DecryptResult?

    // ---- Updates ----
    /** False when this build has no release source configured. */
    val updatesConfigured: Boolean
    /** A newer release, once a check found one. */
    val update: StateFlow<com.teragram.core.update.ReleaseInfo?>
    /** Checks now: true = newer release found, false = up to date, null = the check failed. */
    suspend fun checkForUpdates(): Boolean?
}

package com.teragram.core.settings

import kotlinx.serialization.Serializable

/** What the user can change in Settings (PRD §6.11). Stored per device. */
@Serializable
data class Settings(
    /** "system", "light" or "dark" (APP-1). */
    val appearance: String = "system",
    /** Where downloads go on desktop; empty = the system Downloads folder (TRF-7). */
    val downloadFolder: String = "",
    /** Telegram's streaming and preview cache limit on this device (OFF-1). */
    val cacheLimitMb: Int = 5_120,
    /** Uploads and downloads at the same time (TRF-10). */
    val parallelTransfers: Int = 3,
    /** Android: "ask", "never" or "allow" transfers on mobile data (TRF-9). */
    val mobileData: String = "allow",
    /** Drive view: "list" or "grid". */
    val driveLayout: String = "list",
    /** Folder ids shown in Photos; empty = every folder (PHO-1). */
    val photoFolders: List<String> = emptyList(),
    /** Next episode starts by itself after a countdown (MED-7). */
    val autoplayNext: Boolean = true,
    /** Vaults lock after this many minutes without use (VLT-5). */
    val vaultAutoLockMinutes: Int = 5,
    /** Ask GitHub once a day whether a newer release exists (only when the build names a repo). */
    val checkUpdates: Boolean = true,
    val lastUpdateCheck: Long = 0,
)

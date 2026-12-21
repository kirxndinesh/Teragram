package com.teragram.core.settings

import kotlinx.serialization.Serializable

/** What the user can change in Settings (PRD §6.11). Stored per device. */
@Serializable
data class Settings(
    /** "system", "light" or "dark" (APP-1). Unused while the app is dark only (D-037); kept so old settings files still read. */
    val appearance: String = "system",
    /** The home screen's wallpaper: ember, dusk, tide, moss, dune or graphite (D-037). */
    val wallpaper: String = "ember",
    /** The one photo the Home Photos card shows (a node id); empty = a slideshow of the newest (owner, 2026-12-16). */
    val homePhoto: String = "",
    /** Where downloads go on desktop; empty = the system Downloads folder (TRF-7). */
    val downloadFolder: String = "",
    /** Telegram's streaming and preview cache limit on this device (OFF-1). */
    val cacheLimitMb: Int = 5_120,
    /** Uploads and downloads at the same time (TRF-10). */
    val parallelTransfers: Int = 3,
    /** Android: "ask", "never" or "allow" transfers on mobile data (TRF-9). */
    val mobileData: String = "allow",
    /** Drive view: "list" or "grid". */
    val driveLayout: String = "grid",
    /** Drive sort: "name", "date", "size" or "kind" (Space's Files sort, D-038). */
    val driveSort: String = "name",
    /** Drive sort direction: true for descending. */
    val driveSortDesc: Boolean = false,
    /** Folder ids shown in Photos; empty = every folder (PHO-1). */
    val photoFolders: List<String> = emptyList(),
    /** Folder ids whose pictures stay out of Photos (D-044). */
    val photoHiddenFolders: List<String> = emptyList(),
    /** Next episode starts by itself after a countdown (MED-7). */
    val autoplayNext: Boolean = true,
    /** Vaults lock after this many minutes without use (VLT-5). */
    val vaultAutoLockMinutes: Int = 5,
    /** Ask GitHub once a day whether a newer release exists (only when the build names a repo). */
    val checkUpdates: Boolean = true,
    val lastUpdateCheck: Long = 0,
    /** No longer used (D-062): TMDB's key is built into the app. Kept so older settings files still read. */
    val tmdbKey: String = "",
    /** Posters from TMDB on or off; only titles and years are sent (D-053). */
    val tmdbPosters: Boolean = true,
    /** Desktop: the Drive mounted in Finder / File Explorer as a network drive (D-050). */
    val networkDrive: Boolean = true,
    /** The one-time tip about the Teragram folder in Finder was shown (D-050). */
    val networkDriveTipShown: Boolean = false,
    /** Mac: no Dock icon; Teragram lives in the menu bar, and closing its window keeps it there (D-067). */
    val hideFromDock: Boolean = false,
)

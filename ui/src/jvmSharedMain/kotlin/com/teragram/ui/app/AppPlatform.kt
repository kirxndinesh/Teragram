package com.teragram.ui.app

import com.teragram.core.drive.Node
import java.io.File

/** What each app (desktop, Android) provides to the shared screens. */
interface AppPlatform {
    val isDesktop: Boolean

    /** Lets the user pick files to upload. Android copies content:// files into the cache first. */
    fun pickFiles(onPicked: (files: List<File>, deleteAfterUpload: Boolean) -> Unit)

    /** Lets the user pick a whole folder to upload (desktop). Null when the platform can't. */
    val pickFolder: ((onPicked: (File) -> Unit) -> Unit)?

    /** Plays a video in the platform player. */
    fun play(node: Node)

    /** Opens a finished download with the system's default app (PRV-3). */
    fun openDownloaded(location: String)

    /** Shows the downloads folder. */
    fun showDownloads()

    /** Opens the Drive's network drive in Finder, mounting it again if it was ejected (D-050). */
    fun revealNetworkDrive(address: com.teragram.core.dav.DriveAddress) {}

    /** True where the app can leave the Dock and live in the menu bar alone (a Mac, D-067). */
    val canHideFromDock: Boolean get() = false

    /** Opens a web link in the browser (licences, my.telegram.org). */
    fun openLink(url: String)

    val appVersion: String

    /**
     * Android's system Back (and predictive Back): while [enabled], Back calls [onBack] instead of
     * leaving the app. Desktop has no system Back, so the default does nothing.
     */
    @androidx.compose.runtime.Composable
    fun BackHandler(enabled: Boolean, onBack: () -> Unit) {}

    /** Opens a downloaded PDF for page rendering, or null when the platform can't (PRV-4). */
    fun openPdf(path: String): PdfPages? = null

    /**
     * A picture of the file at [path] made by the system's own image tools, for formats the app
     * can't decode itself (HEIC on a Mac, D-064). At most [maxPx] on its longer side; null if it can't.
     */
    fun systemPicture(path: String, maxPx: Int): androidx.compose.ui.graphics.ImageBitmap? = null
}

/** The running app's platform, for parts too deep to be handed it (thumbnails, D-064). */
val LocalAppPlatform = androidx.compose.runtime.staticCompositionLocalOf<AppPlatform?> { null }

/** A PDF opened for preview. Rendering runs off the main thread; close it when done. */
interface PdfPages : AutoCloseable {
    val pageCount: Int

    /** Page [index] as an image [widthPx] wide, or null if the page can't be drawn. */
    fun render(index: Int, widthPx: Int): androidx.compose.ui.graphics.ImageBitmap?
}

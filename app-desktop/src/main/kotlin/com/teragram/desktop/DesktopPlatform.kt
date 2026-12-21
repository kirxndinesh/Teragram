package com.teragram.desktop

import com.teragram.core.drive.Node
import com.teragram.core.media.FileKind
import com.teragram.core.telegram.TelegramFiles
import com.teragram.core.transfer.TransferPlatform
import com.teragram.ui.app.AppPlatform
import com.teragram.ui.res.*
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import javax.swing.JFileChooser
import javax.swing.SwingUtilities

/** Desktop file handling for transfers: Downloads folder and image thumbnails. */
class DesktopTransferPlatform(private val downloadFolder: () -> String) : TransferPlatform {
    fun downloadsDir(): File = downloadFolder().takeIf { it.isNotBlank() }?.let(::File)
        ?: File(System.getProperty("user.home"), "Downloads")

    override fun deliver(file: File, name: String, mime: String): String {
        val dir = downloadsDir().apply { mkdirs() }
        val safe = name.replace(Regex("""[\\/:*?"<>|\u0000-\u001f]"""), "_").trim().trimStart('.').ifEmpty { "download" }
        var target = File(dir, safe)
        var i = 1
        val base = safe.substringBeforeLast('.', safe)
        val ext = safe.substringAfterLast('.', "").let { if (it.isEmpty() || it == safe) "" else ".$it" }
        while (target.exists()) target = File(dir, "$base (${i++})$ext")
        Files.move(file.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        return target.absolutePath
    }

    /** A ≤ 320 px JPEG thumbnail: images via Skia, videos via FFmpeg when it is installed. */
    override fun thumbnail(source: File, kind: FileKind, out: File): TelegramFiles.Thumb? {
        if (kind == FileKind.Video) return videoFrame(source, out)
        if (kind != FileKind.Image || source.length() > 60L * 1024 * 1024) return null
        val img = runCatching { Image.makeFromEncoded(source.readBytes()) }.getOrNull() ?: return null
        val scale = minOf(1f, 320f / maxOf(img.width, img.height))
        val w = (img.width * scale).toInt().coerceAtLeast(1)
        val h = (img.height * scale).toInt().coerceAtLeast(1)
        val surface = Surface.makeRasterN32Premul(w, h)
        surface.canvas.drawImageRect(img, Rect.makeWH(w.toFloat(), h.toFloat()))
        val data = surface.makeImageSnapshot().encodeToData(EncodedImageFormat.JPEG, 85) ?: return null
        out.parentFile?.mkdirs()
        out.writeBytes(data.bytes)
        return TelegramFiles.Thumb(out.absolutePath, w, h)
    }

    /** A frame 2 s in, via the user's own FFmpeg (nothing GPL is shipped). Null without FFmpeg. */
    private fun videoFrame(source: File, out: File): TelegramFiles.Thumb? {
        val ffmpeg = ffmpeg ?: return null
        out.parentFile?.mkdirs()
        val process = ProcessBuilder(
            ffmpeg, "-hide_banner", "-loglevel", "error", "-ss", "2", "-i", source.absolutePath,
            "-frames:v", "1", "-vf", "scale='min(320,iw)':-2", "-q:v", "4", "-y", out.absolutePath,
        ).redirectErrorStream(true).start()
        process.inputStream.readAllBytes()
        if (!process.waitFor(20, java.util.concurrent.TimeUnit.SECONDS)) { process.destroyForcibly(); return null }
        if (process.exitValue() != 0 || !out.isFile) return null
        val img = runCatching { Image.makeFromEncoded(out.readBytes()) }.getOrNull() ?: return null
        return TelegramFiles.Thumb(out.absolutePath, img.width, img.height)
    }

    private val ffmpeg: String? by lazy {
        // Apps opened from Finder get a minimal PATH, so also look where Homebrew installs it.
        val dirs = System.getenv("PATH").orEmpty().split(File.pathSeparator).filter { it.isNotBlank() } + listOf("/opt/homebrew/bin", "/usr/local/bin")
        val candidates = dirs.flatMap { listOf(File(it, "ffmpeg"), File(it, "ffmpeg.exe")) }
        candidates.firstOrNull { it.isFile && it.canExecute() }?.absolutePath
    }
}

/** Desktop hooks for the shared screens. */
class DesktopAppPlatform(
    private val transfers: DesktopTransferPlatform,
    private val onPlay: (Node) -> Unit,
    override val appVersion: String,
) : AppPlatform {
    override val isDesktop = true
    private val mac = System.getProperty("os.name").lowercase().contains("mac")
    override val canHideFromDock get() = mac

    override fun pickFiles(onPicked: (files: List<File>, deleteAfterUpload: Boolean) -> Unit) {
        val title = runBlocking { getString(Res.string.desktop_dialog_upload_files) }
        SwingUtilities.invokeLater {
            val dialog = FileDialog(null as Frame?, title, FileDialog.LOAD).apply { isMultipleMode = true }
            dialog.isVisible = true
            val files = dialog.files.orEmpty().toList()
            if (files.isNotEmpty()) onPicked(files, false)
        }
    }

    override val pickFolder: ((onPicked: (File) -> Unit) -> Unit) = { onPicked ->
        val title = runBlocking { getString(Res.string.desktop_dialog_upload_folder) }
        SwingUtilities.invokeLater {
            if (mac) {
                System.setProperty("apple.awt.fileDialogForDirectories", "true")
                val dialog = FileDialog(null as Frame?, title, FileDialog.LOAD)
                dialog.isVisible = true
                System.setProperty("apple.awt.fileDialogForDirectories", "false")
                val dir = dialog.file?.let { File(dialog.directory, it) }
                if (dir != null && dir.isDirectory) onPicked(dir)
            } else {
                val chooser = JFileChooser().apply { fileSelectionMode = JFileChooser.DIRECTORIES_ONLY; dialogTitle = title }
                if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) onPicked(chooser.selectedFile)
            }
        }
    }

    override fun play(node: Node) = onPlay(node)

    override fun openDownloaded(location: String) {
        runCatching { Desktop.getDesktop().open(File(location)) }
    }

    override fun showDownloads() {
        runCatching { Desktop.getDesktop().open(transfers.downloadsDir().apply { mkdirs() }) }
    }

    override fun revealNetworkDrive(address: com.teragram.core.dav.DriveAddress) {
        Thread({ if (NetworkDriveMount.mount(address) != null) NetworkDriveMount.reveal(address.url) }, "teragram-reveal-drive").apply { isDaemon = true }.start()
    }

    override fun openLink(url: String) {
        if (url.startsWith("https://")) runCatching { Desktop.getDesktop().browse(URI(url)) }
    }

    override fun openPdf(path: String) = DesktopPdf.open(path)

    override fun systemPicture(path: String, maxPx: Int) = SystemPicture.make(path, maxPx)
}

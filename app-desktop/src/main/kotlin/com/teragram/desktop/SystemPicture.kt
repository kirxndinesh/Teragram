package com.teragram.desktop

import androidx.compose.ui.graphics.ImageBitmap
import com.teragram.ui.platform.decodeImageBitmap
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Pictures of formats Skia can't decode (HEIC), made by macOS's own `sips` (D-064). The input is a
 * file in TDLib's cache, passed as one argument, never through a shell. The JPEG goes to an
 * owner-only temporary file that is deleted at once. Windows has no built-in tool for this: null.
 */
object SystemPicture {
    private val isMac = System.getProperty("os.name").orEmpty().startsWith("Mac")
    private const val SIPS = "/usr/bin/sips"
    private const val TIMEOUT_S = 20L

    fun make(path: String, maxPx: Int): ImageBitmap? {
        if (!isMac || !File(SIPS).canExecute() || !File(path).isFile) return null
        val out = runCatching { File.createTempFile("teragram-preview", ".jpg") }.getOrNull() ?: return null
        return try {
            out.setReadable(false, false); out.setReadable(true, true)
            val process = ProcessBuilder(SIPS, "-s", "format", "jpeg", "-Z", maxPx.coerceIn(16, 4096).toString(), File(path).absolutePath, "--out", out.absolutePath)
                .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start()
            if (!process.waitFor(TIMEOUT_S, TimeUnit.SECONDS)) { process.destroyForcibly(); return null }
            if (process.exitValue() != 0 || out.length() == 0L) return null
            decodeImageBitmap(out.readBytes(), maxPx)
        } catch (_: Exception) {
            null
        } finally {
            out.delete()
        }
    }
}

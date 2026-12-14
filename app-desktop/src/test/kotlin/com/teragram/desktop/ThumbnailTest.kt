package com.teragram.desktop

import com.teragram.core.media.FileKind
import java.io.File
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Desktop upload thumbnails: a frame from a generated video (needs ffmpeg) and a scaled image. */
class ThumbnailTest {
    private val platform = DesktopTransferPlatform { "" }
    private val ffmpeg = listOf("/opt/homebrew/bin/ffmpeg", "/usr/local/bin/ffmpeg").firstOrNull { File(it).canExecute() }

    @Test
    fun videoFrame() {
        if (ffmpeg == null) return // not installed here: the app simply uploads without a thumbnail
        val dir = kotlin.io.path.createTempDirectory("tg-thumb").toFile()
        val video = File(dir, "clip.mp4")
        val gen = ProcessBuilder(ffmpeg, "-loglevel", "error", "-f", "lavfi", "-i", "testsrc2=size=1280x720:rate=25", "-t", "4", "-y", video.path).start()
        gen.waitFor()
        val thumb = assertNotNull(platform.thumbnail(video, FileKind.Video, File(dir, "t.jpg")))
        assertTrue(thumb.width in 1..320 && thumb.height in 1..320, "thumbnail is ${thumb.width}×${thumb.height}")
        dir.deleteRecursively()
    }
}

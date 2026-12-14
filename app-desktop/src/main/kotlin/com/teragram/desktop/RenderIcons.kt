package com.teragram.desktop

import org.jetbrains.skia.Data
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Surface
import org.jetbrains.skia.svg.SVGDOM
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * `./gradlew :app-desktop:icons`: renders icons/teragram.svg to every size the installers need:
 * an .iconset for macOS (turned into .icns with `iconutil`), a multi-size .ico for Windows, and
 * the window icon. Skia draws the SVG, so no extra tools are needed.
 */
object RenderIcons {
    @JvmStatic
    fun main(args: Array<String>) {
        val iconsDir = File(args[0])
        val svg = File(iconsDir, "teragram.svg").readBytes()
        // Below 48 px the full design turns to mush: a variant with a bigger mark and heavier stroke.
        val small = File(iconsDir, "teragram-small.svg").readBytes()
        fun png(size: Int): ByteArray {
            val dom = SVGDOM(Data.makeFromBytes(if (size < 48) small else svg))
            val surface = Surface.makeRasterN32Premul(size, size)
            surface.canvas.scale(size / 1024f, size / 1024f)
            dom.setContainerSize(1024f, 1024f)
            dom.render(surface.canvas)
            return surface.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)!!.bytes
        }
        val iconset = File(iconsDir, "teragram.iconset").apply { deleteRecursively(); mkdirs() }
        for (s in listOf(16, 32, 128, 256, 512)) {
            File(iconset, "icon_${s}x$s.png").writeBytes(png(s))
            File(iconset, "icon_${s}x$s@2x.png").writeBytes(png(s * 2))
        }
        File(iconsDir, "teragram.png").writeBytes(png(512))
        File(args[1]).apply { parentFile.mkdirs() }.writeBytes(png(256)) // window icon resource
        File(iconsDir, "teragram.ico").writeBytes(ico(listOf(16, 24, 32, 48, 64, 128, 256).map { it to png(it) }))
        println("Icons written to ${iconsDir.absolutePath}")
    }

    /** A Windows .ico holding PNG images (supported since Windows Vista). */
    private fun ico(images: List<Pair<Int, ByteArray>>): ByteArray {
        val out = ByteArrayOutputStream()
        val head = ByteBuffer.allocate(6 + 16 * images.size).order(ByteOrder.LITTLE_ENDIAN)
        head.putShort(0).putShort(1).putShort(images.size.toShort())
        var offset = 6 + 16 * images.size
        for ((size, data) in images) {
            head.put((if (size >= 256) 0 else size).toByte()).put((if (size >= 256) 0 else size).toByte())
            head.put(0).put(0).putShort(1).putShort(32).putInt(data.size).putInt(offset)
            offset += data.size
        }
        out.write(head.array())
        images.forEach { out.write(it.second) }
        return out.toByteArray()
    }
}

package com.teragram.desktop

import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.Color
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorFilter
import org.jetbrains.skia.ColorMatrix
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.FilterMipmap
import org.jetbrains.skia.FilterMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.MipmapMode
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * `./gradlew :app-desktop:icons`: makes every app icon from the owner's brand art in `brand/`
 * (`brand/render-masters.sh` draws its SVGs into the 2048 px masters this reads, on white and on black):
 * - macOS: an .iconset (turned into .icns with `iconutil`), the tile inset on Apple's icon grid;
 * - Windows: a multi-size .ico; Linux: a 512 px PNG;
 * - the window icon (the menu bar icon is drawn as outlines: [MenuBarMark]);
 * - Android: the adaptive icon's art and themed (monochrome) layers at every density;
 * - the web test client's favicons, and the icon the shared screens show (About).
 */
object RenderIcons {
    private val sampling = FilterMipmap(FilterMode.LINEAR, MipmapMode.LINEAR)

    /**
     * Black, with the art's soft fades made solid: the ring fades to 60 % in the art, and a themed or
     * template icon should be one even shape. Edges keep a little of their smoothing.
     */
    private val shapeOnly = ColorFilter.makeMatrix(
        ColorMatrix(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 3f, 0f),
    )

    @JvmStatic
    fun main(args: Array<String>) {
        val masters = File(args[0])
        val iconsDir = File(args[1])
        val resources = File(args[2])
        val androidRes = File(args[3])
        val webPublic = File(args[4])
        val uiDrawables = File(args[5])
        fun master(name: String) = matte(
            Image.makeFromEncoded(File(masters, "$name.on-white.png").readBytes()),
            Image.makeFromEncoded(File(masters, "$name.on-black.png").readBytes()),
        )
        val tile = master("app-icon")
        val art = master("app-icon-art")
        val mark = master("app-icon-mark")

        // macOS: Apple's grid puts an 824 px tile on a 1024 px canvas, with a soft shadow under it.
        fun macIcon(size: Int) = draw(size) { c ->
            val inset = size * 100f / 1024f
            val shadow = Paint().apply {
                imageFilter = ImageFilter.makeDropShadow(0f, size * 10f / 1024f, size * 14f / 1024f, size * 14f / 1024f, Color.makeARGB(70, 0, 0, 0))
            }
            c.drawImageRect(tile, Rect.makeWH(tile.width.toFloat(), tile.height.toFloat()), Rect.makeLTRB(inset, inset, size - inset, size - inset), sampling, shadow, true)
        }
        fun fullIcon(size: Int) = draw(size) { c -> fit(c, tile, 0f, 0f, size.toFloat()) }

        val iconset = File(iconsDir, "teragram.iconset").apply { deleteRecursively(); mkdirs() }
        for (s in listOf(16, 32, 128, 256, 512)) {
            File(iconset, "icon_${s}x$s.png").writeBytes(macIcon(s))
            File(iconset, "icon_${s}x$s@2x.png").writeBytes(macIcon(s * 2))
        }
        File(iconsDir, "teragram.png").writeBytes(fullIcon(512))
        File(iconsDir, "teragram.ico").writeBytes(ico(listOf(16, 24, 32, 48, 64, 128, 256).map { it to fullIcon(it) }))
        resources.mkdirs()
        File(resources, "teragram-icon.png").writeBytes(fullIcon(256))
        File(resources, "teragram-icon-mac.png").writeBytes(macIcon(512))

        // Android's adaptive icon: a 108 dp layer whose middle 66 dp always shows. The art keeps the
        // tile's proportions at 88 dp, so the arrow's tip stays inside even a round mask.
        val densities = mapOf("mdpi" to 1f, "hdpi" to 1.5f, "xhdpi" to 2f, "xxhdpi" to 3f, "xxxhdpi" to 4f)
        for ((name, scale) in densities) {
            val dir = File(androidRes, "mipmap-$name").apply { mkdirs() }
            val layer = (108 * scale).toInt()
            val side = 88 * scale
            val at = (layer - side) / 2
            File(dir, "ic_launcher_foreground.png").writeBytes(draw(layer) { c -> fit(c, art, at, at, side) })
            File(dir, "ic_launcher_monochrome.png").writeBytes(draw(layer) { c -> fit(c, mark, at, at, side, solid = true) })
        }

        webPublic.mkdirs()
        File(webPublic, "favicon.png").writeBytes(fullIcon(64))
        File(webPublic, "apple-touch-icon.png").writeBytes(fullIcon(180))
        // The icon inside the app (About), drawn at 66 dp: 256 px covers three times that, near enough.
        File(uiDrawables.apply { mkdirs() }, "teragram_icon.png").writeBytes(fullIcon(256))
        println("Icons written from ${masters.absolutePath}")
    }

    /**
     * The drawing with its transparency, from the same drawing over white and over black: a pixel
     * that differs by d between the two is (255 - d) / 255 opaque, and its colour is the black
     * one divided by that.
     */
    private fun matte(onWhite: Image, onBlack: Image): Image {
        require(onWhite.width == onBlack.width && onWhite.height == onBlack.height) { "Master pair sizes differ" }
        val white = pixels(onWhite)
        val black = pixels(onBlack)
        val out = ByteArray(white.size)
        for (i in white.indices step 4) {
            var diff = 0
            for (c in 0..2) diff += (white[i + c].toInt() and 0xFF) - (black[i + c].toInt() and 0xFF)
            val alpha = (255 - diff / 3f).coerceIn(0f, 255f)
            for (c in 0..2) {
                val premul = (black[i + c].toInt() and 0xFF).toFloat()
                out[i + c] = (if (alpha < 1f) 0f else (premul * 255f / alpha).coerceAtMost(255f)).toInt().toByte()
            }
            out[i + 3] = alpha.toInt().toByte()
        }
        val info = ImageInfo.makeN32(onWhite.width, onWhite.height, ColorAlphaType.UNPREMUL)
        return Image.makeRaster(info, out, onWhite.width * 4)
    }

    private fun pixels(image: Image): ByteArray {
        val bitmap = Bitmap().apply { allocPixels(ImageInfo.makeN32(image.width, image.height, ColorAlphaType.UNPREMUL)) }
        image.readPixels(bitmap)
        return bitmap.readPixels()!!
    }

    private fun draw(size: Int, block: (Canvas) -> Unit): ByteArray {
        val surface = Surface.makeRasterN32Premul(size, size)
        block(surface.canvas)
        return surface.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)!!.bytes
    }

    /** Draws [image] scaled into the square at [x], [y] of [side]; [solid] keeps only its shape, in black. */
    private fun fit(c: Canvas, image: Image, x: Float, y: Float, side: Float, solid: Boolean = false) {
        val paint = Paint().apply { if (solid) colorFilter = shapeOnly }
        c.drawImageRect(image, Rect.makeWH(image.width.toFloat(), image.height.toFloat()), Rect.makeXYWH(x, y, side, side), sampling, paint, true)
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

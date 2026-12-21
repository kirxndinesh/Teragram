package com.teragram.ui.platform

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Image
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface

actual fun decodeImageBitmap(bytes: ByteArray, maxDimension: Int): ImageBitmap? = runCatching {
    val image = Image.makeFromEncoded(bytes)
    val scale = minOf(1f, maxDimension.toFloat() / maxOf(image.width, image.height))
    if (scale >= 1f) return@runCatching image.toComposeImageBitmap()
    val w = (image.width * scale).toInt().coerceAtLeast(1)
    val h = (image.height * scale).toInt().coerceAtLeast(1)
    val surface = Surface.makeRasterN32Premul(w, h)
    surface.canvas.drawImageRect(image, Rect.makeWH(w.toFloat(), h.toFloat()))
    surface.makeImageSnapshot().toComposeImageBitmap()
}.getOrNull()

/**
 * Skia's SVG renderer (D-064). It is given no resource provider, so an SVG can't make it fetch
 * anything over the network or from disk; the caller caps the file's size.
 */
actual fun decodeSvgBitmap(bytes: ByteArray, maxDimension: Int): ImageBitmap? = runCatching {
    val dom = org.jetbrains.skia.svg.SVGDOM(org.jetbrains.skia.Data.makeFromBytes(bytes))
    val root = dom.root ?: return@runCatching null
    fun sized(l: org.jetbrains.skia.svg.SVGLength) = l.value.takeIf { it > 0f && l.unit != org.jetbrains.skia.svg.SVGLengthUnit.PERCENTAGE }
    val box = root.viewBox
    val w = box?.width?.takeIf { it > 0f } ?: sized(root.width) ?: return@runCatching null
    val h = box?.height?.takeIf { it > 0f } ?: sized(root.height) ?: return@runCatching null
    val scale = maxDimension / maxOf(w, h)
    val pw = (w * scale).toInt().coerceIn(1, maxDimension)
    val ph = (h * scale).toInt().coerceIn(1, maxDimension)
    val surface = Surface.makeRasterN32Premul(pw, ph)
    dom.setContainerSize(pw.toFloat(), ph.toFloat())
    // The drawing's own size becomes the tile's: width and height follow the viewBox at this scale.
    root.width = org.jetbrains.skia.svg.SVGLength(pw.toFloat())
    root.height = org.jetbrains.skia.svg.SVGLength(ph.toFloat())
    dom.render(surface.canvas)
    surface.makeImageSnapshot().toComposeImageBitmap()
}.getOrNull()

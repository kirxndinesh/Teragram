package com.teragram.desktop

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.PathParser

/**
 * The Mac menu bar icon (D-051): the ring and arrow of brand/Transparent Icon.svg as outlines, in
 * black for a template image (macOS tints it). Drawn as paths rather than a picture so it is sharp
 * at whatever size and resolution the menu bar asks for; a bitmap came out soft there.
 * Coordinates are brand/Icon.svg's; the ring's inner radius was measured from its art.
 */
internal class MenuBarMark : Painter() {
    override val intrinsicSize: Size = Size.Unspecified

    private val ring: Path by lazy {
        Path().apply {
            fillType = PathFillType.EvenOdd
            addOval(Rect(Offset(CENTER_X, CENTER_Y), RING_OUTER))
            addOval(Rect(Offset(CENTER_X, CENTER_Y), RING_INNER))
        }
    }

    /** The ring stops where the arrow crosses it; this outline is the icon's own clip. */
    private val notch: Path by lazy { PathParser().parsePathString(CLIP).toPath() }
    private val arrow: Path by lazy { PathParser().parsePathString(ARROW).toPath() }

    override fun DrawScope.onDraw() {
        val bounds = ring.getBounds().let { r ->
            val a = arrow.getBounds()
            Rect(minOf(r.left, a.left), minOf(r.top, a.top), maxOf(r.right, a.right), maxOf(r.bottom, a.bottom))
        }
        // The mark fills 18 of the menu bar's 22 points, like the system's own icons.
        val scale = size.minDimension * GLYPH / maxOf(bounds.width, bounds.height)
        translate(
            (size.width - bounds.width * scale) / 2 - bounds.left * scale,
            (size.height - bounds.height * scale) / 2 - bounds.top * scale,
        ) {
            scale(scale, scale, pivot = Offset.Zero) {
                clipPath(notch) { drawPath(ring, Color.Black) }
                drawPath(arrow, Color.Black)
            }
        }
    }

    private companion object {
        const val GLYPH = 18f / 22f
        const val CENTER_X = 1349.49f
        const val CENTER_Y = 1316.06f
        const val RING_OUTER = 842f
        const val RING_INNER = 559.5f
        const val CLIP = "M1349.49,459.06c-473.31,0-857,383.69-857,857,0,49.41,4.2,97.84,12.23,144.96l801.11-271.57c62.03-20.95,121.24,38.16,100.19,100.19l-288.68,851.59c73.83,20.73,151.69,31.83,232.15,31.83,473.31,0,857-383.69,857-857S1822.8,459.06,1349.49,459.06Z"
        const val ARROW = "M1108,2168.79l298.02-879.15c21.05-62.03-38.16-121.14-100.19-100.19l-879.15,298.03c-62.48,21.13-72.96,105.02-17.67,141l211.14,121.05c29.6,16.94,66.12,15.85,94.72-2.73l352.96-230.45c5.92-3.91,12.66,3.65,8.1,9.11l-248.48,298.76c-24.22,29.15-27.78,70.23-8.92,103.11l148.56,259.22c35.98,55.29,119.86,44.73,141-17.67L1108,2168.79Z"
    }
}

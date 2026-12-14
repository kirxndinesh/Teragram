package com.teragram.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import java.text.BreakIterator

/**
 * Text that, when too long, keeps its start and its end and drops the middle: "Annual_Report_…_v12.pdf".
 * File names and paths differ at the end (the extension, the version, the nearest folder), so an end
 * ellipsis would make them look alike. Compose's own TextOverflow.MiddleEllipsis falls back to an end
 * ellipsis on desktop (break-ui, D-033), so the cut is worked out here by measuring, on every platform.
 * It cuts between whole characters as people see them (grapheme clusters), never inside an emoji or
 * a combined Bengali or Arabic letter.
 */
@Composable
fun MiddleText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    textAlign: TextAlign? = null,
) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier) {
        val width = constraints.maxWidth
        val shown = remember(text, style, width, maxLines) {
            if (width == Constraints.Infinity) text
            else fitMiddle(text) { candidate ->
                !measurer.measure(candidate, style, maxLines = maxLines, constraints = Constraints(maxWidth = width)).hasVisualOverflow
            }
        }
        // An alignment needs the full width to align within; without one the text stays as wide as it
        // is, so a star or offline mark can sit right after a name.
        Text(
            shown, style = style, color = color, maxLines = maxLines, overflow = TextOverflow.Ellipsis, textAlign = textAlign,
            modifier = if (textAlign != null) Modifier.fillMaxWidth() else Modifier,
        )
    }
}

private const val ELLIPSIS = "…"

/** The longest "start…end" form of [text] that [fits] accepts; [text] itself when it already fits. */
fun fitMiddle(text: String, fits: (String) -> Boolean): String {
    if (fits(text)) return text
    val bounds = graphemeBounds(text)
    val count = bounds.size - 1
    fun cut(keep: Int): String {
        val tail = keep / 2
        val head = keep - tail
        return text.substring(0, bounds[head]) + ELLIPSIS + text.substring(bounds[count - tail])
    }
    var lo = 0
    var hi = count - 1
    while (lo < hi) {
        val mid = (lo + hi + 1) / 2
        if (fits(cut(mid))) lo = mid else hi = mid - 1
    }
    return cut(lo)
}

private fun graphemeBounds(text: String): IntArray {
    val it = BreakIterator.getCharacterInstance()
    it.setText(text)
    val out = ArrayList<Int>()
    var b = it.first()
    while (b != BreakIterator.DONE) { out += b; b = it.next() }
    return out.toIntArray()
}

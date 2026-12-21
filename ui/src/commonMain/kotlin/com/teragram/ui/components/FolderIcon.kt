package com.teragram.ui.components

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.teragram.core.drive.Node
import com.teragram.ui.theme.Tg

/** Space's folder drawing is 64 by 52 units: a tab behind, a rounded front (D-037). */
private const val ART_W = 64f
private const val ART_H = 52f

/**
 * Space's folder (D-037): the darker tab behind, the lighter orange front over it, fitted into
 * [modifier]'s box. Vaults are grey, and a [locked] one shows a lock on its front. [folder] null is
 * the Drive's root. Decoration: the row or card around it carries the name.
 */
@Composable
fun FolderIcon(folder: Node?, locked: Boolean, modifier: Modifier) {
    val vault = folder?.vault != null
    val back = if (vault) Tg.colors.iconSubtle else Tg.colors.surfaceFolderBack
    val front = if (vault) Tg.colors.bgNeutralSubtlePressed else Tg.colors.surfaceFolderFront
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val small = maxWidth < Tg.space.space40
        Canvas(Modifier.matchParentSize()) {
            val u = minOf(size.width / ART_W, size.height / ART_H)
            val dx = (size.width - ART_W * u) / 2
            val dy = (size.height - ART_H * u) / 2
            val tab = Path().apply {
                moveTo(dx + 4 * u, dy + 8 * u)
                quadraticTo(dx + 4 * u, dy + 3 * u, dx + 9 * u, dy + 3 * u)
                lineTo(dx + 23.5f * u, dy + 3 * u)
                quadraticTo(dx + 25.8f * u, dy + 3 * u, dx + 27.2f * u, dy + 4.6f * u)
                lineTo(dx + 31 * u, dy + 9 * u)
                lineTo(dx + 55 * u, dy + 9 * u)
                quadraticTo(dx + 60 * u, dy + 9 * u, dx + 60 * u, dy + 14 * u)
                lineTo(dx + 60 * u, dy + 16 * u)
                lineTo(dx + 4 * u, dy + 16 * u)
                close()
            }
            drawPath(tab, back)
            drawRoundRect(front, topLeft = Offset(dx + 4 * u, dy + 13 * u), size = Size(56 * u, 36 * u), cornerRadius = CornerRadius(5 * u))
        }
        if (locked) Icon(
            Lucide.Lock, null, tint = Tg.colors.textPrimary,
            modifier = Modifier.padding(top = maxHeight * 0.12f).size(if (small) Tg.space.sizeIconSm * 0.75f else Tg.space.sizeIconSm),
        )
    }
}

/** Space's document drawing is 48 by 60 units: a page with a folded corner (D-038). */
private const val DOC_W = 48f
private const val DOC_H = 60f

/** Space's `.fi-doc` takes 76% of the art box's width. */
private const val DOC_SHARE = 0.76f // od-ignore: Space's .fi-doc width, a proportion of the art box

/** The badge sits 16% up from the bottom; small icons show a tone bar 18% up instead. */
private const val BADGE_LIFT = 0.16f // od-ignore: Space's .fi-ext bottom offset, a proportion
private const val BAR_LIFT = 0.18f // od-ignore: Space's small-icon tone bar, a proportion
private const val BAR_INSET = 0.22f // od-ignore: Space's small-icon tone bar sides, a proportion

/** Space's longest extension shown on a badge. */
private const val EXT_MAX = 5

/** The extension Space prints on the page: up to five letters, in capitals. */
fun extensionLabel(name: String): String {
    val dot = name.lastIndexOf('.')
    val ext = if (dot > 0) name.substring(dot + 1) else ""
    return if (ext.isNotEmpty() && ext.length <= EXT_MAX) ext.uppercase() else ""
}

/** Space's ten file tones (fileicons.js), picked by kind and, for code, sheets and slides, by extension. */
@Composable
fun fileTone(kind: com.teragram.core.media.FileKind, name: String): Color {
    val c = Tg.colors
    val ext = name.substringAfterLast('.', "").lowercase()
    return when {
        ext in CODE -> c.iconKindCode
        ext in SHEET -> c.iconKindSheet
        ext in SLIDES -> c.iconKindSlides
        else -> when (kind) {
            com.teragram.core.media.FileKind.Image -> c.iconKindImage
            com.teragram.core.media.FileKind.Video -> c.iconKindVideo
            com.teragram.core.media.FileKind.Audio -> c.iconKindAudio
            com.teragram.core.media.FileKind.Pdf -> c.iconKindPdf
            com.teragram.core.media.FileKind.Archive -> c.iconKindArchive
            com.teragram.core.media.FileKind.Document -> c.iconKindDoc
            else -> c.iconKindText
        }
    }
}

private val CODE = setOf("js", "mjs", "ts", "tsx", "jsx", "kt", "kts", "java", "py", "rb", "go", "rs", "c", "h", "cpp", "hpp", "cs", "swift", "php", "sh", "zsh", "json", "yml", "yaml", "toml", "xml", "html", "css", "scss", "sql", "lua", "dart")
private val SHEET = setOf("xls", "xlsx", "csv", "tsv", "numbers", "ods")
private val SLIDES = setOf("ppt", "pptx", "key", "odp")

/**
 * Space's file art (`.fi`, D-038): folders as the orange folder, files as a light page with a
 * folded corner and the extension on a coloured badge. [small] is the list view's 30 dp version:
 * no badge, a short bar in the file's tone instead. Decoration: the row or tile carries the name.
 */
@Composable
fun FileArt(kind: com.teragram.core.media.FileKind, name: String, modifier: Modifier, folder: Node? = null, locked: Boolean = false, small: Boolean = false) {
    if (kind == com.teragram.core.media.FileKind.Folder) {
        FolderIcon(folder, locked, modifier)
        return
    }
    val page = Tg.colors.surfaceDocPage
    val fold = Tg.colors.surfaceDocFold
    val tone = fileTone(kind, name)
    val label = if (small) "" else extensionLabel(name)
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val boxH = maxHeight
        Canvas(Modifier.fillMaxHeight().width(maxWidth * DOC_SHARE)) {
            val u = minOf(size.width / DOC_W, size.height / DOC_H)
            val dx = (size.width - DOC_W * u) / 2
            val dy = (size.height - DOC_H * u) / 2
            val sheet = Path().apply {
                moveTo(dx + 6 * u, dy + 4 * u)
                quadraticTo(dx + 6 * u, dy, dx + 10 * u, dy)
                lineTo(dx + 30 * u, dy)
                lineTo(dx + 44 * u, dy + 14 * u)
                lineTo(dx + 44 * u, dy + 56 * u)
                quadraticTo(dx + 44 * u, dy + 60 * u, dx + 40 * u, dy + 60 * u)
                lineTo(dx + 10 * u, dy + 60 * u)
                quadraticTo(dx + 6 * u, dy + 60 * u, dx + 6 * u, dy + 56 * u)
                close()
            }
            drawPath(sheet, page)
            val corner = Path().apply {
                moveTo(dx + 30 * u, dy)
                lineTo(dx + 30 * u, dy + 10 * u)
                quadraticTo(dx + 30 * u, dy + 14 * u, dx + 34 * u, dy + 14 * u)
                lineTo(dx + 44 * u, dy + 14 * u)
                close()
            }
            drawPath(corner, fold)
        }
        if (small) Box(
            Modifier.align(Alignment.BottomCenter).padding(bottom = boxH * BAR_LIFT)
                .fillMaxWidth(1f - 2 * BAR_INSET).height(Tg.space.space2 + Tg.space.borderWidth1)
                .clip(RoundedCornerShape(Tg.space.radius2)).background(tone),
        )
        if (label.isNotEmpty()) ExtensionBadge(label, tone, Modifier.align(Alignment.BottomCenter).padding(bottom = boxH * BADGE_LIFT))
    }
}

/** The extension on its coloured badge ("ZIP"), as on file art; thumbnails carry the same one (D-064). */
@Composable
fun ExtensionBadge(label: String, tone: Color, modifier: Modifier = Modifier) = androidx.compose.material3.Text(
    label, style = Tg.type.codeSm, color = Tg.colors.surfaceToneIcon, maxLines = 1,
    modifier = modifier.clip(RoundedCornerShape(Tg.space.radius4)).background(tone)
        .padding(horizontal = Tg.space.space4, vertical = Tg.space.space2),
)

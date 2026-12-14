package com.teragram.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import com.teragram.core.drive.Node
import com.teragram.ui.components.MiddleText
import com.teragram.ui.app.PdfPages
import com.teragram.ui.app.ScreenContext
import com.teragram.ui.app.formatCount
import com.teragram.ui.components.TgIconButton
import com.teragram.ui.res.*
import com.teragram.ui.theme.Tg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

/** PDFs up to this size preview in the app; bigger ones download and open in the system app. */
const val PDF_PREVIEW_LIMIT = 150L * 1024 * 1024

/** Page width the renderer is asked for at most; wider panels scale the image up. */
private const val MAX_RENDER_WIDTH_PX = 1_600

/**
 * The PDF reader (PRV-4): pages render one by one as they scroll into view, on a background
 * thread, at the panel's width. Read-only; download is one click away.
 */
@Composable
fun PdfPreview(ctx: ScreenContext, node: Node, onClose: () -> Unit) {
    var pdf by remember(node.id) { mutableStateOf<PdfPages?>(null) }
    var failed by remember(node.id) { mutableStateOf(false) }
    LaunchedEffect(node.id) {
        val path = ctx.drive.offlinePath(node) ?: ctx.drive.media(node)?.fileId?.let { ctx.drive.downloadSmall(it) }
        pdf = path?.let { withContext(Dispatchers.IO) { ctx.platform.openPdf(it) } }?.takeIf { it.pageCount > 0 }
        failed = pdf == null
    }
    DisposableEffect(node.id) { onDispose { pdf?.close() } }
    val list = rememberLazyListState()
    val page by remember { derivedStateOf { list.firstVisibleItemIndex + 1 } }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Tg.colors.surfaceSunken)) {
            Row(Modifier.fillMaxWidth().background(Tg.colors.surfaceRaised).padding(Tg.space.spaceInsetSm), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(horizontal = Tg.space.spaceInsetSm)) {
                    MiddleText(node.name, style = Tg.type.titleSm, color = Tg.colors.textPrimary)
                    Text(
                        pdf?.let { stringResource(Res.string.pdf_position, formatCount(page), formatCount(it.pageCount), node.facts()) } ?: node.facts(),
                        style = Tg.type.bodySm.copy(fontFeatureSettings = "tnum"), color = Tg.colors.textSecondary, maxLines = 1,
                    )
                }
                TgIconButton(Lucide.Download, stringResource(Res.string.common_download), { ctx.scope.launch { ctx.transfers.download(node); ctx.say(Res.string.preview_downloading, node.name) } })
                TgIconButton(Lucide.X, stringResource(Res.string.common_close), onClose)
            }
            val doc = pdf
            when {
                doc != null -> BoxWithConstraints(Modifier.fillMaxSize()) {
                    val widthPx = with(LocalDensity.current) { maxWidth.toPx() }.toInt().coerceAtMost(MAX_RENDER_WIDTH_PX)
                    LazyColumn(
                        Modifier.fillMaxSize(), state = list,
                        contentPadding = PaddingValues(Tg.space.spaceInsetLg),
                        verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackMd),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        items(doc.pageCount) { i -> PdfPage(doc, i, widthPx) }
                    }
                }
                failed -> Text(
                    stringResource(Res.string.pdf_cant_preview),
                    style = Tg.type.bodyMd, color = Tg.colors.textSecondary, modifier = Modifier.padding(Tg.space.spaceInsetXl),
                )
                else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Tg.colors.bgActionPrimary) }
            }
        }
    }
}

@Composable
private fun PdfPage(doc: PdfPages, index: Int, widthPx: Int) {
    val image by produceState<ImageBitmap?>(null, doc, index, widthPx) {
        value = withContext(Dispatchers.IO) { doc.render(index, widthPx) }
    }
    val shape = RoundedCornerShape(Tg.space.radiusNested)
    val bitmap = image
    val pageModifier = Modifier.widthIn(max = Tg.space.space96 * 9).fillMaxWidth().clip(shape)
    if (bitmap != null) {
        Image(
            bitmap, stringResource(Res.string.pdf_page, formatCount(index + 1), formatCount(doc.pageCount)), contentScale = ContentScale.FillWidth,
            modifier = pageModifier.aspectRatio(bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1)).background(Tg.colors.surfaceRaised),
        )
    } else {
        // A page-shaped placeholder (A4 proportions) while it renders, so the list doesn't jump.
        Box(pageModifier.aspectRatio(A4_RATIO).background(Tg.colors.surfaceRaised), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Tg.colors.iconSubtle)
        }
    }
}

private const val A4_RATIO = 210f / 297f

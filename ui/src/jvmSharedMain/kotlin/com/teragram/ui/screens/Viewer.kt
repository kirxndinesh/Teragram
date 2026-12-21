package com.teragram.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Maximize2
import com.composables.icons.lucide.Minimize2
import com.composables.icons.lucide.X
import com.teragram.core.media.FileKind
import com.teragram.ui.app.ScreenContext
import com.teragram.ui.app.Viewing
import com.teragram.ui.components.MiddleText
import com.teragram.ui.components.TgIconButton
import com.teragram.ui.res.*
import com.teragram.ui.theme.Tg
import org.jetbrains.compose.resources.stringResource

/**
 * How the preview window is drawn (owner, 2026-12-16): the file manager's size by default, or
 * [maximized] over the whole app. [titleStart] keeps the title clear of a Mac's window buttons
 * when the window reaches the app's top-left corner.
 */
class ViewerChrome(val maximized: Boolean, val onMaximize: (() -> Unit)?, val titleStart: Dp)

/** What a file opens into: the PDF reader, the text reader or the photo lightbox. */
@Composable
fun PreviewWindowContent(ctx: ScreenContext, viewing: Viewing, chrome: ViewerChrome, onClose: () -> Unit) {
    when (viewing.node.kind()) {
        FileKind.Text -> TextPreview(ctx, viewing.node, chrome, onClose)
        FileKind.Pdf -> PdfReader(ctx, viewing.node, chrome, onClose)
        else -> PhotoViewer(ctx, viewing.photos, viewing.node, chrome, onClose)
    }
}

/** The preview window's head: name and facts, the file's own actions, then maximize and close. */
@Composable
fun ViewerBar(
    title: String, facts: String, chrome: ViewerChrome, onClose: () -> Unit,
    background: Color, iconTint: Color = Tg.colors.iconDefault,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().background(background).padding(Tg.space.spaceInsetSm).padding(start = chrome.titleStart),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(horizontal = Tg.space.spaceInsetSm)) {
            MiddleText(title, style = Tg.type.titleSm, color = Tg.colors.textPrimary)
            Text(facts, style = Tg.type.bodySm.copy(fontFeatureSettings = "tnum"), color = Tg.colors.textSecondary, maxLines = 1)
        }
        actions()
        chrome.onMaximize?.let { toggle ->
            TgIconButton(
                if (chrome.maximized) Lucide.Minimize2 else Lucide.Maximize2,
                stringResource(if (chrome.maximized) Res.string.viewer_restore else Res.string.viewer_maximize), toggle, tint = iconTint,
            )
        }
        Spacer(Modifier.width(Tg.space.space2))
        TgIconButton(Lucide.X, stringResource(Res.string.common_close), onClose, tint = iconTint)
    }
}

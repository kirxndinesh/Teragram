package com.teragram.ui.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.X
import com.teragram.core.drive.DriveSearch
import com.teragram.core.media.FileKind
import com.teragram.core.drive.Node
import com.teragram.ui.screens.kind
import com.teragram.ui.components.FileArt
import com.teragram.ui.components.TgButton
import com.teragram.ui.components.ButtonKind
import com.teragram.ui.components.TgIconButton
import com.teragram.ui.components.softShadow
import com.teragram.ui.res.*
import com.teragram.ui.screens.open
import com.teragram.ui.screens.facts
import com.teragram.ui.theme.Tg
import com.teragram.ui.theme.spaceTween
import ds.tokens.DsMotion
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Space's search palette is 12% of the screen's height down from the top. */
private const val PALETTE_TOP_SHARE = 0.12f // od-ignore: Space's 12vh palette offset, a proportion
private const val RESULTS_HEIGHT_SHARE = 0.56f // od-ignore: Space's min(56vh, 480px) results height, a proportion

/**
 * Search as Space's palette (SRC-1, SRC-3): a panel over whatever is open, the field on top and the hits under it.
 * Up and Down move through the hits, Enter opens one, Esc closes.
 */
@Composable
fun SearchPalette(
    ctx: ScreenContext, open: Boolean, query: String, onQuery: (String) -> Unit, focus: FocusRequester, onClose: () -> Unit,
) {
    val reduced = com.teragram.ui.platform.prefersReducedMotion()
    AnimatedVisibility(open, enter = fadeIn(spaceTween(DsMotion.durationMenuMs)), exit = fadeOut(spaceTween(DsMotion.durationMenuMs))) {
        BoxWithConstraints(
            Modifier.fillMaxSize().background(Tg.colors.overlayScrim)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = Tg.space.spaceInsetMd, end = Tg.space.spaceInsetMd, bottom = Tg.space.spaceInsetMd),
            contentAlignment = Alignment.TopCenter,
        ) {
            val shape = RoundedCornerShape(Tg.space.radius20)
            val resultsMax = minOf(maxHeight * RESULTS_HEIGHT_SHARE, Tg.space.space96 * 5)
            Column(
                Modifier.padding(top = maxHeight * PALETTE_TOP_SHARE)
                    .animateEnterExit(
                        enter = if (reduced) androidx.compose.animation.EnterTransition.None
                        else slideInVertically(spaceTween(DsMotion.durationModalMs)) { -it / 40 },
                    )
                    .widthIn(max = Tg.space.sizeSearchPalette).fillMaxWidth()
                    .softShadow(Tg.space.sizeElevationPanel, shape).clip(shape)
                    .background(Tg.colors.surfaceOverlay).border(Tg.space.borderWidth1, Tg.colors.surfaceGlassLineStrong, shape)
                    // Clicks inside the panel must not reach the scrim, which closes it.
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            ) {
                PaletteBody(ctx, query, onQuery, focus, onClose, resultsMax)
            }
        }
    }
}

@Composable
private fun PaletteBody(
    ctx: ScreenContext, query: String, onQuery: (String) -> Unit, focus: FocusRequester, onClose: () -> Unit,
    resultsMax: androidx.compose.ui.unit.Dp,
) {
    val state by ctx.drive.state.collectAsState()
    var kind by remember { mutableStateOf<FileKind?>(null) }
    val hits = remember(state, query, kind) { if (query.isBlank()) emptyList() else DriveSearch.search(state, query, kind) }
    var active by remember(hits) { mutableIntStateOf(0) }
    val list = rememberLazyListState()
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    LaunchedEffect(active) { if (hits.isNotEmpty()) list.animateScrollToItem(active) }

    val openHit = { n: Node ->
        if (n.folder) { onClose(); ctx.openFolder(n.id) } else ctx.open(n) { ctx.preview(it, hits.map { h -> h.node }.filter { n -> n.kind() == FileKind.Image }) }
    }
    // The input: 60 high, a 20 dp icon, 18 px text, a hairline under it.
    Row(
        Modifier.fillMaxWidth().height(Tg.space.space48 + Tg.space.space12).padding(horizontal = Tg.space.spaceInsetMd),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tg.space.space12),
    ) {
        Icon(Lucide.Search, null, tint = Tg.colors.textSecondary, modifier = Modifier.size(Tg.space.sizeIconMd))
        val label = stringResource(Res.string.home_search_hint)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) Text(label, style = Tg.type.titleMd, color = Tg.colors.textTertiary, maxLines = 1)
            BasicTextField(
                query, onQuery, singleLine = true,
                textStyle = Tg.type.titleMd.copy(color = Tg.colors.textPrimary),
                cursorBrush = SolidColor(Tg.colors.textAccent),
                modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = label }
                    .onPreviewKeyEvent { e ->
                        if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (e.key) {
                            Key.Escape -> { onClose(); true }
                            Key.DirectionDown -> { if (hits.isNotEmpty()) active = (active + 1).coerceAtMost(hits.lastIndex); true }
                            Key.DirectionUp -> { active = (active - 1).coerceAtLeast(0); true }
                            Key.Enter, Key.NumPadEnter -> { hits.getOrNull(active)?.let { openHit(it.node) }; true }
                            else -> false
                        }
                    },
            )
        }
        if (query.isNotEmpty()) TgIconButton(Lucide.X, stringResource(Res.string.common_clear_search), { onQuery("") })
    }
    Hairline()
    // SRC-3: the type filter, kept small under the field.
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(Tg.space.space6),
        contentPadding = PaddingValues(horizontal = Tg.space.space8 + Tg.space.space2, vertical = Tg.space.space6 + Tg.space.space2),
    ) {
        val kinds = listOf<Pair<FileKind?, StringResource>>(
            null to Res.string.search_kind_everything, FileKind.Folder to Res.string.search_kind_folders, FileKind.Video to Res.string.search_kind_videos,
            FileKind.Image to Res.string.search_kind_photos, FileKind.Pdf to Res.string.search_kind_pdfs, FileKind.Document to Res.string.search_kind_documents,
            FileKind.Audio to Res.string.search_kind_audio,
        )
        items(kinds) { (k, label) -> TgButton(stringResource(label), { kind = k }, kind = if (kind == k) ButtonKind.Primary else ButtonKind.Secondary, small = true) }
    }
    when {
        query.isBlank() -> PaletteNote(stringResource(Res.string.search_prompt_body))
        hits.isEmpty() -> PaletteNote(stringResource(Res.string.search_empty_title, query))
        else -> {
            val drive = stringResource(Res.string.nav_drive)
            Text(
                pluralStringResource(Res.plurals.search_results, hits.size, formatCount(hits.size)), style = Tg.type.labelSm, color = Tg.colors.textTertiary,
                modifier = Modifier.padding(start = Tg.space.space16 + Tg.space.space2, end = Tg.space.space16, bottom = Tg.space.space4),
            )
            LazyColumn(
                Modifier.heightIn(max = resultsMax), state = list,
                contentPadding = PaddingValues(start = Tg.space.space6, end = Tg.space.space6, bottom = Tg.space.space6),
            ) {
                itemsIndexed(hits, key = { _, h -> h.node.id }) { i, h ->
                    // Where it lives ("Drive" at the top level, else "/Films/Shows"), then its facts.
                    val parent = h.path.substringBeforeLast('/', "")
                    val place = if (parent.isEmpty()) drive else "/$parent"
                    val meta = listOf(place, h.node.facts()).filter { it.isNotBlank() }.joinToString(", ")
                    PaletteRow(h.node, meta, i == active, onHover = { active = i }) { openHit(h.node) }
                }
            }
        }
    }
}

@Composable
private fun PaletteNote(text: String) =
    Text(
        text, style = Tg.type.bodyMd, color = Tg.colors.textSecondary,
        modifier = Modifier.padding(start = Tg.space.space16, end = Tg.space.space16, top = Tg.space.space8, bottom = Tg.space.space16 + Tg.space.space4),
    )

/** Space's palette row: a 30 dp art box, the name in 14 px and its place in 12 px faint; the active row is accent-soft. */
@Composable
private fun PaletteRow(node: Node, meta: String, active: Boolean, onHover: () -> Unit, onOpen: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    LaunchedEffect(hovered) { if (hovered) onHover() }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Tg.space.radius10))
            .background(if (active) Tg.colors.bgAccentSubtle else androidx.compose.ui.graphics.Color.Transparent)
            .hoverable(interaction).clickable(onClick = onOpen).semantics { selected = active }
            .padding(horizontal = Tg.space.space8 + Tg.space.space2, vertical = Tg.space.space8),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tg.space.space12),
    ) {
        Box(
            Modifier.size(Tg.space.space24 + Tg.space.space6).clip(RoundedCornerShape(Tg.space.radius8)).background(Tg.colors.bgNeutralSubtle),
            contentAlignment = Alignment.Center,
        ) {
            FileArt(node.kind(), node.name, Modifier.size(Tg.space.space24 - Tg.space.space4), folder = node.takeIf { it.folder }, small = true)
        }
        Column(Modifier.weight(1f)) {
            Text(node.name, style = Tg.type.bodyMd, color = Tg.colors.textPrimary, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
            Text(meta, style = Tg.type.labelSm, color = Tg.colors.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

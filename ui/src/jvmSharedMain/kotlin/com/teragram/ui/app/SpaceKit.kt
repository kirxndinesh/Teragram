package com.teragram.ui.app

import androidx.compose.foundation.background
import com.composables.icons.lucide.Upload
import com.teragram.ui.res.Res
import com.teragram.ui.res.drop_to_upload
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import com.teragram.ui.components.LocalInWindow
import com.teragram.ui.theme.Tg

/*
 * Space's window parts (D-038), shared by Files, Photos, Media, Transfers, Trash and Settings:
 * the 60 dp header bar, the sidebar title, labels and items, the segmented control, the menu and
 * the empty state. Every value comes from the tokens Space's CSS was copied into.
 */

/**
 * Space's `.app-head`: 60 dp tall with a hairline under it, 20 dp in from the left and clear of the
 * window's close button on the right. [title] is the 18 px window name; the rest goes in [content].
 */
@Composable
fun AppHead(title: String?, modifier: Modifier = Modifier, start: androidx.compose.ui.unit.Dp = Tg.space.spaceInsetLg + Tg.space.space4, content: @Composable RowScope.() -> Unit = {}) {
    val closeRoom = if (LocalInWindow.current) Tg.space.space64 else Tg.space.spaceInsetLg + Tg.space.space4
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().height(Tg.space.sizeWindowHead).padding(start = start, end = closeRoom),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm),
        ) {
            if (title != null) Text(
                title, style = Tg.type.titleMd, color = Tg.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            content()
        }
        Hairline()
    }
}

/** Space's `--line`: a 1 dp rule in the subtle border colour. */
@Composable
fun Hairline(modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth().height(Tg.space.borderWidth1).background(Tg.colors.borderSubtle))

@Composable
fun VerticalHairline(modifier: Modifier = Modifier) = Box(modifier.width(Tg.space.borderWidth1).fillMaxHeight().background(Tg.colors.borderSubtle))

/** Space's sidebar column (`.f-side`, `.s-nav`): 20 dp top and bottom, 10 dp a side, on a faint lift. */
@Composable
fun SpaceSidebar(
    width: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier,
    bottom: (@Composable ColumnScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit,
) {
    if (bottom == null) {
        Column(
            modifier.width(width).fillMaxHeight().background(Tg.colors.surfaceNav)
                .verticalScroll(rememberScrollState()).padding(vertical = Tg.space.spaceInsetLg + Tg.space.space4, horizontal = Tg.space.spaceInsetSm + Tg.space.space2),
            content = content,
        )
        return
    }
    // [bottom] stays in the bottom-left corner while the rest scrolls (owner: Trash there, D-048).
    Column(modifier.width(width).fillMaxHeight().background(Tg.colors.surfaceNav)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(top = Tg.space.spaceInsetLg + Tg.space.space4, start = Tg.space.spaceInsetSm + Tg.space.space2, end = Tg.space.spaceInsetSm + Tg.space.space2),
            content = content,
        )
        Column(
            Modifier.fillMaxWidth().padding(bottom = Tg.space.spaceInsetLg, start = Tg.space.spaceInsetSm + Tg.space.space2, end = Tg.space.spaceInsetSm + Tg.space.space2),
            content = bottom,
        )
    }
}

/** Space's `.side-title`: 21 px semibold, 4 dp over and 16 dp under, 12 dp in. */
@Composable
fun SideTitle(text: String) = Text(
    text, style = Tg.type.titleLg, color = Tg.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
    modifier = Modifier.padding(start = Tg.space.spaceInsetMd, end = Tg.space.spaceInsetMd, top = Tg.space.space4, bottom = Tg.space.spaceInsetLg).semantics { heading() },
)

/** Space's `.side-label`: 12 px semibold in the faint colour, 16 dp over and 6 dp under. */
@Composable
fun SideLabel(text: String) = Text(
    text, style = Tg.type.labelSm, color = Tg.colors.textTertiary,
    modifier = Modifier.padding(start = Tg.space.spaceInsetMd, end = Tg.space.spaceInsetMd, top = Tg.space.spaceInsetLg, bottom = Tg.space.space6),
)

/** Space's `.side-bottom`: a hairline 10 dp above the last group, 16 dp below the one before. */
@Composable
fun SideDivider() = Hairline(Modifier.padding(top = Tg.space.spaceInsetLg, bottom = Tg.space.spaceInsetSm + Tg.space.space2))

/**
 * Space's `.side-item`: 8 by 12 padding, 10 corners, a 14 px medium muted label; hover lifts it to the
 * text colour; the open one sits on the soft accent with an accent icon.
 */
@Composable
fun SideItem(label: String, selected: Boolean, icon: ImageVector?, modifier: Modifier = Modifier, leading: (@Composable (Color) -> Unit)? = null, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val ink = if (selected || hovered) Tg.colors.textPrimary else Tg.colors.textSecondary
    val iconInk = if (selected) Tg.colors.iconAccent else ink
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(Tg.space.radiusControl))
            .background(if (selected) Tg.colors.bgAccentSubtle else if (hovered) Tg.colors.bgNeutralSubtle else Color.Transparent)
            .selectable(selected, interactionSource = interaction, indication = null, role = Role.Tab, onClick = onClick)
            .hoverable(interaction).padding(horizontal = Tg.space.spaceInsetMd, vertical = Tg.space.spaceInsetSm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm + Tg.space.space2),
    ) {
        if (leading != null) leading(iconInk)
        else if (icon != null) Icon(icon, null, tint = iconInk, modifier = Modifier.size(Tg.space.sizeIconSm + Tg.space.space2))
        Text(label, style = Tg.type.labelLg, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
    }
}

/**
 * Space's `.seg`: a 2 dp padded track on the field colour with a hairline; the chosen option is a
 * lighter chip. Options show an icon and, when [labels] is on, their name.
 */
@Composable
fun Segmented(options: List<Pair<ImageVector, String>>, selected: Int, labels: Boolean, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val track = RoundedCornerShape(Tg.space.radiusControl)
    Row(
        modifier.clip(track).background(Tg.colors.bgField).border(Tg.space.borderWidth1, Tg.colors.borderSubtle, track)
            .padding(Tg.space.space2).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Tg.space.space2),
    ) {
        options.forEachIndexed { i, (icon, name) ->
            val on = i == selected
            Row(
                Modifier.height(Tg.space.sizeControlSm).clip(RoundedCornerShape(Tg.space.radiusControlSm))
                    .background(if (on) Tg.colors.bgNeutralSubtlePressed else Color.Transparent)
                    .selectable(on, role = Role.Tab) { onSelect(i) }
                    .then(if (labels) Modifier else Modifier.semantics { contentDescription = name })
                    .padding(horizontal = Tg.space.spaceInsetSm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Tg.space.space6),
            ) {
                val ink = if (on) Tg.colors.textPrimary else Tg.colors.textSecondary
                Icon(icon, null, tint = ink, modifier = Modifier.size(Tg.space.sizeIconSm))
                if (labels) Text(name, style = Tg.type.labelMd, color = ink)
            }
        }
    }
}

/**
 * Space's `.menu`: at least 210 wide, 4 dp inside, 12 corners, the overlay surface with a strong
 * hairline and a deep shadow. Opens at [offset] from its anchor.
 */
@Composable
fun SpaceMenu(expanded: Boolean, onDismiss: () -> Unit, offset: DpOffset = DpOffset(Tg.space.space0, Tg.space.space4), content: @Composable ColumnScope.() -> Unit) {
    DropdownMenu(
        expanded, onDismiss, offset = offset,
        shape = RoundedCornerShape(Tg.space.radius12),
        containerColor = Tg.colors.surfaceOverlay,
        border = androidx.compose.foundation.BorderStroke(Tg.space.borderWidth1, Tg.colors.surfaceGlassLineStrong),
        shadowElevation = Tg.space.sizeElevationPanel,
        modifier = Modifier.widthIn(min = Tg.space.sizeMenuMin).padding(horizontal = Tg.space.space4),
        content = content,
    )
}

/** Space's menu row: 8 by 10 padding, 8 corners, a 17 dp muted icon and 14 px text; danger rows are red. */
@Composable
fun SpaceMenuItem(text: String, icon: ImageVector?, danger: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Tg.space.radiusControlSm))
            .background(if (hovered && enabled) Tg.colors.bgNeutralSubtle else Color.Transparent)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .hoverable(interaction).padding(horizontal = Tg.space.spaceInsetSm + Tg.space.space2, vertical = Tg.space.spaceInsetSm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm + Tg.space.space2),
    ) {
        val ink = if (!enabled) Tg.colors.textDisabled else if (danger) Tg.colors.textDanger else Tg.colors.textPrimary
        if (icon != null) Icon(icon, null, tint = if (danger) ink else Tg.colors.textSecondary, modifier = Modifier.size(Tg.space.sizeIconSm))
        Text(text, style = Tg.type.bodyMd, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Space's `.menu-sep`. */
@Composable
fun SpaceMenuSeparator() = Hairline(Modifier.padding(vertical = Tg.space.space4, horizontal = Tg.space.space6))

/**
 * Space's `.empty`: a 44 dp faded icon, a 17 px title and a muted line, centred in the space it has,
 * at most 460 wide, with an optional button under it.
 */
@Composable
fun SpaceEmpty(icon: ImageVector, title: String, body: String?, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Box(modifier.fillMaxSize().padding(horizontal = Tg.space.spaceInsetXl, vertical = Tg.space.space64), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = Tg.space.sizeDialogMax + Tg.space.spaceInsetLg + Tg.space.space4),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm),
        ) {
            Icon(icon, null, tint = Tg.colors.textTertiary, modifier = Modifier.padding(bottom = Tg.space.space6).size(Tg.space.space40 + Tg.space.space4))
            Text(title, style = Tg.type.titleMd, color = Tg.colors.textPrimary, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
            if (body != null) Text(body, style = Tg.type.bodyMd, color = Tg.colors.textSecondary, textAlign = TextAlign.Center)
            if (action != null) Box(Modifier.padding(top = Tg.space.spaceInsetSm + Tg.space.space2)) { action() }
        }
    }
}

/** Space's `.f-footer`: the item count, 12 px faint, centred, with room for the selection bar under it. */
@Composable
fun CountFooter(text: String, modifier: Modifier = Modifier) = Text(
    text, style = Tg.type.labelSm, color = Tg.colors.textTertiary, textAlign = TextAlign.Center,
    modifier = modifier.fillMaxWidth().padding(top = Tg.space.spaceInsetLg + Tg.space.space4, bottom = Tg.space.space64 + Tg.space.space8).heightIn(min = Tg.space.space16),
)

/**
 * Space's `rise` on load: a fade up from 8 dp over 0.45 s, each [step] 40 ms after the one before.
 * With reduced motion it only fades.
 */
@Composable
fun Modifier.rise(step: Int): Modifier {
    val reduced = com.teragram.ui.platform.prefersReducedMotion()
    val p = remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        p.animateTo(1f, com.teragram.ui.theme.spaceTween(ds.tokens.DsMotion.durationRiseMs, ds.tokens.DsMotion.durationRiseStepMs * step))
    }
    val dy = with(androidx.compose.ui.platform.LocalDensity.current) { Tg.space.space8.toPx() }
    return graphicsLayer { alpha = p.value; translationY = if (reduced) 0f else (1f - p.value) * dy }
}

/** Shown while files are dragged over the window: where they will go (DRV-8). */
@Composable
fun DropOverlay(visible: Boolean) {
    androidx.compose.animation.AnimatedVisibility(
        visible,
        enter = androidx.compose.animation.fadeIn(com.teragram.ui.theme.spaceTween(ds.tokens.DsMotion.durationLayerMs)),
        exit = androidx.compose.animation.fadeOut(com.teragram.ui.theme.spaceTween(ds.tokens.DsMotion.durationLayerMs)),
    ) {
        Box(
            Modifier.fillMaxSize().background(Tg.colors.overlayScrim).padding(Tg.space.space24)
                .border(Tg.space.borderWidth2, Tg.colors.borderAccent, RoundedCornerShape(Tg.space.radius12)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Tg.space.space8)) {
                Icon(com.composables.icons.lucide.Lucide.Upload, null, tint = Tg.colors.iconAccent, modifier = Modifier.size(Tg.space.sizeIconLg))
                Text(org.jetbrains.compose.resources.stringResource(Res.string.drop_to_upload), style = Tg.type.titleMd, color = Tg.colors.textPrimary)
            }
        }
    }
}

package com.teragram.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ripple
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.Dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.teragram.ui.res.*
import com.teragram.ui.theme.Tg
import org.jetbrains.compose.resources.stringResource

enum class ButtonKind { Primary, Secondary, Ghost, Danger }

/** Buttons take every value from tokens (RULES.md §4). */
@Composable
fun TgButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    /** Ghost buttons that sit under text: no side padding, so their label lines up with it. */
    inline: Boolean = false,
) {
    val shape = RoundedCornerShape(Tg.space.radiusControl)
    val padding = PaddingValues(horizontal = if (inline) Tg.space.space0 else Tg.space.spaceInsetLg, vertical = Tg.space.spaceInsetSm)
    val content: @Composable RowScope.() -> Unit = {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(Tg.space.sizeIconSm))
            Box(Modifier.size(Tg.space.spaceInlineSm))
        }
        // With a near-black accent, link-like text no longer stands apart by colour: inline ghosts
        // are underlined, and the rest sit on a quiet neutral pill (D-022).
        Text(
            // Two lines, so a long label at 200% text wraps instead of losing its end (WCAG 1.4.4, break-ui).
            text, style = if (inline) Tg.type.labelLg.copy(textDecoration = TextDecoration.Underline) else Tg.type.labelLg,
            maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
        )
    }
    val m = modifier.heightIn(min = Tg.space.sizeControlMd)
    when (kind) {
        ButtonKind.Primary -> Button(onClick, m, enabled, shape, contentPadding = padding, content = content)
        ButtonKind.Danger -> Button(
            onClick, m, enabled, shape,
            colors = ButtonDefaults.buttonColors(containerColor = Tg.colors.bgDangerBold, contentColor = Tg.colors.textOnDanger),
            contentPadding = padding, content = content,
        )
        ButtonKind.Secondary -> OutlinedButton(
            onClick, m, enabled, shape,
            colors = ButtonDefaults.outlinedButtonColors(containerColor = Tg.colors.surfaceRaised, contentColor = Tg.colors.textPrimary),
            border = BorderStroke(Tg.space.borderWidthDefault, Tg.colors.borderSeparator),
            contentPadding = padding, content = content,
        )
        ButtonKind.Ghost -> TextButton(
            onClick, m, enabled, shape,
            colors = ButtonDefaults.textButtonColors(
                containerColor = if (inline) Color.Transparent else Tg.colors.bgNeutralSubtle,
                contentColor = Tg.colors.textPrimary,
            ),
            contentPadding = padding, content = content,
        )
    }
}

/** An icon-only button with a tooltip and an accessible label. 44 dp target (size.target.min). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TgIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Tg.colors.iconDefault,
    enabled: Boolean = true,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(label, style = Tg.type.labelMd) } },
        state = rememberTooltipState(),
    ) {
        IconButton(onClick = onClick, enabled = enabled, modifier = modifier.size(Tg.space.sizeTargetMin)) {
            Icon(icon, contentDescription = label, tint = if (enabled) tint else Tg.colors.textDisabled, modifier = Modifier.size(Tg.space.sizeIconMd))
        }
    }
}

@Composable
fun TgTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    supporting: String? = null,
    error: String? = null,
    password: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    leading: ImageVector? = null,
    onDone: (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, color = Tg.colors.textTertiary) } },
        supportingText = (error ?: supporting)?.let { { Text(it, style = Tg.type.bodySm) } },
        isError = error != null,
        singleLine = true,
        leadingIcon = leading?.let { { Icon(it, null, tint = Tg.colors.iconSubtle, modifier = Modifier.size(Tg.space.sizeIconMd)) } },
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = if (onDone != null) ImeAction.Done else ImeAction.Default),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        shape = RoundedCornerShape(Tg.space.radiusNested),
        textStyle = Tg.type.bodyLg,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Tg.colors.borderFocus,
            unfocusedBorderColor = Tg.colors.borderSubtle,
            focusedLabelColor = Tg.colors.textPrimary,
            cursorColor = Tg.colors.textPrimary,
            focusedContainerColor = Tg.colors.bgField,
            unfocusedContainerColor = Tg.colors.bgField,
        ),
    )
}

/** Page title row: title, optional subtitle, actions on the right. */
@Composable
fun PageHeader(title: String, modifier: Modifier = Modifier, subtitle: String? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(bottom = Tg.space.spaceStackLg), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            // APP-5: titles are headings, so screen readers can jump between them.
            Text(title, style = Tg.type.headlineSm, color = Tg.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
            if (subtitle != null) Text(subtitle, style = Tg.type.bodyMd, color = Tg.colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm), verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: @Composable (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = Tg.space.spaceStackXl, bottom = Tg.space.spaceStackSm), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = Tg.type.titleMd, color = Tg.colors.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
        action?.invoke()
    }
}

/** What a screen shows when there's nothing in it yet: what it is, and the one thing to do. */
@Composable
fun EmptyState(icon: ImageVector, title: String, body: String, modifier: Modifier = Modifier, action: @Composable (() -> Unit)? = null) {
    Column(
        modifier.fillMaxWidth().padding(vertical = Tg.space.spaceSectionSm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm),
    ) {
        Box(
            Modifier.size(Tg.space.sizeControlLg).clip(CircleShape).background(Tg.colors.bgNeutralSubtle),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = Tg.colors.iconDefault, modifier = Modifier.size(Tg.space.sizeIconLg)) }
        Text(title, style = Tg.type.titleMd, color = Tg.colors.textPrimary, textAlign = TextAlign.Center)
        Text(body, style = Tg.type.bodyMd, color = Tg.colors.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = Tg.space.space96 * 4))
        if (action != null) Box(Modifier.padding(top = Tg.space.spaceStackSm)) { action() }
    }
}

/** A calm progress bar (no pulsing, DESIGN.md motion). [fraction] null = indeterminate stripe at rest. */
@Composable
fun ProgressLine(fraction: Float?, modifier: Modifier = Modifier, color: Color = Tg.colors.bgActionPrimary) {
    Box(modifier.fillMaxWidth().height(Tg.space.space4).clip(RoundedCornerShape(Tg.space.radiusFull)).background(Tg.colors.bgNeutralSubtle)) {
        if (fraction != null) {
            Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(Tg.space.space4).clip(RoundedCornerShape(Tg.space.radiusFull)).background(color))
        }
    }
}

enum class Tone { Neutral, Accent, Success, Warning, Danger }

@Composable
fun Badge(text: String, tone: Tone = Tone.Neutral, modifier: Modifier = Modifier) {
    val (bg, fg) = when (tone) {
        Tone.Neutral -> Tg.colors.bgNeutralSubtle to Tg.colors.textSecondary
        Tone.Accent -> Tg.colors.bgAccentSubtle to Tg.colors.textAccent
        Tone.Success -> Tg.colors.bgSuccessSubtle to Tg.colors.textSuccess
        Tone.Warning -> Tg.colors.bgWarningSubtle to Tg.colors.textWarning
        Tone.Danger -> Tg.colors.bgDangerSubtle to Tg.colors.textDanger
    }
    Text(
        text, style = Tg.type.labelMd, color = fg, maxLines = 1,
        modifier = modifier.clip(RoundedCornerShape(Tg.space.radiusFull)).background(bg)
            .padding(horizontal = Tg.space.spaceInsetSm, vertical = Tg.space.space2),
    )
}

/** A dialog with a title, body and up to two actions. [dismissText] null hides the dismiss button. */
@Composable
fun TgDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String? = stringResource(Res.string.common_cancel),
    danger: Boolean = false,
    confirmEnabled: Boolean = true,
    body: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = Tg.type.titleLg) },
        text = body,
        confirmButton = { TgButton(confirmText, onConfirm, kind = if (danger) ButtonKind.Danger else ButtonKind.Primary, enabled = confirmEnabled) },
        dismissButton = dismissText?.let { { TgButton(it, onDismiss, kind = ButtonKind.Ghost) } },
        containerColor = Tg.colors.surfaceOverlay,
        shape = RoundedCornerShape(Tg.space.radiusOverlay),
    )
}

/**
 * A group inside the floating panel (cards only to group related data, PRODUCT.md "Operate
 * mode"): a sunken well, so it reads as part of the panel rather than another layer on it.
 */
@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(Tg.space.radiusContainer - Tg.space.spaceInsetSm)).background(Tg.colors.surfaceSunken)
            .padding(Tg.space.spaceInsetLg),
    ) { content() }
}

/**
 * The reference look (D-022): depth comes from a wide, faint, neutral shadow instead of a border.
 * Apply before clip and background.
 */
@Composable
fun Modifier.softShadow(elevation: Dp, shape: Shape): Modifier =
    shadow(elevation, shape, clip = false, ambientColor = Tg.colors.shadowAmbient, spotColor = Tg.colors.shadowKey)

/** A floating white panel on the backdrop: the shell's content area, sign-in and setup. */
@Composable
fun FloatingPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(Tg.space.radiusContainer)
    Box(modifier.softShadow(Tg.space.sizeElevationPanel, shape).clip(shape).background(Tg.colors.surfaceRaised)) { content() }
}

/**
 * A round icon button on the backdrop: white, softly lifted; [selected] fills it near-black.
 * Icon-only, so the label is both the tooltip and what screen readers announce.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CircleButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    role: Role = Role.Button,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val bg = when {
        selected -> Tg.colors.bgActionPrimary
        hovered -> Tg.colors.bgNeutralSubtle
        else -> Tg.colors.surfaceRaised
    }
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.End),
        tooltip = { PlainTooltip { Text(label, style = Tg.type.labelMd) } },
        state = rememberTooltipState(),
    ) {
        Box(
            modifier.size(Tg.space.sizeTargetMin).softShadow(if (selected) Tg.space.space0 else Tg.space.sizeElevationCard, CircleShape)
                .clip(CircleShape).background(bg)
                .clickable(interactionSource = interaction, indication = ripple(), role = role, onClick = onClick)
                .semantics { contentDescription = label; this.selected = selected },
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = if (selected) Tg.colors.iconOnAccent else Tg.colors.iconDefault, modifier = Modifier.size(Tg.space.sizeIconMd))
        }
    }
}

/** The search pill (reference): no floating label, a quiet placeholder, an icon at the start. */
@Composable
fun SearchPill(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    focus: FocusRequester? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(Tg.space.radiusFull)
    Row(
        modifier.heightIn(min = Tg.space.sizeControlLg).softShadow(Tg.space.sizeElevationCard, shape).clip(shape)
            .background(Tg.colors.surfaceRaised).padding(start = Tg.space.spaceInsetLg, end = Tg.space.spaceInsetSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.Search, null, tint = Tg.colors.iconSubtle, modifier = Modifier.size(Tg.space.sizeIconMd))
        Box(Modifier.size(Tg.space.spaceInlineMd))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) Text(placeholder, style = Tg.type.bodyMd, color = Tg.colors.textTertiary, maxLines = 1)
            BasicTextField(
                value, onValueChange,
                Modifier.fillMaxWidth().then(if (focus != null) Modifier.focusRequester(focus) else Modifier).semantics { contentDescription = placeholder },
                singleLine = true, textStyle = Tg.type.bodyMd.copy(color = Tg.colors.textPrimary),
                cursorBrush = SolidColor(Tg.colors.textPrimary),
            )
        }
        if (trailing != null) trailing()
    }
}

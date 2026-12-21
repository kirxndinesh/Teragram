package com.teragram.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.text.TextStyle
import com.teragram.ui.platform.systemUiFontFamily
import ds.tokens.DsColors
import ds.tokens.DsDarkColors
import ds.tokens.DsLightColors
import ds.tokens.DsSpace
import ds.tokens.DsType
import ds.tokens.LocalDsColors

/**
 * The type scale from the tokens, set in the system font as Space does (D-038).
 * The Compose export keeps sizes and weights but drops line height and tracking, so each style
 * gets Space's own here; the values are recorded in opendesigner/decisions.md.
 */
class TgType internal constructor(private val family: FontFamily) {
    private fun TextStyle.space(lineHeight: Float, trackingEm: Float = 0f) =
        copy(fontFamily = family, fontFeatureSettings = TABULAR, lineHeight = fontSize * lineHeight, letterSpacing = trackingEm.em)

    val displayLg = DsType.displayLg.space(1.05f, -0.03f) // od-ignore: Space's type, export drops line height
    val displayMd = DsType.displayMd.space(1.05f, -0.03f) // od-ignore: Space's greeting, export drops tracking
    val headlineMd = DsType.headlineMd.space(1.05f, -0.03f) // od-ignore: Space's phone greeting, export drops tracking
    val headlineSm = DsType.headlineSm.space(1.1f, -0.02f) // od-ignore: Space's widget figure, export drops tracking
    val titleLg = DsType.titleLg.space(1.3f, -0.02f) // od-ignore: Space's sidebar title, export drops tracking
    val titleMd = DsType.titleMd.space(1.3f, -0.015f) // od-ignore: Space's window head, export drops tracking
    val titleSm = DsType.titleSm.space(1.4f) // od-ignore: Space's type, export drops line height
    val bodyLg = DsType.bodyLg.space(1.45f) // od-ignore: Space's type, export drops line height
    val bodyMd = DsType.bodyMd.space(1.45f) // od-ignore: Space's type, export drops line height
    val bodySm = DsType.bodySm.space(1.3f) // od-ignore: Space's type, export drops line height
    val labelCta = DsType.labelCta.space(1.3f) // od-ignore: Space's type, export drops line height
    val labelLg = DsType.labelLg.space(1.4f) // od-ignore: Space's type, export drops line height
    val labelMd = DsType.labelMd.space(1.3f) // od-ignore: Space's type, export drops line height
    val labelSm = DsType.labelSm.space(1.3f) // od-ignore: Space's type, export drops line height
    val numericLg = DsType.numericLg.space(1.2f) // od-ignore: Space's type, export drops line height
    val numericMd = DsType.numericMd.space(1.3f) // od-ignore: Space's type, export drops line height
    val codeMd = DsType.codeMd.space(1.45f) // od-ignore: Space's type, export drops line height
    val codeSm = DsType.codeSm.space(1.2f, 0.03f) // od-ignore: Space's type, export drops line height
}

/** Figures line up in columns and don't jitter as they count (Space: font-variant-numeric: tabular-nums). */
private const val TABULAR = "tnum"

/**
 * Windows of their own (the player, the PDF viewer) sit outside TeragramTheme, so the type falls back to
 * the same system font instead of failing.
 */
internal val LocalTgType = staticCompositionLocalOf { TgType(systemUiFontFamily()) }

/** Light, dark, or follow the device (APP-1). */
enum class Appearance { System, Light, Dark }

/**
 * Teragram's theme: OpenDesigner tokens (opendesigner/build/compose) mapped onto Material 3 so
 * stock components pick them up. Screens read tokens through [Tg]; never hard-code values
 * (RULES.md §4).
 */
@Composable
fun TeragramTheme(appearance: Appearance = Appearance.System, content: @Composable () -> Unit) {
    val dark = when (appearance) {
        Appearance.System -> isSystemInDarkTheme()
        Appearance.Light -> false
        Appearance.Dark -> true
    }
    val ds = if (dark) DsDarkColors else DsLightColors
    val family = remember { systemUiFontFamily() }
    val type = remember(family) { TgType(family) }
    CompositionLocalProvider(LocalDsColors provides ds, LocalDark provides dark, LocalTgType provides type) {
        MaterialTheme(
            colorScheme = materialColors(ds, dark),
            typography = materialType(type),
            shapes = materialShapes,
            content = content,
        )
    }
}

/**
 * The theatre mood (DESIGN.md brief): Media, the player and the photo lightbox always use the
 * dark surfaces, even in light mode.
 */
@Composable
fun TheatreTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDsColors provides DsDarkColors, LocalDark provides true) {
        MaterialTheme(colorScheme = materialColors(DsDarkColors, true), typography = materialType(LocalTgType.current), shapes = materialShapes, content = content)
    }
}

internal val LocalDark = staticCompositionLocalOf { false }

/** Token access for screens: `Tg.colors.textSecondary`, `Tg.space.spaceStackMd`, `Tg.type.titleMd`. */
object Tg {
    val colors: DsColors
        @Composable @ReadOnlyComposable get() = LocalDsColors.current
    val space = DsSpace
    val type: TgType
        @Composable @ReadOnlyComposable get() = LocalTgType.current
    val isDark: Boolean
        @Composable @ReadOnlyComposable get() = LocalDark.current

    /** The soft cool-to-warm wash the floating panels sit on (D-022, the owner's reference). */
    val backdrop: Brush
        @Composable @ReadOnlyComposable get() = Brush.linearGradient(
            listOf(LocalDsColors.current.surfaceBackdrop, LocalDsColors.current.surfaceBackdropWarm),
        )
}

private fun materialColors(c: DsColors, dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = c.bgActionPrimary,
        onPrimary = c.textOnAction,
        primaryContainer = c.bgAccentSubtle,
        onPrimaryContainer = c.textAccent,
        secondary = c.bgNeutralSubtle,
        onSecondary = c.textPrimary,
        secondaryContainer = c.bgAccentSubtle,
        onSecondaryContainer = c.textPrimary,
        tertiary = c.bgInfoBold,
        onTertiary = c.textOnInfo,
        background = c.surfaceBase,
        onBackground = c.textPrimary,
        surface = c.surfaceBase,
        onSurface = c.textPrimary,
        surfaceVariant = c.surfaceSunken,
        onSurfaceVariant = c.textSecondary,
        surfaceContainerLowest = c.surfaceBase,
        surfaceContainerLow = c.surfaceRaised,
        surfaceContainer = c.surfaceRaised,
        surfaceContainerHigh = c.surfaceOverlay,
        surfaceContainerHighest = c.surfaceOverlay,
        surfaceBright = c.surfaceRaised,
        surfaceDim = c.surfaceSunken,
        inverseSurface = c.bgInverse,
        inverseOnSurface = c.textInverse,
        inversePrimary = c.textAccent,
        error = c.bgDangerBold,
        onError = c.textOnDanger,
        errorContainer = c.bgDangerSubtle,
        onErrorContainer = c.textDanger,
        outline = c.borderDefault,
        outlineVariant = c.borderSeparator,
        scrim = c.overlayScrim,
    )
}

private fun materialType(t: TgType) = Typography(
    displayLarge = t.displayLg,
    displayMedium = t.displayMd,
    displaySmall = t.headlineMd,
    headlineLarge = t.headlineMd,
    headlineMedium = t.headlineSm,
    headlineSmall = t.titleLg,
    titleLarge = t.titleLg,
    titleMedium = t.titleMd,
    titleSmall = t.titleSm,
    bodyLarge = t.bodyLg,
    bodyMedium = t.bodyMd,
    bodySmall = t.bodySm,
    labelLarge = t.labelLg,
    labelMedium = t.labelMd,
    labelSmall = t.labelSm,
)

private val materialShapes = Shapes(
    // Pills are for single-line controls only; menus, snackbars and fields get the nested radius.
    extraSmall = RoundedCornerShape(DsSpace.radiusNested),
    small = RoundedCornerShape(DsSpace.radiusNested),
    medium = RoundedCornerShape(DsSpace.radiusContainer),
    large = RoundedCornerShape(DsSpace.radiusOverlay),
    extraLarge = RoundedCornerShape(DsSpace.radiusOverlay),
)

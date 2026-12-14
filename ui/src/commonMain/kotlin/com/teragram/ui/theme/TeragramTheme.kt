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
import org.jetbrains.compose.resources.Font
import com.teragram.ui.res.Res
import com.teragram.ui.res.host_grotesk_bold
import com.teragram.ui.res.host_grotesk_light
import com.teragram.ui.res.host_grotesk_medium
import com.teragram.ui.res.host_grotesk_regular
import com.teragram.ui.res.host_grotesk_semibold
import ds.tokens.DsColors
import ds.tokens.DsDarkColors
import ds.tokens.DsLightColors
import ds.tokens.DsSpace
import ds.tokens.DsType
import ds.tokens.LocalDsColors

/**
 * The type scale from the tokens, set in Host Grotesk, the only family (owner's typography rules).
 * The font file ships with the app (composeResources/font, SIL OFL 1.1); it is never fetched online.
 */
class TgType internal constructor(family: FontFamily) {
    val bodyLg = DsType.bodyLg.copy(fontFamily = family, fontFeatureSettings = TABULAR, lineHeight = DsType.bodyLg.fontSize * BODY_LINE_HEIGHT)
    val bodyMd = DsType.bodyMd.copy(fontFamily = family, fontFeatureSettings = TABULAR)
    val bodySm = DsType.bodySm.copy(fontFamily = family, fontFeatureSettings = TABULAR)
    val codeMd = DsType.codeMd.copy(fontFamily = family, fontFeatureSettings = TABULAR)
    val codeSm = DsType.codeSm.copy(fontFamily = family, fontFeatureSettings = TABULAR)
    val displayLg = DsType.displayLg.copy(fontFamily = family, fontFeatureSettings = TABULAR)
    val displayMd = DsType.displayMd.copy(fontFamily = family, fontFeatureSettings = TABULAR)
    val headlineMd = DsType.headlineMd.copy(fontFamily = family, fontFeatureSettings = TABULAR, letterSpacing = HEADING_TRACKING_EM.em)
    val headlineSm = DsType.headlineSm.copy(fontFamily = family, fontFeatureSettings = TABULAR, letterSpacing = HEADING_TRACKING_EM.em)
    val labelCta = DsType.labelCta.copy(fontFamily = family, fontFeatureSettings = TABULAR)
    val labelLg = DsType.labelLg.copy(fontFamily = family, fontFeatureSettings = TABULAR)
    val labelMd = DsType.labelMd.copy(fontFamily = family, fontFeatureSettings = TABULAR)
    val labelSm = DsType.labelSm.copy(fontFamily = family, fontFeatureSettings = TABULAR)
    val numericLg = DsType.numericLg.copy(fontFamily = family, fontFeatureSettings = TABULAR)
    val numericMd = DsType.numericMd.copy(fontFamily = family, fontFeatureSettings = TABULAR)
    val titleLg = DsType.titleLg.copy(fontFamily = family, fontFeatureSettings = TABULAR, letterSpacing = HEADING_TRACKING_EM.em)
    val titleMd = DsType.titleMd.copy(fontFamily = family, fontFeatureSettings = TABULAR, letterSpacing = HEADING_TRACKING_EM.em)
    val titleSm = DsType.titleSm.copy(fontFamily = family, fontFeatureSettings = TABULAR)
}

/**
 * Headings track -0.02em (owner's typography rules; display styles already do). The engine's Compose
 * export drops tracking overrides on text styles (reported with engine.py feedback), so it is applied here.
 */
private const val HEADING_TRACKING_EM = -0.02f // od-ignore: owner's typography rule, the export drops it

/** Figures line up in columns and don't jitter as they count (owner's rules: tabular-nums, never monospace). */
private const val TABULAR = "tnum"

/** Body text: 17px at 1.5 line height (owner's typography rules); the export keeps the engine's 24px. */
private const val BODY_LINE_HEIGHT = 1.5f // od-ignore: owner's typography rule, the export drops it

/** Host Grotesk, the five static weights Google Fonts serves. */
@Composable
private fun hostGrotesk(): FontFamily = FontFamily(
    // One static file per weight: the desktop renderer ignores a variable font's weight axis.
    Font(Res.font.host_grotesk_light, FontWeight.Light),
    Font(Res.font.host_grotesk_regular, FontWeight.Normal),
    Font(Res.font.host_grotesk_medium, FontWeight.Medium),
    Font(Res.font.host_grotesk_semibold, FontWeight.SemiBold),
    Font(Res.font.host_grotesk_bold, FontWeight.Bold),
)

internal val LocalTgType = staticCompositionLocalOf<TgType> { error("TgType is provided by TeragramTheme") }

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
    val family = hostGrotesk()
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

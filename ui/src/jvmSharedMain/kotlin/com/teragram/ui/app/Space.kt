package com.teragram.ui.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.X
import com.teragram.ui.components.LocalInWindow
import com.teragram.ui.components.softShadow
import com.teragram.ui.res.*
import com.teragram.ui.theme.Tg
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The Space look (D-037), from the owner's space-home-server: a painted wallpaper, glass widgets,
 * a dock of app icons, and each section opening as a window over the dimmed home screen.
 */
enum class Wallpaper(val key: String, val label: StringResource, val image: DrawableResource) {
    Ember("ember", Res.string.wallpaper_ember, Res.drawable.wallpaper_ember),
    Dusk("dusk", Res.string.wallpaper_dusk, Res.drawable.wallpaper_dusk),
    Tide("tide", Res.string.wallpaper_tide, Res.drawable.wallpaper_tide),
    Moss("moss", Res.string.wallpaper_moss, Res.drawable.wallpaper_moss),
    Dune("dune", Res.string.wallpaper_dune, Res.drawable.wallpaper_dune),
    Graphite("graphite", Res.string.wallpaper_graphite, Res.drawable.wallpaper_graphite),
    ;

    companion object {
        fun of(key: String): Wallpaper = entries.firstOrNull { it.key == key } ?: Ember
    }
}

/**
 * The home screen's wallpaper: Space's soft lights, grain and vignette, rendered from its CSS to an
 * image (its gradients are sized in screen percentages, so the image stretches rather than crops).
 * Decoration: screen readers skip it.
 */
@Composable
fun WallpaperCanvas(wallpaper: Wallpaper, modifier: Modifier = Modifier) {
    Image(painterResource(wallpaper.image), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = modifier)
}

/**
 * The wallpaper the user chose: one of the painted ones, or their own picture (owner, 2026-12-16),
 * filling the screen and cropped to it. The painted one shows until the picture has loaded.
 */
@Composable
fun rememberWallpaperPicture(app: com.teragram.core.app.AppApi, key: String): androidx.compose.ui.graphics.ImageBitmap {
    val custom by app.customWallpaper.collectAsState()
    val file = custom.takeIf { key == com.teragram.core.app.CUSTOM_WALLPAPER }
    val picture by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, file) {
        value = file?.let { f -> kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { com.teragram.ui.platform.decodeImageBitmap(f.readBytes(), WALLPAPER_MAX_PX) }.getOrNull() } }
    }
    return picture ?: org.jetbrains.compose.resources.imageResource(Wallpaper.of(key).image)
}

@Composable
fun HomeWallpaper(app: com.teragram.core.app.AppApi, key: String, modifier: Modifier = Modifier) =
    WallpaperPicture(rememberWallpaperPicture(app, key), key == com.teragram.core.app.CUSTOM_WALLPAPER, modifier)

/**
 * The wallpaper as frosted glass sees it (D-066): the picture, how it is fitted, and where it sits on
 * screen, so a card can draw the part of it that lies behind the card.
 */
class Backdrop(val picture: androidx.compose.ui.graphics.ImageBitmap, val photo: Boolean) {
    var coords: androidx.compose.ui.layout.LayoutCoordinates? = null
}

val LocalBackdrop = androidx.compose.runtime.staticCompositionLocalOf<Backdrop?> { null }

/** Draws [picture] fitted to [area] the way [WallpaperPicture] fits it on screen. */
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWallpaper(
    picture: androidx.compose.ui.graphics.ImageBitmap, photo: Boolean, area: androidx.compose.ui.unit.IntSize,
    colorFilter: androidx.compose.ui.graphics.ColorFilter? = null,
) {
    if (area.width <= 0 || area.height <= 0) return
    val (w, h) = if (photo) {
        val scale = maxOf(area.width.toFloat() / picture.width, area.height.toFloat() / picture.height)
        (picture.width * scale).toInt() to (picture.height * scale).toInt()
    } else area.width to area.height
    drawImage(
        picture, dstOffset = androidx.compose.ui.unit.IntOffset((area.width - w) / 2, (area.height - h) / 2),
        dstSize = androidx.compose.ui.unit.IntSize(w, h), colorFilter = colorFilter,
    )
}

/** A photo is cropped to the screen; a painted wallpaper stretches (its lights are sized in screen percentages). */
@Composable
fun WallpaperPicture(picture: androidx.compose.ui.graphics.ImageBitmap, photo: Boolean, modifier: Modifier = Modifier) =
    Image(picture, contentDescription = null, contentScale = if (photo) ContentScale.Crop else ContentScale.FillBounds, modifier = modifier)


/** A wallpaper is decoded no larger than this on its long side: enough for a 4K screen. */
private const val WALLPAPER_MAX_PX = 3840

/** The tone of an app icon: a two-stop gradient, as Space's dock and home icons. */
enum class AppTone { Home, Files, Media, Photos, Usage, Settings, Glass }

@Composable
fun toneBrush(tone: AppTone): Brush {
    val c = Tg.colors
    val (top, deep) = when (tone) {
        AppTone.Home -> c.surfaceToneHome to c.surfaceToneHomeDeep
        AppTone.Files -> c.surfaceToneFiles to c.surfaceToneFilesDeep
        AppTone.Media -> c.surfaceToneMedia to c.surfaceToneMediaDeep
        AppTone.Photos -> c.surfaceTonePhotos to c.surfaceTonePhotosDeep
        AppTone.Usage -> c.surfaceToneUsage to c.surfaceToneUsageDeep
        AppTone.Settings -> c.surfaceToneSettings to c.surfaceToneSettingsDeep
        AppTone.Glass -> c.surfaceToneGlass to c.surfaceToneGlass
    }
    return Brush.linearGradient(listOf(top, deep), start = Offset.Zero, end = Offset(0f, Float.POSITIVE_INFINITY))
}

val Section.tone: AppTone
    get() = when (this) {
        Section.Home -> AppTone.Home
        Section.Drive, Section.Trash -> AppTone.Files
        Section.Media -> AppTone.Media
        Section.Photos -> AppTone.Photos
        Section.Transfers -> AppTone.Usage
        Section.Settings -> AppTone.Settings
    }

/** A rounded app icon: the tone's gradient with a white glyph. */
@Composable
fun AppIcon(icon: ImageVector, tone: AppTone, size: Dp, radius: Dp, glyph: Dp, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(radius)
    Box(
        modifier.size(size).softShadow(Tg.space.sizeElevationCard, shape).clip(shape).background(toneBrush(tone)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Tg.colors.surfaceToneIcon, modifier = Modifier.size(glyph)) }
}

/** The sections in the dock, in Space's order: Home first, Settings last, then Search after a divider. */
private val DockSections = listOf(Section.Home, Section.Drive, Section.Media, Section.Photos, Section.Transfers, Section.Settings)

@Composable
private fun DockButton(icon: ImageVector, tone: AppTone, size: Dp, selected: Boolean, label: String, badge: Int = 0, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val lift by androidx.compose.animation.core.animateDpAsState(
        if (hovered) -Tg.space.space2 else Tg.space.space0, com.teragram.ui.theme.spaceTween(ds.tokens.DsMotion.durationMediumMs), label = "lift",
    )
    Box(
        Modifier.selectable(selected, interactionSource = interaction, indication = null, role = Role.Tab, onClick = onClick)
            .hoverable(interaction).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(
            icon, tone, size, Tg.space.radius12, Tg.space.sizeIconLg,
            Modifier.offset(y = lift),
        )
        if (selected) Box(
            Modifier.align(Alignment.BottomCenter).offset(y = Tg.space.space6).size(Tg.space.space4)
                .clip(CircleShape).background(Tg.colors.textPrimary),
        )
        if (badge > 0) Text(
            if (badge > 99) stringResource(Res.string.common_too_many) else badge.toString(),
            style = Tg.type.labelSm, color = Tg.colors.textOnAccent,
            modifier = Modifier.align(Alignment.TopEnd).offset(x = Tg.space.space6, y = -Tg.space.space6)
                .clip(RoundedCornerShape(Tg.space.radiusFull)).background(Tg.colors.bgActionPrimary)
                .padding(horizontal = Tg.space.space6),
        )
    }
}

/**
 * Space's dock: glass, centred at the bottom, app icons that lift on hover, a dot under the open
 * one, and Search after a thin divider. The Transfers icon carries a count while things move.
 */
@Composable
fun Dock(current: Section, activeTransfers: Int, compact: Boolean, modifier: Modifier = Modifier, onSearch: () -> Unit, onSelect: (Section) -> Unit) {
    val shape = RoundedCornerShape(Tg.space.radiusOverlay)
    val icon = if (compact) Tg.space.space40 + Tg.space.space4 else Tg.space.space48
    val dockLabel = stringResource(Res.string.home_dock)
    Row(
        modifier.softShadow(Tg.space.sizeElevationPanel, shape).clip(shape).background(Tg.colors.surfaceDock)
            .border(Tg.space.borderWidth1, Tg.colors.surfaceGlassLineStrong, shape)
            .selectableGroup().semantics { contentDescription = dockLabel }
            .padding(Tg.space.spaceInsetSm),
        horizontalArrangement = Arrangement.spacedBy(if (compact) Tg.space.space6 else Tg.space.spaceInlineSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DockSections.forEach { s ->
            val label = stringResource(s.label)
            val count = if (s == Section.Transfers) activeTransfers else 0
            val spoken = if (count > 0) stringResource(Res.string.nav_transfers_active, label, formatCount(count)) else label
            DockButton(s.icon, s.tone, icon, selected = s == current, spoken, badge = count) { onSelect(s) }
        }
        if (!compact) Box(Modifier.width(Tg.space.borderWidth1).height(Tg.space.space32).background(Tg.colors.surfaceGlassLineStrong))
        DockButton(Lucide.Search, AppTone.Glass, icon, selected = false, stringResource(Res.string.common_search), onClick = onSearch)
    }
}

/**
 * A section as a Space window: the panel with large corners and a deep shadow, and a round close
 * button in its top-right corner. On phones it fills the screen and loses its corners.
 */
@Composable
fun SpaceWindow(fullScreen: Boolean, onClose: () -> Unit, modifier: Modifier = Modifier, showClose: Boolean = true, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(if (fullScreen) Tg.space.radius0 else Tg.space.radiusOverlay)
    Box(
        modifier.then(if (fullScreen) Modifier else Modifier.softShadow(Tg.space.sizeElevationPanel, shape))
            .clip(shape).background(Tg.colors.surfaceBase)
            .then(if (fullScreen) Modifier else Modifier.border(Tg.space.borderWidth1, Tg.colors.surfaceGlassLine, shape)),
    ) {
        androidx.compose.runtime.CompositionLocalProvider(LocalInWindow provides true) { content() }
        if (showClose) WindowClose(onClose, Modifier.align(Alignment.TopEnd).padding(top = Tg.space.spaceInsetMd - Tg.space.space4, end = Tg.space.spaceInsetMd - Tg.space.space2))
    }
}

@Composable
private fun WindowClose(onClose: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val label = stringResource(Res.string.common_close)
    Box(
        modifier.size(Tg.space.sizeControlMd).clip(CircleShape)
            .background(if (hovered) Tg.colors.bgNeutralSubtleHover else Tg.colors.bgNeutralSubtle)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClose)
            .hoverable(interaction).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(Lucide.X, null, tint = if (hovered) Tg.colors.textPrimary else Tg.colors.textSecondary, modifier = Modifier.size(Tg.space.sizeIconSm)) }
}

/** A glass surface on the wallpaper: Space's widgets, search pill and chips. */
fun Modifier.glass(shape: androidx.compose.ui.graphics.Shape, fill: Color, line: Color, lineWidth: Dp): Modifier =
    clip(shape).background(fill).border(lineWidth, line, shape)

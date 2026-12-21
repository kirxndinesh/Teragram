package com.teragram.ui.screens

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import kotlin.math.roundToInt
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.teragram.ui.res.app_name
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.graphics.Color
import com.teragram.ui.res.media_resume
import com.teragram.ui.res.media_time_left
import com.teragram.ui.res.media_episode_short
import androidx.compose.ui.draw.blur
import androidx.compose.ui.semantics.contentDescription
import com.teragram.ui.app.rise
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.drawscope.translate
import com.teragram.ui.app.drawWallpaper
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.composables.icons.lucide.ArrowUpDown
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.Film
import com.composables.icons.lucide.Send
import com.composables.icons.lucide.Image
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.Cloud
import com.composables.icons.lucide.HardDrive
import com.composables.icons.lucide.Images
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Upload
import com.teragram.core.drive.DriveState
import com.teragram.core.drive.Node
import com.teragram.core.drive.NodeIds
import com.teragram.core.drive.Op
import com.teragram.core.media.FileKind
import com.teragram.core.media.MediaLibrary
import com.teragram.core.media.formatBytes
import com.teragram.core.media.formatDuration
import com.teragram.core.transfer.Transfer
import com.teragram.ui.app.NodeThumbnail
import com.teragram.ui.app.ScreenContext
import com.teragram.ui.app.Section
import com.teragram.ui.app.formatCount
import com.teragram.ui.components.EmptyState
import com.teragram.ui.components.FileGlyph
import com.teragram.ui.components.FolderIcon
import com.teragram.ui.components.TgButton
import com.teragram.ui.res.*
import com.teragram.ui.theme.Tg
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Home (DRV-10) in the Space look (D-037): a greeting and the date on the wallpaper, a search pill,
 * a row of glass widgets made from the Drive (storage, transfers, what you were watching, photos,
 * Telegram sync), then the top-level folders as app icons. Every widget opens the screen it sums up.
 */
@Composable
fun HomeScreen(ctx: ScreenContext, onSearch: () -> Unit) {
    val state by ctx.drive.state.collectAsState()
    val transfers by ctx.transfers.items.collectAsState()
    val pending by ctx.drive.pending.collectAsState()
    val name by ctx.app.accountName.collectAsState()
    var naming by remember { mutableStateOf(false) }

    val files = remember(state) { state.nodes.values.filter { !it.folder && it.parts.isNotEmpty() && !state.isTrashed(it.id) } }
    val folders = remember(state) { state.children(DriveState.ROOT).filter { it.folder && it.trashedAt == null }.sortedBy { it.name.lowercase() } }
    val library = remember(state) { MediaLibrary.from(state) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val phone = maxWidth < Tg.space.sizeBreakpointMedium
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = Tg.space.spaceInsetLg)
                // The bottom keeps the last row clear of the dock.
                // Space's .home-head: max(9vh, 64px) from the top.
                .padding(top = if (phone) Tg.space.space48 else maxOf(maxHeight * HEAD_SHARE, Tg.space.space64), bottom = Tg.space.space96 + Tg.space.space32 + Tg.space.space4),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Space's rise: the head, then the widgets, then the apps, 40 ms apart.
            Column(Modifier.rise(0), horizontalAlignment = Alignment.CenterHorizontally) {
                Greeting(name, phone)
                Spacer(Modifier.height(Tg.space.spaceStackXl))
                SearchPillButton(ctx, onSearch)
            }
            Spacer(Modifier.height(Tg.space.space40 + Tg.space.space4))
            Box(Modifier.rise(1)) { Widgets(ctx, state, files, library, transfers.filter { it.active }, pending, phone) }
            Spacer(Modifier.height(Tg.space.space40))
            Box(Modifier.rise(2)) {
                if (files.isEmpty() && folders.isEmpty()) EmptyHome(ctx)
                else FolderApps(ctx, folders, onNew = { naming = true })
            }
        }
    }
    if (naming) NameDialog(stringResource(Res.string.drive_new_folder), "", stringResource(Res.string.drive_create), { naming = false }) { folderName ->
        naming = false
        ctx.scope.launch { ctx.drive.createFolder(DriveState.ROOT, folderName) }
    }
}

/** Space's date line: the weekday, month and day in the locale's own order, without the year. */
private val dayWithoutYear: DateTimeFormatter by lazy {
    val locale = java.util.Locale.getDefault()
    val full = java.time.format.DateTimeFormatterBuilder.getLocalizedDateTimePattern(
        FormatStyle.FULL, null, java.time.chrono.IsoChronology.INSTANCE, locale,
    )
    // Drop the year field and the comma or space that joined it ("EEEE, MMMM d, y" becomes "EEEE, MMMM d").
    val pattern = full.replace(Regex("""(\s*'[^']*')?[\s\u00A0\u202F,.]*y+[\s\u00A0\u202F.年]*('[^']*'\.?)?"""), " ").trim().trimEnd(',')
    runCatching { DateTimeFormatter.ofPattern(pattern, locale) }.getOrElse { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL) }
}

/** How often the date line refreshes: it shows minutes. */
private const val CLOCK_TICK_MS = 15_000L // od-ignore: clock refresh, not a design duration

@Composable
private fun Greeting(accountName: String, phone: Boolean) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { delay(CLOCK_TICK_MS); now = LocalDateTime.now() } }
    val part = stringResource(
        when (now.hour) {
            in 0..4 -> Res.string.home_greeting_night
            in 5..11 -> Res.string.home_greeting_morning
            in 12..17 -> Res.string.home_greeting_afternoon
            else -> Res.string.home_greeting_evening
        },
    )
    // The first name keeps long full names on one line (Space).
    val first = accountName.trim().substringBefore(' ')
    Text(
        if (first.isEmpty()) part else stringResource(Res.string.home_greeting_named, part, first),
        style = if (phone) Tg.type.headlineMd else Tg.type.displayMd, color = Tg.colors.textPrimary,
        textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.semantics { heading() },
    )
    Spacer(Modifier.height(Tg.space.spaceStackSm))
    val date = now.format(dayWithoutYear)
    val time = now.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
    Text(stringResource(Res.string.home_date_time, date, time), style = Tg.type.bodyLg, color = Tg.colors.textSecondary, textAlign = TextAlign.Center)
}

/** The glass search pill under the greeting; it opens the search window. */
@Composable
private fun SearchPillButton(ctx: ScreenContext, onSearch: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(Tg.space.radiusFull)
    Row(
        Modifier.widthIn(max = Tg.space.space96 * 4 + Tg.space.space32 + Tg.space.space4).fillMaxWidth()
            .height(Tg.space.sizeControlLg - Tg.space.space2)
            .clip(shape).background(if (hovered) Tg.colors.surfaceGlassHover else Tg.colors.surfaceGlass)
            .border(Tg.space.borderWidth1, Tg.colors.surfaceGlassLine, shape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onSearch)
            .hoverable(interaction)
            .padding(start = Tg.space.spaceInsetMd, end = Tg.space.spaceInsetSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.Search, null, tint = Tg.colors.iconDefault, modifier = Modifier.size(Tg.space.sizeIconMd))
        Spacer(Modifier.width(Tg.space.spaceInlineSm))
        Text(stringResource(Res.string.home_search_hint), style = Tg.type.bodyLg, color = Tg.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (ctx.platform.isDesktop) Keycap(stringResource(if (isMac) Res.string.home_search_key_mac else Res.string.home_search_key_other))
    }
}

private val isMac = System.getProperty("os.name").orEmpty().startsWith("Mac")

/** A keyboard shortcut drawn as a small key (Space's kbd). */
@Composable
fun Keycap(text: String) {
    Text(
        text, style = Tg.type.labelMd, color = Tg.colors.textSecondary,
        modifier = Modifier.clip(RoundedCornerShape(Tg.space.radiusControlSm)).background(Tg.colors.surfaceGlassLine)
            .padding(horizontal = Tg.space.space8, vertical = Tg.space.space4),
    )
}

// ---- Widgets ----

/** Past this text scale, phone widgets stack in one column. */
private const val LARGE_TEXT_SCALE = 1.3f

/** Space's widgets: at least 178 dp wide each, at most 1040 dp all together, two columns on phones. */
@Composable
private fun widgetMin(): Dp = Tg.space.space96 + Tg.space.space80 + Tg.space.space2

@Composable
private fun widgetsMax(): Dp = Tg.space.space96 * 10 + Tg.space.space80

@Composable
private fun Widgets(
    ctx: ScreenContext, state: DriveState, files: List<Node>, library: MediaLibrary,
    active: List<Transfer>, pending: Int, phone: Boolean,
) {
    val watching = library.continueWatching.firstOrNull()
    // Four cards in a row, in the owner's order (2026-12-16): Storage, Photos, Now playing, Telegram.
    val cards = buildList<@Composable (Modifier) -> Unit> {
        add { m -> StorageWidget(ctx, files, m) }
        add { m -> PhotosWidget(ctx, MediaLibrary.shownPhotos(state, library.photos, ctx.app.settings.value.photoHiddenFolders), m) }
        if (watching != null) add { m -> WatchingWidget(ctx, watching, m) }
        add { m -> TelegramWidget(ctx, active, pending, m) }
    }
    BoxWithConstraints(Modifier.widthIn(max = widgetsMax()).fillMaxWidth()) {
        val gap = Tg.space.spaceInlineMd
        // Large text needs the room: one column on phones past 1.3x, so the figure is never cut (break-ui).
        val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
        val bigText = fontScale > LARGE_TEXT_SCALE
        val fits = if (phone) (if (bigText) 1 else 2) else ((maxWidth + gap) / (widgetMin() + gap)).toInt().coerceIn(1, cards.size)
        // Rows as even as they can be: four cards that don't fit in one row go 2 + 2, never 3 + 1.
        val rows = (cards.size + fits - 1) / fits
        val columns = (cards.size + rows - 1) / rows
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            cards.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { card -> card(Modifier.weight(1f).fillMaxHeight()) }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** The cards' height: room for the art above and one big title below (D-055). */
@Composable
private fun cardHeight(): Dp = Tg.space.space96 + Tg.space.space80

/**
 * One Home card (owner's references, D-055): colour and pictures carry it, and the words stay few.
 * The art fills the card; at the foot sits one big title, at most one small word after it, and an
 * optional progress line. [figure] titles (a size, a count) never shorten; names may.
 */
@Composable
private fun HomeCard(
    label: String, modifier: Modifier, onClick: () -> Unit,
    title: String, unit: String? = null, figure: Boolean = false, progress: Float? = null,
    backdrop: @Composable BoxScope.() -> Unit,
    graphic: (@Composable BoxScope.() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    CardFrame(label, modifier, onClick, backdrop = backdrop) {
        Column(Modifier.fillMaxSize().padding(Tg.space.spaceInsetMd)) {
            // A data card's graphic fills the space above its title (D-057), as a picture does on the others.
            if (graphic != null) {
                Box(Modifier.weight(1f).fillMaxWidth(), content = graphic)
                Spacer(Modifier.height(Tg.space.space12))
            } else Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        // A figure is never cut (break-ui): its unit gives way first. A name shortens instead.
                        // Title size at medium weight (owner: smaller and lighter than the first try).
                        Text(
                            title, style = Tg.type.titleLg.copy(fontWeight = Tg.type.labelLg.fontWeight), color = Tg.colors.textPrimary, maxLines = 1,
                            softWrap = false, overflow = if (figure) TextOverflow.Clip else TextOverflow.Ellipsis,
                            modifier = if (figure) Modifier else Modifier.weight(1f, fill = false),
                        )
                        if (unit != null) {
                            Spacer(Modifier.width(Tg.space.space6))
                            Text(
                                unit, style = Tg.type.bodyMd, color = Tg.colors.textSecondary, maxLines = 1, softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = (if (figure) Modifier.weight(1f, fill = false) else Modifier).padding(bottom = Tg.space.space2),
                            )
                        }
                    }
                    // The progress line's room is kept on every card, so all four titles sit on one line.
                    Spacer(Modifier.height(Tg.space.space8))
                    if (progress != null) SegmentBar(listOf(progress.coerceIn(0f, 1f) to Tg.colors.textPrimary))
                    else Spacer(Modifier.height(Tg.space.space6))
                }
                if (trailing != null) {
                    Spacer(Modifier.width(Tg.space.spaceInlineSm))
                    trailing()
                }
            }
        }
    }
}

/**
 * A Home card: the whole card is one button, with a hairline and a light lift on hover. [frosted]
 * cards are glass over the wallpaper (D-066); picture cards cover the plain glass colour.
 */
@Composable
private fun CardFrame(
    label: String, modifier: Modifier, onClick: () -> Unit, frosted: Boolean = false, tint: Color? = null,
    backdrop: @Composable BoxScope.() -> Unit = {}, content: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(Tg.space.radiusContainer)
    val c = Tg.colors
    Box(
        modifier.heightIn(min = cardHeight()).clip(shape).then(if (frosted) Modifier else Modifier.background(c.surfaceGlass))
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClickLabel = label, onClick = onClick)
            .hoverable(interaction),
    ) {
        if (frosted) FrostedGlass(tint)
        backdrop()
        if (hovered) Box(Modifier.matchParentSize().background(c.surfaceGlassLine))
        // Glass catches light on its top edge: the hairline is brightest there and fades down the sides.
        val edge = if (hovered || !frosted) androidx.compose.ui.graphics.SolidColor(if (hovered) c.surfaceGlassLineStrong else c.surfaceGlassLine)
        else Brush.verticalGradient(listOf(c.surfaceGlassLineStrong, c.surfaceGlassLine.copy(alpha = GLASS_EDGE_FOOT)))
        Box(Modifier.matchParentSize().border(Tg.space.borderWidth1, edge, shape))
        content()
    }
}

/**
 * Frosted glass (owner, 2026-12-16: the flat see-through tint read as cheap; D-066). The wallpaper
 * behind the card, blurred and a little more saturated, under the dark glass colour, so the
 * wallpaper's colours glow through softly; then [tint] (the section's colour, washed thin) and a
 * faint sheen at the top. Where nothing can be blurred, the opaque glass colour stands in.
 */
@Composable
private fun BoxScope.FrostedGlass(tint: Color?) {
    val c = Tg.colors
    val backdrop = com.teragram.ui.app.LocalBackdrop.current
    if (backdrop == null || !com.teragram.ui.platform.canBlurBehind) {
        Box(Modifier.matchParentSize().background(c.surfaceGlassStrong))
    } else {
        var at by remember { mutableStateOf(Offset.Zero) }
        val vivid = remember {
            androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(GLASS_SATURATION) })
        }
        Spacer(
            Modifier.matchParentSize()
                .onGloballyPositioned { me ->
                    val wall = backdrop.coords
                    if (wall != null && wall.isAttached && me.isAttached) at = wall.localPositionOf(me, Offset.Zero)
                }
                .blur(Tg.space.space32, BlurredEdgeTreatment.Rectangle)
                .drawBehind {
                    val wall = backdrop.coords ?: return@drawBehind
                    translate(-at.x, -at.y) { drawWallpaper(backdrop.picture, backdrop.photo, wall.size, vivid) }
                },
        )
        Box(Modifier.matchParentSize().background(c.surfaceGlass))
    }
    if (tint != null) Box(Modifier.matchParentSize().background(tint.copy(alpha = GLASS_TINT)))
    Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to c.surfaceGlassLine.copy(alpha = GLASS_SHEEN), 0.5f to Color.Transparent)))
}

/** How much more colour the wallpaper keeps under the glass (1 = as it is). */
private const val GLASS_SATURATION = 1.6f

/** The section colour washed over tinted glass: enough to read as green glass, never as a green card. */
private const val GLASS_TINT = 0.14f

/** The light along the glass's top inside edge. */
private const val GLASS_SHEEN = 0.07f

/** How faint the hairline gets at the glass's foot, against its full strength on the top edge. */
private const val GLASS_EDGE_FOOT = 0.03f

/**
 * A picture edge to edge whose foot melts into the picture's own colours: a blurred copy of it,
 * faded in towards the bottom, then a light shade so the title always reads (D-055).
 */
@Composable
private fun BoxScope.PictureBackdrop(picture: @Composable () -> Unit) {
    // The scrim colour at full strength: a mask for the blurred copy, and the shade under the title.
    val solid = Tg.colors.overlayScrim.copy(alpha = 1f)
    Box(Modifier.matchParentSize()) { picture() }
    Box(
        Modifier.matchParentSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(Brush.verticalGradient(0.35f to solid.copy(alpha = 0f), 0.75f to solid), blendMode = BlendMode.DstIn)
            },
    ) { Box(Modifier.fillMaxSize().blur(Tg.space.space32, BlurredEdgeTreatment.Rectangle)) { picture() } }
    // Strong enough that a white title reads at 3:1 or more over a bright photo (a portrait on white, seen live).
    Box(Modifier.matchParentSize().background(Brush.verticalGradient(0.35f to solid.copy(alpha = 0f), 0.7f to solid.copy(alpha = 0.45f), 1f to solid.copy(alpha = 0.7f))))
}

/** A slim rounded bar of coloured parts, each (share, colour), on the glass track; parts meet with a hairline gap. */
@Composable
private fun SegmentBar(parts: List<Pair<Float, Color>>) {
    val shape = RoundedCornerShape(Tg.space.radiusFull)
    Row(
        Modifier.fillMaxWidth().height(Tg.space.space6).clip(shape).background(Tg.colors.surfaceGlassLineStrong),
        horizontalArrangement = Arrangement.spacedBy(Tg.space.space2),
    ) {
        val shown = parts.filter { it.first > 0f }
        val rest = 1f - shown.sumOf { it.first.toDouble() }.toFloat()
        shown.forEach { (share, colour) -> Box(Modifier.weight(share).fillMaxHeight().clip(shape).background(colour)) }
        if (rest > 0.001f) Spacer(Modifier.weight(rest))
    }
}

/**
 * The Telegram card's graphic (owner's reference, D-066): a thick ring in the section colour, cut off
 * by the card's top right corner, round a disc of the same colour washed thin with a glyph in it.
 * Each arc is (share, colour); what the arcs leave is the quiet track.
 */
@Composable
private fun BoxScope.CornerRing(arcs: List<Pair<Float, Color>>, tone: Color, icon: ImageVector? = null) {
    val track = tone.copy(alpha = RING_DISC_ALPHA)
    val stroke = Tg.space.space12
    val ring = Tg.space.space96 + Tg.space.space32
    Box(
        Modifier.align(Alignment.TopEnd).offset(x = Tg.space.space24, y = -Tg.space.space24).size(ring),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
            val w = stroke.toPx()
            val tl = Offset(w / 2, w / 2)
            val s = Size(size.width - w, size.height - w)
            drawArc(track, 0f, 360f, false, tl, s, style = Stroke(w))
            val shown = arcs.filter { it.first > 0f }
            // A small gap between arcs so they read apart; one arc alone closes the ring.
            val gap = if (shown.size > 1) RING_ARC_GAP else 0f
            // Progress starts low on the right, where the card's corner no longer hides the ring.
            var start = RING_START
            shown.forEach { (share, colour) ->
                val sweep = 360f * share.coerceIn(0f, 1f)
                val cap = if (gap > 0f || sweep < 360f) StrokeCap.Round else StrokeCap.Butt
                if (sweep - gap > 0f) drawArc(colour, start + gap / 2, sweep - gap, false, tl, s, style = Stroke(w, cap = cap))
                start += sweep
            }
        }
        Box(
            Modifier.size(ring - (stroke + Tg.space.space12) * 2).clip(RoundedCornerShape(Tg.space.radiusFull)).background(tone.copy(alpha = RING_DISC_ALPHA)),
            contentAlignment = Alignment.Center,
        ) { if (icon != null) Icon(icon, null, tint = tone, modifier = Modifier.size(Tg.space.sizeIconLg)) }
    }
}

/** Degrees between two arcs on the ring. */
private const val RING_ARC_GAP = 8f

/** Where an arc starts, in degrees clockwise from three o'clock: the first part the card shows. */
private const val RING_START = 60f

/** The ring's track and the disc inside it: the section colour, washed thin. */
private const val RING_DISC_ALPHA = 0.16f

/**
 * Storage (owner's reference, D-066): "Total storage" and the file count on one line, the Drive's
 * size large with its unit small, one bar of rounded parts by kind, and a legend of the kinds with
 * their sizes, on frosted glass. Opens the Drive.
 */
@Composable
private fun StorageWidget(ctx: ScreenContext, files: List<Node>, modifier: Modifier) {
    val total = files.sumOf { it.size }
    val split = remember(files) {
        val by = files.groupBy { com.teragram.core.media.FileKinds.of(it.name, it.mime) }.mapValues { (_, v) -> v.sumOf { it.size } }
        val video = by[com.teragram.core.media.FileKind.Video] ?: 0L
        val image = by[com.teragram.core.media.FileKind.Image] ?: 0L
        val docs = (by[com.teragram.core.media.FileKind.Document] ?: 0L) + (by[com.teragram.core.media.FileKind.Pdf] ?: 0L) + (by[com.teragram.core.media.FileKind.Text] ?: 0L)
        listOf(video, image, docs, total - video - image - docs)
    }
    val names = listOf(
        stringResource(Res.string.storage_kind_videos), stringResource(Res.string.storage_kind_photos),
        stringResource(Res.string.storage_kind_documents), stringResource(Res.string.storage_kind_other),
    )
    // The kinds' own colours, as on file icons; the rest is grey.
    val colours = listOf(Tg.colors.iconKindVideo, Tg.colors.iconKindImage, Tg.colors.iconKindDoc, Tg.colors.textTertiary)
    val kinds = split.indices.filter { split[it] > 0 }
    val small = Tg.type.bodyMd.copy(fontSize = Tg.space.sizeTextWidgetLabel.value.sp, lineHeight = Tg.space.space16.value.sp, fontFeatureSettings = "tnum")
    val legend = Tg.type.bodySm.copy(fontFeatureSettings = "tnum")
    val size = formatBytes(total)
    val figure = size.substringBeforeLast(' ')
    val unit = size.substringAfterLast(' ', "")
    CardFrame(stringResource(Res.string.widget_storage), modifier, onClick = { ctx.navigate(Section.Drive) }, frosted = true) {
        Column(Modifier.fillMaxWidth().padding(Tg.space.space20)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.widget_storage_total), style = small, color = Tg.colors.textSecondary, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(Tg.space.space8))
                Text(
                    pluralStringResource(Res.plurals.widget_storage_files, files.size, formatCount(files.size)), style = small,
                    color = Tg.colors.textSecondary, maxLines = 1, softWrap = false,
                )
            }
            Spacer(Modifier.height(Tg.space.space4))
            Row {
                // The figure never shortens (break-ui); its unit gives way first.
                Text(
                    figure, color = Tg.colors.textPrimary, maxLines = 1, softWrap = false, modifier = Modifier.alignByBaseline(),
                    style = Tg.type.displayMd.copy(
                        fontSize = Tg.space.sizeTextWidgetHero.value.sp, lineHeight = (Tg.space.sizeTextWidgetHero + Tg.space.space4).value.sp,
                        fontWeight = Tg.type.titleLg.fontWeight, fontFeatureSettings = "tnum",
                    ),
                )
                if (unit.isNotEmpty()) {
                    Spacer(Modifier.width(Tg.space.space6))
                    Text(
                        unit, color = Tg.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.alignByBaseline(),
                        style = Tg.type.bodyLg.copy(fontSize = Tg.space.sizeTextWidgetUnit.value.sp, lineHeight = Tg.space.space24.value.sp),
                    )
                }
            }
            Spacer(Modifier.height(Tg.space.space12))
            PartsBar(kinds.map { split[it].toFloat() / total to colours[it] })
            if (kinds.isNotEmpty()) Spacer(Modifier.height(Tg.space.space16))
            Column(verticalArrangement = Arrangement.spacedBy(Tg.space.space6)) {
                kinds.forEach { k ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(Tg.space.space8).clip(RoundedCornerShape(Tg.space.radiusFull)).background(colours[k]))
                        Spacer(Modifier.width(Tg.space.space8))
                        Text(names[k], style = legend, color = Tg.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(Tg.space.space8))
                        Text(
                            formatBytes(split[k]), style = legend.copy(fontWeight = Tg.type.labelLg.fontWeight), color = Tg.colors.textPrimary,
                            maxLines = 1, softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

/**
 * One slim bar of rounded parts, each (share, colour), with a small gap between them (D-066). A tiny
 * share still shows as a dot, so no kind in the legend is missing from the bar. Empty: the bare track.
 */
@Composable
private fun PartsBar(parts: List<Pair<Float, Color>>) {
    val pill = RoundedCornerShape(Tg.space.radiusFull)
    val shown = parts.filter { it.first > 0f }
    Row(Modifier.fillMaxWidth().height(Tg.space.space8), horizontalArrangement = Arrangement.spacedBy(Tg.space.space4)) {
        if (shown.isEmpty()) Box(Modifier.fillMaxSize().clip(pill).background(Tg.colors.surfaceGlassLineStrong))
        val lifted = shown.map { maxOf(it.first, MIN_PART) }
        val sum = lifted.sum()
        shown.forEachIndexed { i, (_, colour) -> Box(Modifier.weight(lifted[i] / sum).fillMaxHeight().clip(pill).background(colour)) }
    }
}

/** The smallest share a part of the bar is drawn at: about a dot on a phone card. */
private const val MIN_PART = 0.03f

/**
 * Telegram, with transfers folded in (owner's reference, D-066): "Telegram", then one big word or
 * figure (Saved, 2 moving, 3 waiting), then a status line with its dot. Green frosted glass with the
 * corner ring: full when saved, the first file's progress while files move. Opens Transfers.
 */
@Composable
private fun TelegramWidget(ctx: ScreenContext, active: List<Transfer>, pending: Int, modifier: Modifier) {
    val tone = Tg.colors.surfaceToneUsage
    val label = stringResource(Res.string.widget_sync)
    val (title, unit) = when {
        active.isNotEmpty() -> formatCount(active.size) to stringResource(Res.string.widget_transfers_unit)
        pending > 0 -> formatCount(pending) to stringResource(Res.string.widget_sync_waiting_unit)
        else -> stringResource(Res.string.widget_sync_saved) to null
    }
    val status = stringResource(
        when {
            active.isNotEmpty() -> Res.string.widget_sync_status_moving
            pending > 0 -> Res.string.widget_sync_status_waiting
            else -> Res.string.widget_sync_status_saved
        },
    )
    val ring = when {
        active.isNotEmpty() -> active.first().let { if (it.size > 0) it.done.toFloat() / it.size else 0f }
        pending > 0 -> 0f
        else -> 1f
    }
    val icon = when {
        active.isNotEmpty() -> Lucide.ArrowUpDown
        pending > 0 -> Lucide.Clock
        else -> Lucide.Check
    }
    val small = Tg.type.bodyMd.copy(fontSize = Tg.space.sizeTextWidgetLabel.value.sp, lineHeight = Tg.space.space16.value.sp, fontFeatureSettings = "tnum")
    CardFrame(
        label, modifier, { ctx.navigate(Section.Transfers) }, frosted = true, tint = tone,
        backdrop = { CornerRing(listOf(ring to tone), tone, icon) },
    ) {
        Column(Modifier.fillMaxSize().padding(Tg.space.space20), verticalArrangement = Arrangement.Bottom) {
            Text(label, style = small, color = Tg.colors.textSecondary, maxLines = 1)
            Spacer(Modifier.height(Tg.space.space2))
            Row {
                Text(
                    title, color = Tg.colors.textPrimary, maxLines = 1, softWrap = false, modifier = Modifier.alignByBaseline(),
                    style = Tg.type.titleLg.copy(fontSize = Tg.space.sizeTextWidgetFigure.value.sp, fontFeatureSettings = "tnum"),
                )
                if (unit != null) {
                    Spacer(Modifier.width(Tg.space.space6))
                    Text(unit, style = Tg.type.bodyMd, color = Tg.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.alignByBaseline())
                }
            }
            Spacer(Modifier.height(Tg.space.space8))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(Tg.space.space8).clip(RoundedCornerShape(Tg.space.radiusFull)).background(if (pending > 0 && active.isEmpty()) Tg.colors.textTertiary else tone))
                Spacer(Modifier.width(Tg.space.space8))
                Text(status, style = small, color = Tg.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Now playing (D-049, D-055): the film's still, its title (and episode), a play button and the progress line. */
@Composable
private fun WatchingWidget(ctx: ScreenContext, node: Node, modifier: Modifier) {
    val episode = remember(node.name) { com.teragram.core.media.EpisodeParser.parse(node.name) }
    val title = episode?.show ?: com.teragram.core.media.EpisodeParser.filmTitle(node.name).ifBlank { node.name.substringBeforeLast('.') }
    val resume = stringResource(Res.string.media_resume)
    HomeCard(
        resume, modifier, onClick = { ctx.platform.play(node) },
        title = title, unit = episode?.let { stringResource(Res.string.media_episode_short, it.season, it.episode) },
        progress = if (node.durationMs > 0) node.positionMs.toFloat() / node.durationMs else null,
        backdrop = {
            PictureBackdrop {
                com.teragram.ui.app.MediaArt(ctx.app, node, "w780", 480, Modifier.fillMaxSize()) {
                    NodeThumbnail(ctx.drive, node, Modifier.fillMaxSize(), maxDimension = 480) {}
                }
            }
        },
        trailing = {
            // A solid round play button, as music widgets have; the whole card plays too.
            Box(
                Modifier.size(Tg.space.sizeControlMd).clip(RoundedCornerShape(Tg.space.radiusFull)).background(Tg.colors.textPrimary),
                contentAlignment = Alignment.Center,
            ) { Icon(Lucide.Play, null, tint = Tg.colors.textInverse, modifier = Modifier.size(Tg.space.sizeIconSm)) }
        },
    )
}

/** How many of the newest photos the slideshow goes through. */
private const val WIDGET_PHOTOS = 12

/**
 * Photos (D-048, D-055): a slideshow of the newest, one every few seconds (still under reduced
 * motion), under one title, "325 Photos". With no photos, a glass card lit in the Photos colour.
 */
@Composable
private fun PhotosWidget(ctx: ScreenContext, photos: List<Node>, modifier: Modifier) {
    val settings by ctx.app.settings.collectAsState()
    // One chosen photo stays put; otherwise a slideshow of the newest (owner, 2026-12-16).
    val pinned = photos.firstOrNull { it.id == settings.homePhoto }
    val slides = remember(photos, pinned) { pinned?.let { listOf(it) } ?: photos.take(WIDGET_PHOTOS) }
    var index by remember(slides) { mutableStateOf(0) }
    val still = com.teragram.ui.platform.prefersReducedMotion()
    LaunchedEffect(slides, still) {
        if (still || slides.size < 2) return@LaunchedEffect
        while (true) { delay(ds.tokens.DsMotion.slideshowDurationMs.toLong()); index = (index + 1) % slides.size }
    }
    val shown = slides.getOrNull(index.coerceIn(0, (slides.size - 1).coerceAtLeast(0)))
    HomeCard(
        stringResource(Res.string.home_see_all), modifier, onClick = { ctx.navigate(Section.Photos) },
        title = if (photos.isEmpty()) stringResource(Res.string.widget_photos_none) else pluralStringResource(Res.plurals.widget_photos_count, photos.size, formatCount(photos.size)),
        figure = photos.isNotEmpty(),
        backdrop = {
            // No pictures yet: the glass lit in the Photos colour with its ring, as Storage and Telegram (D-055).
            if (slides.isEmpty()) { FrostedGlass(Tg.colors.surfaceTonePhotos); CornerRing(emptyList(), Tg.colors.surfaceTonePhotos, Lucide.Images) }
            else PictureBackdrop {
                androidx.compose.animation.Crossfade(shown, animationSpec = com.teragram.ui.theme.spaceTween(ds.tokens.DsMotion.durationRevealMs), label = "slide") { p ->
                    if (p != null) NodeThumbnail(ctx.drive, p, Modifier.fillMaxSize(), maxDimension = 480, focus = true) {}
                }
            }
        },
    )
}

// ---- Folders as apps ----

/** How many folders Home shows; the Drive window lists the rest. */
private const val FOLDER_APPS = 17

/** Space's home head starts 9% of the screen's height down. */
private const val HEAD_SHARE = 0.09f // od-ignore: Space's max(9vh, 64px), a proportion

/** The top-level folders as Space's apps grid: a folder drawing with its name under it, then New folder. */
@Composable
private fun FolderApps(ctx: ScreenContext, folders: List<Node>, onNew: () -> Unit) {
    val unlocked by ctx.drive.unlockedVaults.collectAsState()
    BoxWithConstraints(Modifier.widthIn(max = widgetsMax()).fillMaxWidth()) {
        val tile = Tg.space.space96
        val columns = ((maxWidth + Tg.space.spaceInlineSm) / (tile + Tg.space.spaceInlineSm)).toInt().coerceAtLeast(2)
        val shown = folders.take(FOLDER_APPS)
        val items = buildList<@Composable () -> Unit> {
            shown.forEach { f ->
                add { AppTile(f.name, onClick = { ctx.openFolder(f.id) }) { FolderIcon(f, locked = f.vault != null && f.id !in unlocked, Modifier.fillMaxSize()) } }
            }
            if (folders.size > shown.size) add {
                AppTile(stringResource(Res.string.home_see_all), onClick = { ctx.navigate(Section.Drive) }) { GhostIcon(Lucide.HardDrive) }
            }
        }
        // Centred (owner, D-048), with a small + after the last folder instead of a New folder tile.
        val rows = items.chunked(columns)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackXl), horizontalAlignment = Alignment.CenterHorizontally) {
            rows.forEachIndexed { i, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineSm, Alignment.CenterHorizontally)) {
                    row.forEach { it() }
                    if (i == rows.lastIndex) AddFolderButton(onNew)
                }
            }
            if (rows.isEmpty()) AddFolderButton(onNew)
        }
    }
}

@Composable
private fun AppTile(name: String, onClick: () -> Unit, art: @Composable () -> Unit) {
    Column(
        Modifier.width(Tg.space.space96).clip(RoundedCornerShape(Tg.space.radiusControl))
            .clickable(role = Role.Button, onClick = onClick).padding(vertical = Tg.space.spaceInsetXs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm),
    ) {
        Box(Modifier.size(Tg.space.space64 + Tg.space.space2), contentAlignment = Alignment.Center) { art() }
        Text(name, style = Tg.type.bodyMd, color = Tg.colors.textPrimary, maxLines = 1, overflow = TextOverflow.MiddleEllipsis, textAlign = TextAlign.Center)
    }
}

/** A small round + that makes a top-level folder, centred on the folder drawings' line. */
@Composable
private fun AddFolderButton(onNew: () -> Unit) {
    val label = stringResource(Res.string.drive_new_folder)
    val shape = RoundedCornerShape(Tg.space.radiusFull)
    Box(
        Modifier.padding(top = Tg.space.spaceInsetXs + (Tg.space.space64 + Tg.space.space2 - Tg.space.sizeControlMd) / 2)
            .size(Tg.space.sizeControlMd).clip(shape).background(Tg.colors.surfaceGlass)
            .border(Tg.space.borderWidth1, Tg.colors.surfaceGlassLineStrong, shape)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onNew)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(Lucide.Plus, null, tint = Tg.colors.iconDefault, modifier = Modifier.size(Tg.space.sizeIconSm)) }
}

/** Space's "add" icon: a quiet glass tile. */
@Composable
private fun GhostIcon(icon: ImageVector) {
    val shape = RoundedCornerShape(Tg.space.radius20)
    Box(
        Modifier.fillMaxSize().clip(shape).background(Tg.colors.surfaceGlass).border(Tg.space.borderWidth1, Tg.colors.surfaceGlassLineStrong, shape),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Tg.colors.iconDefault, modifier = Modifier.size(Tg.space.space32)) }
}

/** An empty Drive: what goes here, and the first thing to do, on a glass card. */
@Composable
private fun EmptyHome(ctx: ScreenContext) {
    val shape = RoundedCornerShape(Tg.space.radiusContainer)
    Box(
        Modifier.widthIn(max = Tg.space.space96 * 5 + Tg.space.space64).fillMaxWidth().clip(shape).background(Tg.colors.surfaceGlass)
            .border(Tg.space.borderWidth1, Tg.colors.surfaceGlassLine, shape).padding(Tg.space.spaceInsetMd),
    ) {
        EmptyState(Lucide.Upload, stringResource(Res.string.home_empty_title), stringResource(Res.string.home_empty_body)) {
            TgButton(stringResource(Res.string.common_upload), {
                ctx.platform.pickFiles { picked, del ->
                    ctx.scope.launch { ctx.transfers.upload(picked, DriveState.ROOT, del); ctx.sayUploading(picked) }
                }
            }, icon = Lucide.Upload)
        }
    }
}

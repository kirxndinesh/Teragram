package com.teragram.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Clapperboard
import com.composables.icons.lucide.ListVideo
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Image
import com.composables.icons.lucide.Radio
import com.composables.icons.lucide.Play
import com.teragram.core.drive.Node
import com.teragram.core.media.EpisodeParser
import com.teragram.core.media.MediaLibrary
import com.teragram.core.media.Show
import com.teragram.core.media.formatDuration
import com.teragram.ui.app.SpaceEmpty
import com.teragram.ui.app.ScreenContext
import com.teragram.ui.app.ThumbnailCache
import com.teragram.ui.app.MediaArt
import com.teragram.ui.app.NodeThumbnail
import com.teragram.ui.app.formatCount
import com.teragram.ui.app.rise
import com.teragram.ui.components.ButtonKind
import com.teragram.ui.components.MiddleText
import com.teragram.ui.components.ProgressLine
import com.teragram.ui.components.TgButton
import com.teragram.ui.components.TgIconButton
import com.teragram.ui.components.softShadow
import com.teragram.ui.platform.prefersReducedMotion
import com.teragram.ui.res.*
import com.teragram.ui.theme.Tg
import com.teragram.ui.theme.spaceTween
import ds.tokens.DsMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The billboard takes this share of the window's height, within [heroMin] and [heroMax]. */
private const val HERO_SHARE = 0.62f // od-ignore: billboard height as a share of the window, a proportion
/** A featured title stays this long before the billboard moves on (not a transition duration). */
private const val FEATURE_DWELL_MS = 8_000L // od-ignore: billboard dwell time, an interval and not a motion token
/** Tiles grow a little under the pointer, as on streaming apps. */
private const val TILE_ZOOM = 1.05f // od-ignore: tile hover zoom, no scale token for it
private const val FEATURED = 5

/**
 * Media as a streaming library (MED-6, MED-7): a billboard that cycles through what to watch next,
 * then rows of 16:9 tiles. Videos without a frame from Telegram get a drawn title card, never an empty box.
 */
@Composable
fun MediaScreen(ctx: ScreenContext, startLinking: Boolean = false, linkMultiple: Boolean = false) {
    val state by ctx.drive.state.collectAsState()
    val lib = remember(state) { MediaLibrary.from(state) }
    var show by remember { mutableStateOf<String?>(null) }
    var linking by remember { mutableStateOf(startLinking) }
    // Back from a show's page returns to the library instead of leaving Media.
    ctx.platform.BackHandler(show != null) { show = null }

    Box(Modifier.fillMaxSize().background(Tg.colors.surfaceBase)) {
        val openShow = show?.let { title -> lib.shows.firstOrNull { it.title == title } }
        when {
            openShow != null -> ShowPage(ctx, openShow) { show = null }
            // The library is the Movies channel plus any folder added to it (D-040).
            lib.videos.isEmpty() -> SpaceEmpty(
                Lucide.Clapperboard,
                stringResource(if (state.nodes.values.any { it.library }) Res.string.media_library_empty_title else Res.string.media_empty_title),
                stringResource(if (state.nodes.values.any { it.library }) Res.string.media_library_empty_body else Res.string.media_empty_body),
            ) { TgButton(stringResource(Res.string.channel_link_media), { linking = true }, kind = ButtonKind.Secondary, icon = Lucide.Radio, small = true) }
            else -> {
                val showOf = { n: Node -> lib.shows.firstOrNull { s -> s.episodes.any { it.node.id == n.id } } }
                val featured = remember(lib) { (lib.continueWatching.take(2) + lib.recentlyAdded).distinctBy { it.id }.take(FEATURED) }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Tg.space.space64)) {
                    item(key = "hero") { Billboard(ctx, featured) { n -> showOf(n)?.let { show = it.title } } }
                    if (lib.continueWatching.isNotEmpty()) item(key = "cw") {
                        Rail(stringResource(Res.string.media_continue_watching), 1) { items(lib.continueWatching, key = { it.id }) { VideoTile(ctx, it) } }
                    }
                    item(key = "new") { Rail(stringResource(Res.string.media_recently_added), 2) { items(lib.recentlyAdded, key = { it.id }) { VideoTile(ctx, it) } } }
                    if (lib.shows.isNotEmpty()) item(key = "shows") {
                        Rail(stringResource(Res.string.media_shows), 3) { items(lib.shows, key = { it.title }) { s -> ShowTile(ctx, s) { show = s.title } } }
                    }
                    if (lib.films.isNotEmpty()) item(key = "films") {
                        Rail(stringResource(Res.string.media_films), 4) { items(lib.films, key = { it.id }) { VideoTile(ctx, it) } }
                    }
                    item(key = "add") {
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val side = if (maxWidth < Tg.space.sizeBreakpointMedium) Tg.space.spaceInsetMd else Tg.space.space48
                            Box(Modifier.padding(horizontal = side, vertical = Tg.space.spaceStackXl)) {
                                TgButton(stringResource(Res.string.channel_link_media), { linking = true }, kind = ButtonKind.Secondary, icon = Lucide.Radio, small = true)
                            }
                        }
                    }
                }
            }
        }
    }
    if (linking) LinkChannelDialog(ctx, library = !linkMultiple, onDismiss = { linking = false }, multiple = linkMultiple)
}

// ---- Billboard ----

@Composable
private fun heroHeight(windowHeight: Dp): Dp =
    (windowHeight * HERO_SHARE).coerceIn(Tg.space.space96 * 3 + Tg.space.space32, Tg.space.space96 * 6)

/** The hero: full-bleed art, a fade into the page, the title and Play. It moves on every 8 s unless hovered. */
@Composable
private fun Billboard(ctx: ScreenContext, featured: List<Node>, onEpisodes: (Node) -> Unit) {
    if (featured.isEmpty()) return
    var index by remember(featured) { mutableIntStateOf(0) }
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    val reduced = prefersReducedMotion()
    LaunchedEffect(index, hovered, featured) {
        if (featured.size > 1 && !hovered && !reduced) { delay(FEATURE_DWELL_MS); index = (index + 1) % featured.size }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().hoverable(hover)) {
        val phone = maxWidth < Tg.space.sizeBreakpointMedium
        val height = heroHeight(if (phone) maxWidth * 1.4f else maxWidth * 0.5f)
        Crossfade(featured[index.coerceIn(featured.indices)], Modifier.fillMaxWidth().height(height), animationSpec = spaceTween(DsMotion.durationWindowMs), label = "feature") { node ->
            Box(Modifier.fillMaxSize()) {
                BackdropArt(ctx, node, Modifier.fillMaxSize())
                Scrims(phone)
                HeroText(ctx, node, phone, Modifier.align(Alignment.BottomStart), onEpisodes)
            }
        }
        if (featured.size > 1) Row(
            Modifier.align(Alignment.BottomEnd).padding(end = if (phone) Tg.space.spaceInsetMd else Tg.space.space48, bottom = Tg.space.spaceInsetLg),
            horizontalArrangement = Arrangement.spacedBy(Tg.space.space6),
        ) {
            featured.indices.forEach { i ->
                val on = i == index
                val w by androidx.compose.animation.core.animateDpAsState(if (on) Tg.space.space24 else Tg.space.space8, spaceTween(DsMotion.durationLayerMs), label = "dot")
                Box(
                    Modifier.size(w, Tg.space.space8).clip(CircleShape)
                        .background(if (on) Tg.colors.textPrimary else Tg.colors.textTertiary)
                        .clickable(role = Role.Tab, onClickLabel = stringResource(Res.string.media_feature_n, formatCount(i + 1))) { index = i },
                )
            }
        }
    }
}

/** The left and bottom fades that keep the title readable on any frame. */
@Composable
private fun Scrims(phone: Boolean) {
    val page = Tg.colors.surfaceBase
    // A light tint over the whole frame, a deeper fade at the foot, and on wide windows one from the left,
    // so the title reads on a bright sky as well as a dark scene.
    Box(Modifier.fillMaxSize().background(page.copy(alpha = if (phone) 0.3f else 0.15f)))
    // On a phone the text covers the lower half, so the fade starts higher.
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Transparent, (if (phone) 0.2f else 0.35f) to Color.Transparent, (if (phone) 0.55f else 0.8f) to page.copy(alpha = 0.85f), 1f to page)))
    if (!phone) Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to page.copy(alpha = 0.9f), 0.6f to Color.Transparent)))
}

@Composable
private fun HeroText(ctx: ScreenContext, node: Node, phone: Boolean, modifier: Modifier, onEpisodes: (Node) -> Unit) {
    val inProgress = MediaLibrary.isInProgress(node)
    val episode = EpisodeParser.parse(node.name)
    Column(
        modifier.widthIn(max = Tg.space.space96 * 6)
            .padding(start = if (phone) Tg.space.spaceInsetMd else Tg.space.space48, end = Tg.space.spaceInsetMd, bottom = if (phone) Tg.space.space48 else Tg.space.space64)
            .rise(0),
        verticalArrangement = Arrangement.spacedBy(Tg.space.space8),
    ) {
        Text(
            stringResource(if (inProgress) Res.string.media_continue_watching else Res.string.media_new),
            style = Tg.type.labelLg, color = Tg.colors.textAccent,
        )
        Text(
            episode?.show ?: EpisodeParser.filmTitle(node.name), style = if (phone) Tg.type.headlineMd else Tg.type.displayMd, color = Tg.colors.textPrimary,
            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() },
        )
        Text(heroFacts(node), style = Tg.type.bodyLg, color = Tg.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (inProgress) ProgressLine(node.positionMs.toFloat() / node.durationMs, Modifier.width(Tg.space.space96 * 2 + Tg.space.space64))
        Spacer(Modifier.height(Tg.space.space8))
        Row(horizontalArrangement = Arrangement.spacedBy(Tg.space.space8)) {
            TgButton(stringResource(if (inProgress) Res.string.media_resume else Res.string.media_play), { ctx.platform.play(node) }, icon = Lucide.Play)
            if (episode != null) TgButton(stringResource(Res.string.media_episodes_open), { onEpisodes(node) }, kind = ButtonKind.Secondary, icon = Lucide.ListVideo)
        }
    }
}

/** "S1 E3, 2016, 2:14:00, 40:00 left": what the billboard says under the title. */
@Composable
private fun heroFacts(node: Node): String {
    val ep = EpisodeParser.parse(node.name)
    return listOfNotNull(
        ep?.let { stringResource(Res.string.media_up_next, formatCount(it.season), formatCount(it.episode)) },
        EpisodeParser.year(node.name)?.toString(),
        if (node.durationMs > 0) formatDuration((node.durationMs / 1000).toInt()) else null,
        if (MediaLibrary.isInProgress(node)) stringResource(Res.string.media_time_left, formatDuration(((node.durationMs - node.positionMs) / 1000).toInt())) else null,
    ).joinToString(", ").ifEmpty { node.facts() }
}

/** The video's own frame, large; a drawn title card when Telegram has none. */
@Composable
private fun BackdropArt(ctx: ScreenContext, node: Node, modifier: Modifier) {
    var art by remember(node.id) { mutableStateOf(ThumbnailCache.peek("t:${node.id}:1280")) }
    LaunchedEffect(node.id) { if (art == null) art = runCatching { ThumbnailCache.full(ctx.drive, node, 1280) }.getOrNull() }
    Box(modifier) {
        MediaArt(ctx.app, node, "w1280", 1600, Modifier.fillMaxSize()) {
            val a = art
            if (a != null) Image(a, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else TitleArt(node.id, null, Modifier.fillMaxSize())
        }
    }
}

// ---- Rows ----

/** A titled row of tiles with arrows at its ends on hover (pointer devices). */
@Composable
private fun Rail(title: String, step: Int, content: LazyListScope.() -> Unit) {
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = Tg.space.space24).rise(step)) {
        val phone = maxWidth < Tg.space.sizeBreakpointMedium
        val side = if (phone) Tg.space.spaceInsetMd else Tg.space.space48
        // An arrow moves the row on by most of its width.
        val page = with(androidx.compose.ui.platform.LocalDensity.current) { (maxWidth * 0.8f).toPx() }
        Column(Modifier.hoverable(hover)) {
            Text(
                title, style = Tg.type.titleMd, color = Tg.colors.textPrimary,
                modifier = Modifier.padding(start = side, end = side, bottom = Tg.space.space12).semantics { heading() },
            )
            Box {
                LazyRow(
                    state = list, contentPadding = PaddingValues(horizontal = side),
                    horizontalArrangement = Arrangement.spacedBy(Tg.space.space12),
                    // Room for a tile to grow on hover without being cut off.
                    modifier = Modifier.padding(vertical = Tg.space.space4),
                    content = content,
                )
                if (hovered && list.canScrollBackward) RailArrow(Lucide.ChevronLeft, stringResource(Res.string.media_row_back), Modifier.align(Alignment.CenterStart)) {
                    scope.launch { list.animateScrollBy(-page, spaceTween(DsMotion.durationWindowMs)) }
                }
                if (hovered && list.canScrollForward) RailArrow(Lucide.ChevronRight, stringResource(Res.string.media_row_on), Modifier.align(Alignment.CenterEnd)) {
                    scope.launch { list.animateScrollBy(page, spaceTween(DsMotion.durationWindowMs)) }
                }
            }
        }
    }
}

@Composable
private fun RailArrow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.padding(horizontal = Tg.space.space8).size(Tg.space.space40).clip(CircleShape)
            .background(Tg.colors.surfaceOverlay).border(Tg.space.borderWidth1, Tg.colors.surfaceGlassLineStrong, CircleShape)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = Tg.colors.textPrimary, modifier = Modifier.size(Tg.space.sizeIconMd)) }
}

/** A 16:9 tile: the frame (or title card), a play mark and progress; its name and facts under it. */
@Composable
private fun VideoTile(ctx: ScreenContext, node: Node) {
    val label = title(node)
    Tile(
        art = { m -> MediaArt(ctx.app, node, "w780", 640, m) { NodeThumbnail(ctx.drive, node, m, maxDimension = 480) { TitleArt(node.id, label, Modifier.fillMaxSize()) } } },
        title = label, facts = subtitle(node),
        progress = if (MediaLibrary.isInProgress(node)) node.positionMs.toFloat() / node.durationMs else null,
        watched = MediaLibrary.isFinished(node),
        actionLabel = stringResource(Res.string.media_play_title, label),
    ) { ctx.platform.play(node) }
}

@Composable
private fun ShowTile(ctx: ScreenContext, show: Show, onOpen: () -> Unit) {
    val first = show.episodes.first().node
    Tile(
        art = { m -> MediaArt(ctx.app, first, "w780", 640, m) { NodeThumbnail(ctx.drive, first, m, maxDimension = 480) { TitleArt(show.title, show.title, Modifier.fillMaxSize()) } } },
        title = show.title,
        facts = stringResource(
            Res.string.media_show_facts,
            pluralStringResource(Res.plurals.media_seasons, show.seasons.size, formatCount(show.seasons.size)),
            pluralStringResource(Res.plurals.media_episodes, show.count, formatCount(show.count)),
        ),
        progress = null, watched = false, actionLabel = show.title, onClick = onOpen,
    )
}

@Composable
private fun Tile(
    art: @Composable (Modifier) -> Unit,
    title: String,
    facts: String,
    progress: Float?,
    watched: Boolean,
    actionLabel: String,
    onClick: () -> Unit,
) {
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    val reduced = prefersReducedMotion()
    val zoom by animateFloatAsState(if (hovered && !reduced) TILE_ZOOM else 1f, spaceTween(DsMotion.durationLayerMs), label = "tile")
    val shape = RoundedCornerShape(Tg.space.radius8)
    BoxWithConstraints {
        Column(
            Modifier.width(Tg.space.space96 * 2 + Tg.space.space64)
                .hoverable(hover).clickable(hover, indication = null, role = Role.Button, onClickLabel = actionLabel, onClick = onClick),
            verticalArrangement = Arrangement.spacedBy(Tg.space.space4),
        ) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                    .graphicsLayer { scaleX = zoom; scaleY = zoom }
                    .then(if (hovered) Modifier.softShadow(Tg.space.sizeElevationPanel, shape) else Modifier)
                    .clip(shape).background(Tg.colors.bgNeutralSubtle),
            ) {
                art(Modifier.fillMaxSize())
                if (hovered) Box(
                    Modifier.align(Alignment.Center).size(Tg.space.space48).clip(CircleShape).background(Tg.colors.overlayScrim),
                    contentAlignment = Alignment.Center,
                ) { Icon(Lucide.Play, null, tint = Tg.colors.textPrimary, modifier = Modifier.size(Tg.space.sizeIconMd)) }
                if (watched) Box(
                    Modifier.align(Alignment.TopEnd).padding(Tg.space.space8).size(Tg.space.space24).clip(CircleShape).background(Tg.colors.overlayScrim),
                    contentAlignment = Alignment.Center,
                ) { Icon(Lucide.Check, stringResource(Res.string.media_watched), tint = Tg.colors.textPrimary, modifier = Modifier.size(Tg.space.space16)) }
                if (progress != null) ProgressLine(progress, Modifier.align(Alignment.BottomCenter).padding(Tg.space.space8))
            }
            Spacer(Modifier.height(Tg.space.space4))
            Text(title, style = Tg.type.bodyMd, color = Tg.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(facts, style = Tg.type.labelSm, color = Tg.colors.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * A drawn title card for a video Telegram has no frame for: two of the file-kind tones picked from the
 * title, a darker foot, and the title set large. Never an empty grey box.
 */
@Composable
private fun TitleArt(seed: String, title: String?, modifier: Modifier) {
    val tones = listOf(
        Tg.colors.iconKindVideo, Tg.colors.iconKindAudio, Tg.colors.iconKindImage, Tg.colors.iconKindCode,
        Tg.colors.iconKindSheet, Tg.colors.iconKindSlides, Tg.colors.iconKindPdf, Tg.colors.iconKindDoc,
    )
    val h = seed.hashCode().let { if (it == Int.MIN_VALUE) 0 else kotlin.math.abs(it) }
    val a = tones[h % tones.size]
    val b = tones[(h / tones.size + 3) % tones.size]
    val page = Tg.colors.surfaceBase
    Box(
        modifier.background(Brush.linearGradient(listOf(a, b)))
            .background(Brush.verticalGradient(0f to page.copy(alpha = 0.25f), 1f to page.copy(alpha = 0.75f))),
        contentAlignment = Alignment.BottomStart,
    ) {
        if (title != null) Text(
            title, style = Tg.type.titleLg, color = Tg.colors.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(Tg.space.space12),
        )
    }
}

// ---- A show's page ----

/** A show's page (MED-7): its billboard with Up next, a season switch, then the episodes. */
@Composable
private fun ShowPage(ctx: ScreenContext, show: Show, onBack: () -> Unit) {
    val next = show.upNext
    val seasons = show.seasons.keys.sorted()
    var season by remember(show.title) { mutableIntStateOf(next.episode.season) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val phone = maxWidth < Tg.space.sizeBreakpointMedium
        val side = if (phone) Tg.space.spaceInsetMd else Tg.space.space48
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Tg.space.space64)) {
            item(key = "hero") {
                Box(Modifier.fillMaxWidth().height(heroHeight(if (phone) maxWidth * 1.2f else maxWidth * 0.42f))) {
                    BackdropArt(ctx, next.node, Modifier.fillMaxSize())
                    Scrims(phone)
                    Column(
                        Modifier.align(Alignment.BottomStart).padding(start = side, end = side, bottom = Tg.space.space32),
                        verticalArrangement = Arrangement.spacedBy(Tg.space.space8),
                    ) {
                        Text(show.title, style = if (phone) Tg.type.headlineMd else Tg.type.displayMd, color = Tg.colors.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
                        Text(
                            stringResource(
                                Res.string.media_show_facts,
                                pluralStringResource(Res.plurals.media_seasons, show.seasons.size, formatCount(show.seasons.size)),
                                pluralStringResource(Res.plurals.media_episodes, show.count, formatCount(show.count)),
                            ),
                            style = Tg.type.bodyLg, color = Tg.colors.textSecondary,
                        )
                        Spacer(Modifier.height(Tg.space.space8))
                        TgButton(
                            stringResource(
                                if (MediaLibrary.isInProgress(next.node)) Res.string.media_resume_episode else Res.string.media_play_episode,
                                formatCount(next.episode.season), formatCount(next.episode.episode),
                            ),
                            { ctx.platform.play(next.node) }, icon = Lucide.Play,
                        )
                    }
                    TgIconButton(Lucide.ChevronLeft, stringResource(Res.string.media_back), onBack, modifier = Modifier.padding(Tg.space.spaceInsetMd))
                }
            }
            if (seasons.size > 1) item(key = "seasons") {
                LazyRow(contentPadding = PaddingValues(horizontal = side, vertical = Tg.space.space16), horizontalArrangement = Arrangement.spacedBy(Tg.space.space6)) {
                    items(seasons) { s ->
                        TgButton(stringResource(Res.string.media_season, formatCount(s)), { season = s }, kind = if (s == season) ButtonKind.Primary else ButtonKind.Secondary, small = true)
                    }
                }
            } else item(key = "season") {
                Text(stringResource(Res.string.media_season, formatCount(season)), style = Tg.type.titleMd, color = Tg.colors.textPrimary, modifier = Modifier.padding(start = side, top = Tg.space.space24, bottom = Tg.space.space12))
            }
            items(show.seasons[season].orEmpty(), key = { it.node.id }) { ep -> EpisodeRow(ctx, ep.node, ep.episode.episode, side, phone) }
        }
    }
}

@Composable
private fun EpisodeRow(ctx: ScreenContext, node: Node, number: Int, side: Dp, phone: Boolean) {
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    Row(
        Modifier.fillMaxWidth().padding(horizontal = side - Tg.space.space8)
            .clip(RoundedCornerShape(Tg.space.radius12))
            .background(if (hovered) Tg.colors.bgItemHover else Color.Transparent)
            .hoverable(hover).clickable(role = Role.Button) { ctx.platform.play(node) }
            .padding(Tg.space.space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Tg.space.space16),
    ) {
        if (!phone) Text(formatCount(number), style = Tg.type.titleLg, color = Tg.colors.textTertiary, modifier = Modifier.width(Tg.space.space32))
        Box(
            Modifier.width(if (phone) Tg.space.space96 + Tg.space.space32 else Tg.space.space96 * 2).aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(Tg.space.radius8)).background(Tg.colors.bgNeutralSubtle),
        ) {
            NodeThumbnail(ctx.drive, node, Modifier.fillMaxSize(), maxDimension = 320) { TitleArt(node.id, null, Modifier.fillMaxSize()) }
            if (hovered) Box(Modifier.align(Alignment.Center).size(Tg.space.space40).clip(CircleShape).background(Tg.colors.overlayScrim), contentAlignment = Alignment.Center) {
                Icon(Lucide.Play, null, tint = Tg.colors.textPrimary, modifier = Modifier.size(Tg.space.sizeIconSm))
            }
            if (MediaLibrary.isInProgress(node)) ProgressLine(node.positionMs.toFloat() / node.durationMs, Modifier.align(Alignment.BottomCenter).padding(Tg.space.space4))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Tg.space.space2)) {
            Text(stringResource(Res.string.media_episode, formatCount(number)), style = Tg.type.titleSm, color = Tg.colors.textPrimary)
            MiddleText(node.name, style = Tg.type.bodySm, color = Tg.colors.textSecondary)
            Text(
                listOfNotNull(
                    if (node.durationMs > 0) formatDuration((node.durationMs / 1000).toInt()) else null,
                    if (MediaLibrary.isFinished(node)) stringResource(Res.string.media_watched) else null,
                ).joinToString(", "),
                style = Tg.type.labelSm, color = Tg.colors.textTertiary,
            )
        }
    }
}

@Composable
private fun title(node: Node): String =
    EpisodeParser.parse(node.name)?.let { stringResource(Res.string.media_episode_title, it.show, formatCount(it.season), formatCount(it.episode)) } ?: EpisodeParser.filmTitle(node.name)

@Composable
private fun subtitle(node: Node): String = listOfNotNull(
    EpisodeParser.year(node.name)?.toString(),
    if (node.durationMs > 0) formatDuration((node.durationMs / 1000).toInt()) else null,
    if (MediaLibrary.isInProgress(node)) stringResource(Res.string.media_time_left, formatDuration(((node.durationMs - node.positionMs) / 1000).toInt())) else null,
).joinToString(", ").ifEmpty { node.facts() }

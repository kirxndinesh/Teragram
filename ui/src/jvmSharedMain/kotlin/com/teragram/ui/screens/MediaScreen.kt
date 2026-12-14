package com.teragram.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Clapperboard
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Play
import com.teragram.core.drive.Node
import com.teragram.core.media.EpisodeParser
import com.teragram.core.media.FileKind
import com.teragram.core.media.MediaLibrary
import com.teragram.core.media.Show
import com.teragram.core.media.formatDuration
import com.teragram.ui.components.MiddleText
import com.teragram.ui.app.NodeThumbnail
import com.teragram.ui.app.ScreenContext
import com.teragram.ui.app.formatCount
import com.teragram.ui.components.ButtonKind
import com.teragram.ui.components.EmptyState
import com.teragram.ui.components.FileGlyph
import com.teragram.ui.components.ProgressLine
import com.teragram.ui.components.TgButton
import com.teragram.ui.components.TgIconButton
import com.teragram.ui.res.*
import com.teragram.ui.theme.Tg
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Media (MED-6): every video in the Drive, presented like a streaming service (theatre mood). */
@Composable
fun MediaScreen(ctx: ScreenContext) {
    val state by ctx.drive.state.collectAsState()
    val lib = remember(state) { MediaLibrary.from(state) }
    var show by remember { mutableStateOf<String?>(null) }
    // Back from a show's page returns to the library instead of leaving Media.
    ctx.platform.BackHandler(show != null) { show = null }

    Box(Modifier.fillMaxSize()) {
        val openShow = show?.let { title -> lib.shows.firstOrNull { it.title == title } }
        when {
            openShow != null -> ShowPage(ctx, openShow) { show = null }
            lib.videos.isEmpty() -> Box(Modifier.fillMaxSize().padding(Tg.space.spaceInsetXl)) {
                EmptyState(
                    Lucide.Clapperboard, stringResource(Res.string.media_empty_title),
                    stringResource(Res.string.media_empty_body),
                )
            }
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Tg.space.spaceSectionMd)) {
                item { Hero(ctx, lib.continueWatching.firstOrNull() ?: lib.recentlyAdded.first()) }
                if (lib.continueWatching.isNotEmpty()) item { Shelf(stringResource(Res.string.media_continue_watching)) { items(lib.continueWatching, key = { it.id }) { Poster(ctx, it, wide = true) } } }
                item { Shelf(stringResource(Res.string.media_recently_added)) { items(lib.recentlyAdded, key = { it.id }) { Poster(ctx, it, wide = true) } } }
                if (lib.shows.isNotEmpty()) item {
                    Shelf(stringResource(Res.string.media_shows)) { items(lib.shows, key = { it.title }) { s -> ShowCard(ctx, s) { show = s.title } } }
                }
                if (lib.films.isNotEmpty()) item { Shelf(stringResource(Res.string.media_films)) { items(lib.films, key = { it.id }) { Poster(ctx, it, wide = true) } } }
            }
        }
    }
}

@Composable
private fun Hero(ctx: ScreenContext, node: Node) {
    // Big artwork only when the video has a frame to show; otherwise a compact title block
    // (an empty dark box is not a hero).
    var art by remember(node.id) { mutableStateOf(com.teragram.ui.app.ThumbnailCache.peek("t:${node.id}:1280")) }
    androidx.compose.runtime.LaunchedEffect(node.id) { if (art == null) art = runCatching { com.teragram.ui.app.ThumbnailCache.full(ctx.drive, node, 1280) }.getOrNull() }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val height: Dp = if (art != null) (maxWidth * 0.42f).coerceIn(Tg.space.space96 * 2, Tg.space.space96 * 4) else Tg.space.space96 * 2
        Box(Modifier.fillMaxWidth().height(height)) {
            art?.let {
                androidx.compose.foundation.Image(it, null, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Tg.colors.overlayScrim.copy(alpha = 0f), Tg.colors.surfaceRaised))))
            }
            Column(
                Modifier.align(Alignment.BottomStart).padding(Tg.space.spaceInsetXl),
                verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm),
            ) {
                Text(stringResource(if (MediaLibrary.isInProgress(node)) Res.string.media_continue_watching else Res.string.media_recently_added), style = Tg.type.labelLg, color = Tg.colors.textAccent)
                Text(title(node), style = Tg.type.headlineMd, color = Tg.colors.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(subtitle(node), style = Tg.type.bodyMd, color = Tg.colors.textSecondary)
                if (MediaLibrary.isInProgress(node)) ProgressLine(node.positionMs.toFloat() / node.durationMs, Modifier.width(Tg.space.space96 * 2))
                TgButton(stringResource(if (MediaLibrary.isInProgress(node)) Res.string.media_resume else Res.string.media_play), { ctx.platform.play(node) }, icon = Lucide.Play)
            }
        }
    }
}

@Composable
private fun Shelf(title: String, content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = Tg.space.spaceStackXl)) {
        Text(title, style = Tg.type.titleLg, color = Tg.colors.textPrimary, modifier = Modifier.padding(horizontal = Tg.space.spaceInsetXl, vertical = Tg.space.spaceStackSm))
        LazyRow(
            contentPadding = PaddingValues(horizontal = Tg.space.spaceInsetXl),
            horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineMd),
            content = content,
        )
    }
}

/** A 16:9 card with the video's own frame (or a quiet title card), title, facts and progress. */
@Composable
private fun Poster(ctx: ScreenContext, node: Node, wide: Boolean) {
    Column(
        Modifier.width(if (wide) Tg.space.space96 * 2 + Tg.space.space48 else Tg.space.space96 + Tg.space.space48)
            .clip(RoundedCornerShape(Tg.space.radiusNested)).clickable(role = Role.Button) { ctx.platform.play(node) }
            .padding(bottom = Tg.space.spaceInsetSm),
        verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackXs),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(Tg.space.radiusContainer - Tg.space.spaceInsetSm)).background(Tg.colors.bgNeutralSubtle)) {
            NodeThumbnail(ctx.drive, node, Modifier.fillMaxSize(), maxDimension = 480) {
                androidx.compose.material3.Icon(Lucide.Clapperboard, null, tint = Tg.colors.iconSubtle, modifier = Modifier.size(Tg.space.sizeIconLg))
            }
            if (MediaLibrary.isInProgress(node)) {
                ProgressLine(node.positionMs.toFloat() / node.durationMs, Modifier.align(Alignment.BottomCenter).padding(Tg.space.spaceInsetSm))
            }
        }
        Text(title(node), style = Tg.type.bodyMd, color = Tg.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle(node), style = Tg.type.bodySm, color = Tg.colors.textSecondary, maxLines = 1)
    }
}

@Composable
private fun ShowCard(ctx: ScreenContext, show: Show, onOpen: () -> Unit) {
    val first = show.episodes.first().node
    Column(
        Modifier.width(Tg.space.space96 * 2 + Tg.space.space48).clip(RoundedCornerShape(Tg.space.radiusNested)).clickable(role = Role.Button, onClick = onOpen)
            .padding(bottom = Tg.space.spaceInsetSm),
        verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackXs),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(Tg.space.radiusContainer - Tg.space.spaceInsetSm)).background(Tg.colors.bgNeutralSubtle)) {
            NodeThumbnail(ctx.drive, first, Modifier.fillMaxSize(), maxDimension = 480) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { FileGlyph(FileKind.Video, Tg.space.sizeControlLg) }
            }
        }
        Text(show.title, style = Tg.type.bodyMd, color = Tg.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            stringResource(
                Res.string.media_show_facts,
                pluralStringResource(Res.plurals.media_seasons, show.seasons.size, formatCount(show.seasons.size)),
                pluralStringResource(Res.plurals.media_episodes, show.count, formatCount(show.count)),
            ),
            style = Tg.type.bodySm, color = Tg.colors.textSecondary,
        )
    }
}

/** A show's page: up next, then every season's episodes (MED-7). */
@Composable
private fun ShowPage(ctx: ScreenContext, show: Show, onBack: () -> Unit) {
    val next = show.upNext
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(Tg.space.spaceInsetXl)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TgIconButton(Lucide.ChevronLeft, stringResource(Res.string.media_back), onBack)
                Text(show.title, style = Tg.type.headlineSm, color = Tg.colors.textPrimary, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(Tg.space.spaceStackMd))
            TgButton(
                stringResource(
                    if (MediaLibrary.isInProgress(next.node)) Res.string.media_resume_episode else Res.string.media_play_episode,
                    formatCount(next.episode.season), formatCount(next.episode.episode),
                ),
                { ctx.platform.play(next.node) }, icon = Lucide.Play,
            )
        }
        show.seasons.toSortedMap().forEach { (season, eps) ->
            item(key = "s$season") {
                Text(stringResource(Res.string.media_season, formatCount(season)), style = Tg.type.titleLg, color = Tg.colors.textPrimary, modifier = Modifier.padding(top = Tg.space.spaceStackXl, bottom = Tg.space.spaceStackSm))
            }
            items(eps, key = { it.node.id }) { ep ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(Tg.space.radiusNested)).clickable(role = Role.Button) { ctx.platform.play(ep.node) }
                        .padding(vertical = Tg.space.spaceInsetSm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(Tg.space.space96 + Tg.space.space64).aspectRatio(16f / 9f).clip(RoundedCornerShape(Tg.space.radiusNested)).background(Tg.colors.surfaceRaised)) {
                        NodeThumbnail(ctx.drive, ep.node, Modifier.fillMaxSize(), maxDimension = 320) {}
                        if (MediaLibrary.isInProgress(ep.node)) ProgressLine(ep.node.positionMs.toFloat() / ep.node.durationMs, Modifier.align(Alignment.BottomCenter).padding(Tg.space.space4))
                    }
                    Spacer(Modifier.width(Tg.space.spaceInlineMd))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(Res.string.media_episode, formatCount(ep.episode.episode)), style = Tg.type.titleSm, color = Tg.colors.textPrimary)
                        MiddleText(ep.node.name, style = Tg.type.bodySm, color = Tg.colors.textSecondary)
                        if (MediaLibrary.isFinished(ep.node)) Text(stringResource(Res.string.media_watched), style = Tg.type.labelMd, color = Tg.colors.textAccent)
                    }
                    TgButton(stringResource(Res.string.media_play), { ctx.platform.play(ep.node) }, kind = ButtonKind.Ghost)
                }
            }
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

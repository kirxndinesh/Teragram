package com.teragram.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Captions
import kotlinx.coroutines.flow.first
import androidx.compose.ui.input.pointer.pointerInput
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Gauge
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Maximize
import com.composables.icons.lucide.Minimize
import com.composables.icons.lucide.Pause
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Rewind
import com.composables.icons.lucide.SkipForward
import com.composables.icons.lucide.FastForward
import com.composables.icons.lucide.AudioLines
import com.teragram.core.app.TeragramCore
import com.teragram.core.drive.Node
import com.teragram.core.media.EpisodeParser
import com.teragram.core.media.MediaLibrary
import com.teragram.core.media.formatDuration
import com.teragram.ui.components.TgIconButton
import com.teragram.ui.res.*
import org.jetbrains.compose.resources.stringResource
import com.teragram.ui.theme.TheatreTheme
import com.teragram.ui.theme.Tg
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.openani.mediamp.PlaybackState
import org.openani.mediamp.compose.MediampPlayerSurface
import org.openani.mediamp.features.PlaybackSpeed
import org.openani.mediamp.features.audioTracks
import org.openani.mediamp.features.subtitleTracks
import org.openani.mediamp.playUri

/**
 * The desktop player (MED-1…8), drawn inside the main window over the app (D-045: the owner asked
 * for no separate player window). mpv reads the loopback stream, so it starts while the file
 * downloads and seeks re-aim the download. Resumes where you stopped, saves the position, and
 * moves to the next episode. Keys: Space play/pause, ←/→ 10 s, F full screen, Esc leaves full
 * screen, then the player.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PlayerLayer(core: TeragramCore, start: Node, fullScreen: Boolean, onFullScreen: (Boolean) -> Unit, onClose: () -> Unit) {
    // The player shows on the very next frame after the click (owner, D-054): mpv is made off the UI
    // thread, and until it's ready the layer already has the title, Back and the loading mark.
    val player = rememberTunedPlayer()
    if (player == null) PlayerOpening(start, fullScreen, onFullScreen, onClose)
    else PlayerContent(core, player, start, fullScreen, onFullScreen, onClose)
}

/** The film's title as the player shows it: "Show, S1 E3" for an episode, else the film's name. */
@Composable
private fun playerTitle(node: Node): String =
    EpisodeParser.parse(node.name)?.let { stringResource(Res.string.player_title_episode, it.show, it.season.toString(), it.episode.toString()) }
        ?: com.teragram.core.media.EpisodeParser.filmTitle(node.name).ifBlank { node.name }

/** The spinner and "Loading" in the middle of the player. */
@Composable
private fun LoadingMark(modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm)) {
        CircularProgressIndicator(color = Tg.colors.textPrimary)
        Text(stringResource(Res.string.player_loading), style = Tg.type.bodyMd, color = Tg.colors.textSecondary)
    }
}

/** The bar along the top: Back, and the title. */
@Composable
private fun PlayerTopBar(title: String, fullScreen: Boolean, onFullScreen: (Boolean) -> Unit, onClose: () -> Unit, modifier: Modifier) {
    Row(
        modifier.fillMaxWidth().background(Tg.colors.overlayScrim)
            .padding(start = if (fullScreen) Tg.space.spaceInsetSm else Tg.space.space80, end = Tg.space.spaceInsetLg, top = Tg.space.spaceInsetXs, bottom = Tg.space.spaceInsetXs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TgIconButton(Lucide.ArrowLeft, stringResource(Res.string.player_back), { if (fullScreen) onFullScreen(false); onClose() }, tint = Tg.colors.textPrimary)
        Spacer(Modifier.width(Tg.space.spaceInlineSm))
        Text(title, style = Tg.type.titleSm, color = Tg.colors.textPrimary, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
    }
}

/** The player in the moment before mpv is ready: dark, with Back, the title and the loading mark. Esc still closes it. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun PlayerOpening(node: Node, fullScreen: Boolean, onFullScreen: (Boolean) -> Unit, onClose: () -> Unit) {
    TheatreTheme {
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
        Box(
            Modifier.fillMaxSize().background(Tg.colors.surfaceSunken)
                .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
                .focusRequester(focus).focusable()
                .onKeyEvent { e ->
                    if (e.type == KeyEventType.KeyDown && e.key == Key.Escape) { if (fullScreen) onFullScreen(false) else onClose(); true } else false
                },
        ) {
            LoadingMark(Modifier.align(Alignment.Center))
            PlayerTopBar(playerTitle(node), fullScreen, onFullScreen, onClose, Modifier.align(Alignment.TopStart))
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun PlayerContent(
    core: TeragramCore, player: org.openani.mediamp.MediampPlayer, start: Node,
    fullScreen: Boolean, onFullScreen: (Boolean) -> Unit, onClose: () -> Unit,
) {
    var node by remember { mutableStateOf(start) }
        TheatreTheme {
            val scope = rememberCoroutineScope()
            val state by player.playbackState.collectAsState()
            val position by player.currentPositionMillis.collectAsState()
            val properties by player.mediaProperties.collectAsState()
            val duration = properties?.durationMillis ?: node.durationMs
            var controlsAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
            var showControls by remember { mutableStateOf(true) }
            var scrub by remember { mutableStateOf<Float?>(null) }
            var speed by remember { mutableFloatStateOf(1f) }
            val focus = remember { FocusRequester() }
            val title = playerTitle(node)
            val settings by core.settings.collectAsState()

            // Read the position now, save in the app's scope: this also runs while the window closes,
            // when the window's own scope is already cancelled.
            fun save() {
                val position = player.currentPositionMillis.value
                val length = player.mediaProperties.value?.durationMillis ?: node.durationMs
                val current = core.account.value?.drive?.state?.value?.get(node.id) ?: node
                if (length > 0 && position > 0) core.scope.launch { core.savePosition(current, position, length) }
            }

            LaunchedEffect(node.id) {
                val resume = if (MediaLibrary.isInProgress(node)) node.positionMs else 0L
                val asked = System.currentTimeMillis()
                player.playUri(core.streamUrl(node), playWhenReady = true, startPositionMillis = resume)
                // How long a film takes to start, without its name (logs never hold file names).
                val first = player.playbackState.first { it == PlaybackState.PLAYING || it == PlaybackState.ERROR }
                com.teragram.core.log.AppLog.info("player", "${first.name.lowercase()} after ${System.currentTimeMillis() - asked} ms, resume=${resume > 0}")
            }
            // Save every 30 s while playing, and on close.
            LaunchedEffect(node.id) { while (true) { delay(30_000); if (state == PlaybackState.PLAYING) save() } }
            // One dispose block, so the position is read before the player is closed.
            DisposableEffect(node.id) { onDispose { save() } }
            // The player itself is closed by rememberTunedPlayer, after this has read the position.
            DisposableEffect(Unit) { onDispose { save() } }
            // Next episode (MED-7).
            LaunchedEffect(state) {
                if (state == PlaybackState.FINISHED) {
                    save()
                    val lib = core.account.value?.drive?.state?.value?.let { MediaLibrary.from(it) }
                    val next = lib?.nextEpisode(node)
                    if (next != null && settings.autoplayNext) node = next
                }
            }
            // Controls fade after 3 s without the mouse moving (DESIGN.md: chrome recedes in theatre mood).
            LaunchedEffect(controlsAt, state) {
                showControls = true
                if (state == PlaybackState.PLAYING) { delay(3_000); showControls = false }
            }
            LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
            // The downloaded range ahead of the playhead, refreshed every second (Phase 2 timebar).
            var bufferedMs by remember(node.id) { mutableLongStateOf(0L) }
            LaunchedEffect(node.id, duration) {
                while (duration > 0) {
                    bufferedMs = core.bufferedAheadMs(node, player.currentPositionMillis.value, duration)
                    delay(1_000)
                }
            }

            fun seekBy(ms: Long) { player.seekTo((position + ms).coerceIn(0, maxOf(0, duration - 1000))); controlsAt = System.currentTimeMillis() }

            Box(
                // Opaque and click-eating, so nothing under the film reacts to the mouse.
                Modifier.fillMaxSize().background(Tg.colors.surfaceSunken)
                    .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
                    .focusRequester(focus).focusable()
                    .onPointerEvent(PointerEventType.Move) { controlsAt = System.currentTimeMillis() }
                    .onKeyEvent { e ->
                        if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
                        when (e.key) {
                            Key.Spacebar -> { if (state == PlaybackState.PLAYING) player.pause() else player.resume(); true }
                            Key.DirectionLeft -> { seekBy(-10_000); true }
                            Key.DirectionRight -> { seekBy(10_000); true }
                            Key.F -> { onFullScreen(!fullScreen); true }
                            Key.Escape -> { if (fullScreen) onFullScreen(false) else onClose(); true }
                            else -> false
                        }
                    },
            ) {
                MediampPlayerSurface(player, Modifier.fillMaxSize())
                if (state == PlaybackState.PAUSED_BUFFERING || state == PlaybackState.CREATED || state == PlaybackState.READY && position == 0L) {
                    LoadingMark(Modifier.align(Alignment.Center))
                }
                if (state == PlaybackState.ERROR) {
                    Text(
                        stringResource(Res.string.player_error),
                        style = Tg.type.bodyMd, color = Tg.colors.textSecondary, modifier = Modifier.align(Alignment.Center).padding(Tg.space.spaceInsetXl),
                    )
                }
                if (showControls || state != PlaybackState.PLAYING) {
                    // Back to where the film was opened from.
                    PlayerTopBar(title, fullScreen, onFullScreen, onClose, Modifier.align(Alignment.TopStart))
                    Column(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Tg.colors.overlayScrim)
                            .padding(horizontal = Tg.space.spaceInsetLg, vertical = Tg.space.spaceInsetSm),
                    ) {
                        if (duration > 0) {
                            BufferedBar(position, bufferedMs, duration)
                            Slider(
                                value = scrub ?: position.toFloat().coerceIn(0f, duration.toFloat()),
                                onValueChange = { scrub = it; controlsAt = System.currentTimeMillis() },
                                onValueChangeFinished = { scrub?.let { player.seekTo(it.toLong()) }; scrub = null },
                                valueRange = 0f..duration.toFloat(),
                                colors = SliderDefaults.colors(thumbColor = Tg.colors.bgActionPrimary, activeTrackColor = Tg.colors.bgActionPrimary, inactiveTrackColor = Tg.colors.bgNeutralSubtle),
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TgIconButton(if (state == PlaybackState.PLAYING) Lucide.Pause else Lucide.Play, stringResource(if (state == PlaybackState.PLAYING) Res.string.player_pause else Res.string.player_play), {
                                if (state == PlaybackState.PLAYING) player.pause() else player.resume()
                            }, tint = Tg.colors.textPrimary)
                            TgIconButton(Lucide.Rewind, stringResource(Res.string.player_back_10), { seekBy(-10_000) }, tint = Tg.colors.textPrimary)
                            TgIconButton(Lucide.FastForward, stringResource(Res.string.player_forward_10), { seekBy(10_000) }, tint = Tg.colors.textPrimary)
                            Spacer(Modifier.width(Tg.space.spaceInlineMd))
                            Text(
                                stringResource(
                                    Res.string.player_time,
                                    formatDuration(((scrub?.toLong() ?: position) / 1000).toInt()).ifEmpty { "0:00" },
                                    formatDuration((duration / 1000).toInt()),
                                ),
                                style = Tg.type.numericMd, color = Tg.colors.textSecondary,
                            )
                            Spacer(Modifier.weight(1f))
                            TrackMenu(player, speed) { speed = it }
                            core.account.value?.drive?.state?.value?.let { MediaLibrary.from(it).nextEpisode(node) }?.let { next ->
                                TgIconButton(Lucide.SkipForward, stringResource(Res.string.player_next_episode), { save(); node = next }, tint = Tg.colors.textPrimary)
                            }
                            TgIconButton(
                                if (fullScreen) Lucide.Minimize else Lucide.Maximize, stringResource(Res.string.player_full_screen),
                                { onFullScreen(!fullScreen) },
                                tint = Tg.colors.textPrimary,
                            )
                        }
                    }
                }
            }
        }
}

/**
 * A thin line under the seek bar showing what is already downloaded ahead of the playhead, so
 * seeking inside it is instant and seeking past it waits for Telegram.
 */
@Composable
private fun BufferedBar(positionMs: Long, bufferedMs: Long, durationMs: Long) {
    val start = (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    val end = ((positionMs + bufferedMs).toFloat() / durationMs).coerceIn(start, 1f)
    val track = Tg.colors.bgNeutralSubtle
    val fill = Tg.colors.textSecondary
    val label = stringResource(Res.string.player_buffered_ahead, formatDuration((bufferedMs / 1000).toInt()).ifEmpty { "0:00" })
    androidx.compose.foundation.Canvas(
        Modifier.fillMaxWidth().padding(horizontal = Tg.space.spaceInsetSm).height(Tg.space.space2)
            .semantics { contentDescription = label },
    ) {
        drawRect(track)
        if (end > start) drawRect(fill, topLeft = androidx.compose.ui.geometry.Offset(size.width * start, 0f), size = androidx.compose.ui.geometry.Size(size.width * (end - start), size.height))
    }
}

/** Speed, audio track and subtitles (MED-4, MED-8). */
@Composable
private fun TrackMenu(player: org.openani.mediamp.MediampPlayer, speed: Float, onSpeed: (Float) -> Unit) {
    var open by remember { mutableStateOf<String?>(null) }
    val audio = player.audioTracks
    val subs = player.subtitleTracks
    val audioList by (audio?.candidates ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsState(emptyList())
    val subList by (subs?.candidates ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsState(emptyList())
    Box {
        Row {
            TgIconButton(Lucide.Gauge, stringResource(Res.string.player_speed, speed.toString()), { open = "speed" }, tint = Tg.colors.textPrimary)
            if (audioList.size > 1) TgIconButton(Lucide.AudioLines, stringResource(Res.string.player_audio_track), { open = "audio" }, tint = Tg.colors.textPrimary)
            if (subList.isNotEmpty()) TgIconButton(Lucide.Captions, stringResource(Res.string.player_subtitles), { open = "subs" }, tint = Tg.colors.textPrimary)
        }
        DropdownMenu(open != null, { open = null }, containerColor = Tg.colors.surfaceOverlay) {
            when (open) {
                "speed" -> listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { s ->
                    DropdownMenuItem({ Text(stringResource(if (s == speed) Res.string.player_speed_option_selected else Res.string.player_speed_option, s.toString()), color = Tg.colors.textPrimary) }, {
                        player.features[PlaybackSpeed]?.set(s); onSpeed(s); open = null
                    })
                }
                "audio" -> audioList.forEach { t ->
                    DropdownMenuItem({ Text(t.name ?: t.labels.firstOrNull()?.value ?: stringResource(Res.string.player_audio_track_fallback, t.id.toString()), color = Tg.colors.textPrimary) }, { audio?.select(t); open = null })
                }
                "subs" -> {
                    DropdownMenuItem({ Text(stringResource(Res.string.player_subtitles_off), color = Tg.colors.textPrimary) }, { subs?.select(null); open = null })
                    subList.forEach { t ->
                        DropdownMenuItem({ Text(t.labels.firstOrNull()?.value ?: t.language ?: stringResource(Res.string.player_subtitles_fallback, t.id.toString()), color = Tg.colors.textPrimary) }, { subs?.select(t); open = null })
                    }
                }
            }
        }
    }
}

/**
 * mpv with start-up tuned for streams that arrive over Telegram (D-045): a short probe, so the
 * first frame doesn't wait for seconds of file to arrive first. Matroska uses mpv's own reader,
 * which doesn't probe; these help MP4 and the rest.
 */
@Composable
private fun rememberTunedPlayer(): org.openani.mediamp.MediampPlayer? {
    val player by androidx.compose.runtime.produceState<org.openani.mediamp.MediampPlayer?>(null) {
        var made: org.openani.mediamp.MediampPlayer? = null
        try {
            // Off the UI thread: the first one loads mpv's native libraries (D-054). Not cancellable,
            // so a player made after the layer closed is still closed below rather than leaked.
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO + kotlinx.coroutines.NonCancellable) {
                val asked = System.currentTimeMillis()
                newTunedPlayer().also {
                    made = it
                    com.teragram.core.log.AppLog.info("player", "made in ${System.currentTimeMillis() - asked} ms")
                }
            }
            kotlinx.coroutines.awaitCancellation()
        } finally {
            // After PlayerContent's dispose block has saved the position.
            made?.close()
        }
    }
    return player
}

private fun newTunedPlayer(): org.openani.mediamp.MediampPlayer =
    // A film clicked during start-up waits for the warm-up's load rather than starting a second one.
    MpvRuntime.awaitReady().let { org.openani.mediamp.mpv.MpvMediampPlayerFactory() }.create(Unit, kotlin.coroutines.EmptyCoroutineContext) { mpv ->
        mpv.option("demuxer-lavf-analyzeduration", "0.5")
        mpv.option("demuxer-lavf-probesize", "2000000")
        mpv.option("demuxer-lavf-probe-info", "nostreams")
        mpv.option("cache-pause-wait", "0.5")
    }

package com.teragram.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.rememberWindowState
import com.teragram.core.media.VideoItem
import com.teragram.core.media.formatDuration
import com.teragram.core.stream.LoopbackServer
import org.openani.mediamp.PlaybackState
import org.openani.mediamp.compose.MediampPlayerSurface
import org.openani.mediamp.compose.rememberMediampPlayer
import org.openani.mediamp.playUri

/**
 * Phase 0 spike player: mpv (via mediamp) reading the loopback stream. It also measures what the
 * seek matrix needs: time to first frame and time from each seek to playing again, printed as
 * `[seek-matrix]` lines on the console.
 */
@Composable
fun PlayerWindow(video: VideoItem, server: LoopbackServer, onClose: () -> Unit) {
    Window(
        onCloseRequest = onClose,
        title = video.name,
        state = rememberWindowState(size = DpSize(1100.dp, 680.dp)),
    ) {
        MaterialTheme(colorScheme = darkColorScheme()) {
            val player = rememberMediampPlayer()
            val state by player.playbackState.collectAsState()
            val position by player.currentPositionMillis.collectAsState()
            val properties by player.mediaProperties.collectAsState()
            val duration = properties?.durationMillis ?: (video.durationSeconds * 1000L)
            var waitingSince by remember { mutableStateOf(0L) }
            var label by remember { mutableStateOf("first frame") }

            LaunchedEffect(video.fileId) {
                val ext = video.name.substringAfterLast('.', "mp4")
                val url = server.urlFor(video.fileId, video.mimeType, ext)
                waitingSince = System.currentTimeMillis()
                label = "first frame"
                player.playUri(url)
            }
            LaunchedEffect(state) {
                if (state == PlaybackState.PLAYING && waitingSince > 0) {
                    println("[seek-matrix] $label: ${System.currentTimeMillis() - waitingSince} ms (${video.name})")
                    waitingSince = 0
                }
            }
            DisposableEffect(Unit) { onDispose { player.close() } }

            fun seek(to: Long, why: String) {
                waitingSince = System.currentTimeMillis()
                label = why
                player.seekTo(to.coerceIn(0, maxOf(0, duration - 1000)))
            }

            Column(Modifier.fillMaxSize().background(Color.Black)) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    MediampPlayerSurface(player, Modifier.fillMaxSize())
                    if (state == PlaybackState.PAUSED_BUFFERING || (state != PlaybackState.PLAYING && waitingSince > 0)) {
                        Text("Loading from Telegram…", color = Color.White)
                    }
                }
                if (duration > 0) {
                    Slider(
                        value = position.toFloat().coerceIn(0f, duration.toFloat()),
                        onValueChange = {},
                        onValueChangeFinished = null,
                        valueRange = 0f..duration.toFloat(),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    )
                }
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { if (state == PlaybackState.PLAYING) player.pause() else player.resume() }) {
                        Text(if (state == PlaybackState.PLAYING) "Pause" else "Play")
                    }
                    TextButton(onClick = { seek(position - 10_000, "back 10 s") }) { Text("−10 s") }
                    TextButton(onClick = { seek(position + 10_000, "forward 10 s") }) { Text("+10 s") }
                    TextButton(onClick = { seek(position + 600_000, "forward 10 min") }) { Text("+10 min") }
                    TextButton(onClick = { seek(duration - 30_000, "last 30 s") }) { Text("Last 30 s") }
                    Text(
                        "${formatDuration((position / 1000).toInt()).ifEmpty { "0:00" }} / ${formatDuration((duration / 1000).toInt())}  ·  $state",
                        color = Color.White,
                        modifier = Modifier.padding(start = 12.dp),
                    )
                }
            }
        }
    }
}

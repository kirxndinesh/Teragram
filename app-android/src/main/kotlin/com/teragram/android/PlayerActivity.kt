package com.teragram.android

import android.app.PictureInPictureParams
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.teragram.core.drive.Node
import com.teragram.core.media.MediaLibrary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The Android player (MED-1…8): ExoPlayer reading the loopback stream, so playback starts while
 * the file downloads and seeks re-aim the download. Resumes where you stopped, saves the position,
 * plays the next episode, and shrinks to picture-in-picture when you leave.
 */
class PlayerActivity : ComponentActivity() {
    private var player: ExoPlayer? = null
    private lateinit var node: Node
    private val core get() = (application as TeragramApp).core

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getStringExtra(EXTRA_NODE) ?: return finish()
        node = core.account.value?.drive?.state?.value?.get(id) ?: return finish()
        // The spinner shows from the first moment until the film plays, and while it buffers (D-054).
        val view = PlayerView(this).apply { keepScreenOn = true; setShowBuffering(PlayerView.SHOW_BUFFERING_ALWAYS) }
        setContentView(view)
        val p = ExoPlayer.Builder(this).setSeekBackIncrementMs(10_000).setSeekForwardIncrementMs(10_000).build()
        player = p
        view.player = p
        p.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) {
                    savePosition()
                    val lib = core.account.value?.drive?.state?.value?.let { MediaLibrary.from(it) }
                    val next = lib?.nextEpisode(node)
                    if (next != null && core.settings.value.autoplayNext) load(next) else finish()
                }
            }
        })
        load(node)
        lifecycleScope.launch { while (true) { delay(30_000); if (p.isPlaying) savePosition() } }
    }

    private fun load(n: Node) {
        node = n
        title = n.name
        val p = player ?: return
        p.setMediaItem(MediaItem.fromUri(core.streamUrl(n)), if (MediaLibrary.isInProgress(n)) n.positionMs else 0L)
        p.prepare()
        p.playWhenReady = true
    }

    private fun savePosition() {
        val p = player ?: return
        val duration = p.duration.takeIf { it > 0 } ?: return
        val current = core.account.value?.drive?.state?.value?.get(node.id) ?: node
        val position = p.currentPosition
        core.scope.launch { core.savePosition(current, position, duration) }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && player?.isPlaying == true) {
            runCatching { enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()) }
        }
    }

    override fun onStop() {
        super.onStop()
        savePosition()
        if (!isInPictureInPictureMode) player?.pause()
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_NODE = "node"
    }
}

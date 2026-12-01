package com.teragram.android

import android.app.Activity
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

/**
 * Phase 0 spike player: ExoPlayer reading the loopback stream. Logs `seek-matrix` timings
 * (first frame, and each seek until playing again) to Logcat for the matrix in docs/TESTING.md.
 */
class PlayerActivity : Activity() {
    private var player: ExoPlayer? = null
    private var waitingSince = 0L
    private var label = "first frame"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(EXTRA_URL) ?: return finish()
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val view = PlayerView(this)
        setContentView(view)

        val p = ExoPlayer.Builder(this).build()
        player = p
        view.player = p
        p.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying && waitingSince > 0) {
                    Log.i(TAG, "$label: ${SystemClock.elapsedRealtime() - waitingSince} ms ($title)")
                    waitingSince = 0
                }
            }

            override fun onPositionDiscontinuity(old: Player.PositionInfo, new: Player.PositionInfo, reason: Int) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                    waitingSince = SystemClock.elapsedRealtime()
                    label = "seek to ${new.positionMs / 1000}s"
                }
            }
        })
        waitingSince = SystemClock.elapsedRealtime()
        p.setMediaItem(MediaItem.fromUri(url))
        p.prepare()
        p.playWhenReady = true
    }

    override fun onStop() {
        super.onStop()
        player?.pause()
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_URL = "url"
        const val EXTRA_TITLE = "title"
        private const val TAG = "seek-matrix"
    }
}

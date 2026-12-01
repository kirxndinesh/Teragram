package com.teragram.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import com.teragram.ui.spike.SpikeApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as TeragramApp
        setContent {
            Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                SpikeApp(
                    session = app.session,
                    preferQr = false,
                    dark = isSystemInDarkTheme(),
                    onPlay = { video ->
                        val ext = video.name.substringAfterLast('.', "mp4")
                        val url = app.server.urlFor(video.fileId, video.mimeType, ext)
                        startActivity(
                            Intent(this@MainActivity, PlayerActivity::class.java)
                                .putExtra(PlayerActivity.EXTRA_URL, url)
                                .putExtra(PlayerActivity.EXTRA_TITLE, video.name),
                        )
                    },
                )
            }
        }
    }
}

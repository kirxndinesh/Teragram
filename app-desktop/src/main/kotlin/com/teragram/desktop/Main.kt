package com.teragram.desktop

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.teragram.core.media.VideoItem
import com.teragram.core.stream.LoopbackServer
import com.teragram.core.telegram.SessionConfig
import com.teragram.core.telegram.TelegramSession
import com.teragram.core.telegram.restrictToOwner
import com.teragram.desktop.security.DesktopKeyStore
import com.teragram.ui.spike.SpikeApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import net.harawata.appdirs.AppDirsFactory
import java.io.File

fun main() {
    // App data is keyed by the new identity so it never touches Teragram v1's data (D-009).
    val dataDir = File(AppDirsFactory.getInstance().getUserDataDir("com.teragram.drive", null, "Teragram")).restrictToOwner()
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val session = TelegramSession(
        SessionConfig(
            dataDirectory = dataDir,
            databaseKey = DesktopKeyStore(dataDir).databaseKey(),
            deviceModel = "Desktop",
            systemVersion = "${System.getProperty("os.name")} ${System.getProperty("os.version")}",
            applicationVersion = "0.1.0-spike",
        ),
        scope,
    )
    session.start()
    val server = LoopbackServer.forTelegram(session, scope)

    application {
        var playing by remember { mutableStateOf<VideoItem?>(null) }
        Window(
            onCloseRequest = { server.close(); exitApplication() },
            title = "Teragram (Phase 0 spike)",
            state = rememberWindowState(size = DpSize(960.dp, 680.dp)),
        ) {
            SpikeApp(session = session, preferQr = true, dark = isSystemInDarkTheme(), onPlay = { playing = it })
        }
        playing?.let { video ->
            PlayerWindow(video = video, server = server, onClose = { playing = null })
        }
    }
}

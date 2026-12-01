package com.teragram.android

import android.app.Application
import android.os.Build
import com.teragram.core.stream.LoopbackServer
import com.teragram.core.telegram.SessionConfig
import com.teragram.core.telegram.TelegramSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File

/** Holds the one Telegram session and the loopback stream server for the whole process. */
class TeragramApp : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    lateinit var session: TelegramSession
        private set
    val server: LoopbackServer by lazy { LoopbackServer.forTelegram(session, scope) }

    override fun onCreate() {
        super.onCreate()
        session = TelegramSession(
            SessionConfig(
                dataDirectory = File(filesDir, "telegram").apply { mkdirs() },
                databaseKey = AndroidKeyStore(filesDir).databaseKey(),
                deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
                systemVersion = "Android ${Build.VERSION.RELEASE}",
                applicationVersion = "0.1.0-spike",
            ),
            scope,
        )
        session.start()
    }
}

package com.teragram.desktop.tools

import com.teragram.core.auth.AuthState
import com.teragram.core.telegram.DriveChannels
import com.teragram.core.telegram.SessionConfig
import com.teragram.core.telegram.TelegramSession
import com.teragram.desktop.security.DesktopKeyStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import net.harawata.appdirs.AppDirsFactory
import java.io.File

/**
 * Read-only check of the Teragram channels in the signed-in account (D-069): which channels carry
 * Teragram's markers and how many messages each holds. Prints chat IDs, Teragram's own channel
 * titles and counts, never message text or file names. Run it with the app quit: TDLib's database
 * can only be open once. `./gradlew :app-desktop:driveDoctor`
 */
fun main(): Unit = runBlocking {
    val dataDir = File(AppDirsFactory.getInstance().getUserDataDir("com.teragram.drive", null, "Teragram"))
    val session = TelegramSession(
        SessionConfig(
            dataDirectory = File(dataDir, "telegram"),
            databaseKey = DesktopKeyStore(dataDir).databaseKey(),
            deviceModel = "Desktop", systemVersion = System.getProperty("os.version"), applicationVersion = "doctor",
        ),
        CoroutineScope(SupervisorJob() + Dispatchers.IO),
    )
    session.start()
    val state = withTimeout(60_000) { session.authState.first { it is AuthState.Ready || it is AuthState.WaitPhone || it is AuthState.WaitQr } }
    if (state !is AuthState.Ready) { println("Not signed in."); kotlin.system.exitProcess(1) }
    val channels = DriveChannels(session)
    println("Chats: ${channels.allChats().size}")
    for (c in channels.survey(count = true).sortedBy { it.kind }) {
        val title = if (c.kind == "Folder") "(folder channel)" else c.title
        println("${c.kind}\t${c.chatId}\t$title\ttext=${c.textMessages}\tdocs=${c.documents}\tlastMessageId=${c.lastMessageId}")
    }
    kotlin.system.exitProcess(0)
}

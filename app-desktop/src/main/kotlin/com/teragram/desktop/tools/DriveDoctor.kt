package com.teragram.desktop.tools

import com.teragram.core.auth.AuthState
import com.teragram.core.drive.CaptionTag
import com.teragram.core.telegram.DriveChannels
import com.teragram.core.telegram.SessionConfig
import com.teragram.core.telegram.TelegramFiles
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
 *
 * With `-Ppart=<chat>/<message>` it checks one stored file instead: the size its message gives and
 * what TDLib holds on disk for it (sizes only, no names or paths). With `-Plinks=<file>` it writes
 * every stored message there as chat, message, size, node ID, part and hash prefix, to compare with
 * the Drive's own records (D-071).
 */
fun main(args: Array<String>): Unit = runBlocking {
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
    if (args.size == 2 && args[0] == "links") {
        listStored(TelegramFiles(session, CoroutineScope(SupervisorJob() + Dispatchers.IO)), DriveChannels(session), File(args[1]))
        kotlin.system.exitProcess(0)
    }
    args.firstOrNull()?.let { part ->
        val (chat, message) = part.split("/").map(String::toLong)
        checkPart(TelegramFiles(session, CoroutineScope(SupervisorJob() + Dispatchers.IO)), chat, message)
        kotlin.system.exitProcess(0)
    }
    val channels = DriveChannels(session)
    println("Chats: ${channels.allChats().size}")
    for (c in channels.survey(count = true).sortedBy { it.kind }) {
        val title = if (c.kind == "Folder") "(folder channel)" else c.title
        println("${c.kind}\t${c.chatId}\t$title\ttext=${c.textMessages}\tdocs=${c.documents}\tlastMessageId=${c.lastMessageId}")
    }
    kotlin.system.exitProcess(0)
}

private suspend fun checkPart(files: TelegramFiles, chat: Long, message: Long) {
    val media = files.media(chat, message) ?: return println("No file in that message.")
    val tag = CaptionTag.parse(media.caption)
    println("message: size=${media.size} type=${media.mime} tagged=${tag != null} part=${tag?.part}/${tag?.parts} hash=${tag?.hashPrefix} node=${tag?.fileId}")
    val state = files.state(media.fileId) ?: return println("TDLib doesn't know the file.")
    val local = File(state.path)
    println("tdlib: size=${state.size} complete=${state.complete} prefix=${state.downloadedPrefixSize} path=${state.path.isNotEmpty()}")
    if (state.path.isNotEmpty()) println("disk: exists=${local.isFile} size=${local.length()} inTdFiles=${"td-files" in state.path}")
}

private suspend fun listStored(files: TelegramFiles, channels: DriveChannels, out: File) {
    out.printWriter().use { w ->
        for (c in channels.survey(count = false)) {
            val history = files.history(c.chatId)
            println("${c.kind} ${c.chatId}: ${history?.size ?: "couldn't be read"}")
            for (m in history.orEmpty()) {
                val media = files.mediaOf(m) ?: continue
                val tag = CaptionTag.parse(media.caption)
                w.println(listOf(c.chatId, m.id, media.size, tag?.fileId.orEmpty(), tag?.part ?: 0, tag?.hashPrefix.orEmpty()).joinToString("\t"))
            }
        }
    }
}

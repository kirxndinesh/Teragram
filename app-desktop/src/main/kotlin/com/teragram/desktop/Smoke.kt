package com.teragram.desktop

import com.teragram.core.stream.LocalFileSource
import com.teragram.core.stream.LoopbackServer
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.TdlResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.first
import org.openani.mediamp.MediampPlayer
import org.openani.mediamp.PlaybackState
import org.openani.mediamp.playUri
import kotlin.system.exitProcess

/**
 * Phase 0 native smoke test, no Telegram account needed:
 * 1. TDLib's native library loads on this OS/CPU and answers a request.
 * 2. libmpv (mediamp) loads and plays the media file given as the first argument.
 * Run: ./gradlew :app-desktop:smoke -Pmedia=/path/to/test.mkv
 */
fun main(args: Array<String>): Unit = runBlocking(Dispatchers.Main) {
    val os = "${System.getProperty("os.name")} ${System.getProperty("os.arch")}"
    print("[smoke] TDLib ${TdlClient.TDL_VERSION} on $os: ")
    val client = TdlClient.create()
    val state = withTimeout(20_000) { client.getAuthorizationState() }
    println(if (state is TdlResult.Success) "OK (${state.result::class.simpleName})" else "FAILED ($state)")
    if (state !is TdlResult.Success) exitProcess(1)

    val media = args.firstOrNull()
    if (media == null) {
        println("[smoke] mpv: skipped (no media file given)")
        exitProcess(0)
    }
    // D-054: what the start-up warm-up takes, and what a player then takes to make (off the UI thread).
    // The libraries are copied once into a fixed folder (build/smoke-data here) and loaded in place after that.
    val w0 = System.currentTimeMillis()
    MpvRuntime.warmUp(java.io.File("build/smoke-data").apply { mkdirs() })
    MpvRuntime.awaitReady()
    println("[smoke] mpv warm-up: ${System.currentTimeMillis() - w0} ms")
    val m0 = System.currentTimeMillis()
    val player = MediampPlayer(Unit, coroutineContext)
    println("[smoke] player made after warm-up: ${System.currentTimeMillis() - m0} ms")
    print("[smoke] mpv on $os: ")
    val started = System.currentTimeMillis()
    player.playUri(java.io.File(media).absolutePath)
    val local = awaitPlaying(player)
    println(if (local) "OK (playing after ${System.currentTimeMillis() - started} ms)" else "FAILED (${player.playbackState.value})")
    player.stopPlayback()

    // The same file through the loopback HTTP server, the way Telegram streams reach mpv.
    val server = LoopbackServer { LocalFileSource(java.io.File(media)) }
    val url = server.urlFor(1, "video/x-matroska", media.substringAfterLast('.'))
    print("[smoke] mpv over loopback HTTP: ")
    val t0 = System.currentTimeMillis()
    player.playUri(url)
    val http = awaitPlaying(player)
    println(if (http) "OK (playing after ${System.currentTimeMillis() - t0} ms)" else "FAILED (${player.playbackState.value})")
    var seekOk = true
    if (http) {
        for (target in listOf(40_000L, 5_000L, 55_000L)) {
            val s0 = System.currentTimeMillis()
            player.seekTo(target)
            withTimeout(20_000) { player.currentPositionMillis.first { it in (target - 1500)..(target + 3000) } }
            val ok = awaitPlaying(player)
            seekOk = seekOk && ok
            println("[smoke] seek to ${target / 1000}s over HTTP: ${if (ok) "OK (${System.currentTimeMillis() - s0} ms)" else "FAILED"}")
        }
    }
    player.close()
    server.close()
    exitProcess(if (local && http && seekOk) 0 else 1)
}

private suspend fun awaitPlaying(player: MediampPlayer): Boolean {
    withTimeout(20_000) { player.playbackState.first { it == PlaybackState.PLAYING || it == PlaybackState.ERROR } }
    return player.playbackState.value == PlaybackState.PLAYING
}

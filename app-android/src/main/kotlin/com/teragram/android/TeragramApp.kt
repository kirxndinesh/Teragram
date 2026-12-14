package com.teragram.android

import android.app.Application
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import com.teragram.core.app.DeviceInfo
import com.teragram.core.app.TeragramCore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File

/** Holds the one TeragramCore for the process and keeps transfers alive in the background. */
class TeragramApp : Application() {
    lateinit var core: TeragramCore
        private set
    lateinit var transferPlatform: AndroidTransferPlatform
        private set

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun onCreate() {
        super.onCreate()
        transferPlatform = AndroidTransferPlatform(this)
        core = TeragramCore(
            dataDir = File(filesDir, "teragram").apply { mkdirs() },
            databaseKey = AndroidKeyStore(filesDir).databaseKey(),
            deviceInfo = DeviceInfo("${Build.MANUFACTURER} ${Build.MODEL}", "Android ${Build.VERSION.RELEASE}", BuildInfo.VERSION),
            platform = transferPlatform,
        )
        core.start()
        // A crash is written to the local log (APP-3); nothing is sent anywhere (D-024).
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            com.teragram.core.log.AppLog.error("crash", "uncaught on ${t.name}", e)
            previous?.uncaughtException(t, e)
        }
        // Start the foreground service while anything is transferring (TRF-8).
        core.scope.launch {
            core.account.flatMapLatest { acc -> acc?.transfers?.items?.map { list -> list.any { it.active } } ?: flowOf(false) }
                .distinctUntilChanged()
                .collectLatest { active ->
                    if (active) runCatching {
                        ContextCompat.startForegroundService(this@TeragramApp, Intent(this@TeragramApp, TransferService::class.java))
                    }
                }
        }
    }
}

object BuildInfo {
    /** From gradle.properties via core's generated build info: one version everywhere. */
    val VERSION: String get() = com.teragram.core.telegram.TeragramVersion.NAME
}

package com.teragram.android

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.teragram.core.media.formatBytes
import com.teragram.ui.app.formatCount
import com.teragram.ui.res.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString

/**
 * Keeps uploads and downloads running with the screen off or the app in the background, with a
 * progress notification (TRF-8). Stops itself when nothing is moving.
 */
class TransferService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var watcher: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val (channelName, title, preparing) = runBlocking {
            Triple(getString(Res.string.android_channel_transfers), getString(Res.string.android_notify_title), getString(Res.string.android_notify_preparing))
        }
        ensureChannel(channelName)
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification(title, preparing, 0, 0), type)
        if (watcher == null) watcher = scope.launch {
            val app = application as TeragramApp
            val transfers = app.core.account.value?.transfers ?: return@launch stop()
            transfers.items.collectLatest { list ->
                val active = list.filter { it.active }
                if (active.isEmpty()) return@collectLatest stop()
                val total = active.sumOf { it.size }
                val done = active.sumOf { it.done }
                val text = getPluralString(Res.plurals.android_notify_progress, active.size, formatCount(active.size), formatBytes(done), formatBytes(total))
                getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(title, text, done, total))
            }
        }
        return START_STICKY
    }

    private fun stop() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun notification(title: String, text: String, done: Long, total: Long): Notification {
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val percent = if (total > 0) (done * 100 / total).toInt() else 0
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setContentTitle(title)
            .setContentText(text)
            .setProgress(100, percent, total == 0L)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(open)
            .build()
    }

    private fun ensureChannel(name: String) {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, name, NotificationManager.IMPORTANCE_LOW))
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val CHANNEL = "transfers"
        const val NOTIFICATION_ID = 7
    }
}

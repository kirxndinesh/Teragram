package com.teragram.android

import android.Manifest
import android.app.DownloadManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.webkit.MimeTypeMap
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.teragram.core.drive.Node
import com.teragram.ui.app.AppPlatform
import com.teragram.ui.app.AppRoot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    private var onPicked: ((List<File>, Boolean) -> Unit)? = null

    private val pickDocuments = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val callback = onPicked ?: return@registerForActivityResult
        onPicked = null
        if (uris.isEmpty()) return@registerForActivityResult
        lifecycleScope.launch {
            val files = withContext(Dispatchers.IO) { uris.mapNotNull { AndroidTransferPlatform.copyToCache(this@MainActivity, it) } }
            if (files.isNotEmpty()) callback(files, true)
        }
    }

    private val notifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as TeragramApp
        val platform = object : AppPlatform {
            override val isDesktop = false
            override val appVersion = BuildInfo.VERSION

            override fun pickFiles(onPicked: (files: List<File>, deleteAfterUpload: Boolean) -> Unit) {
                askForNotifications()
                this@MainActivity.onPicked = onPicked
                pickDocuments.launch(arrayOf("*/*"))
            }

            override val pickFolder: ((onPicked: (File) -> Unit) -> Unit)? = null

            override fun play(node: Node) {
                startActivity(Intent(this@MainActivity, PlayerActivity::class.java).putExtra(PlayerActivity.EXTRA_NODE, node.id))
            }

            override fun openDownloaded(location: String) {
                val uri = if (location.startsWith("content://")) Uri.parse(location)
                else FileProvider.getUriForFile(this@MainActivity, "$packageName.files", File(location))
                val ext = MimeTypeMap.getFileExtensionFromUrl(location)
                val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: contentResolver.getType(uri) ?: "*/*"
                runCatching {
                    startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                }
            }

            override fun showDownloads() {
                runCatching { startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)) }
            }

            override fun openPdf(path: String) = AndroidPdf.open(path)

            @androidx.compose.runtime.Composable
            override fun BackHandler(enabled: Boolean, onBack: () -> Unit) = androidx.activity.compose.BackHandler(enabled, onBack)

            override fun openLink(url: String) {
                if (url.startsWith("https://")) runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            }
        }
        setContent {
            // Edge to edge: the app draws under the system bars and pads its own content (impeccable audit).
            Box(Modifier.fillMaxSize()) { AppRoot(app.core, platform) }
        }
    }

    /** Transfers show progress in a notification (TRF-8); Android 13+ asks once. */
    private fun askForNotifications() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

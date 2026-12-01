package com.teragram.ui.spike

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.teragram.core.auth.AuthState
import com.teragram.core.media.VideoItem
import com.teragram.core.media.formatBytes
import com.teragram.core.media.formatDuration
import com.teragram.core.telegram.TelegramSession
import com.teragram.core.telegram.encodeQr
import kotlinx.coroutines.launch

/*
 * PHASE 0 SPIKE UI: deliberately plain Material 3 defaults. It exists to prove sign-in and
 * streaming on all three platforms and is replaced once /opendesigner has produced the design
 * system (PLAN.md Phase 0). Don't polish it; don't build on it.
 */

@Composable
fun SpikeApp(
    session: TelegramSession,
    preferQr: Boolean,
    dark: Boolean,
    onPlay: (VideoItem) -> Unit,
) {
    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Surface(Modifier.fillMaxSize()) {
            val state by session.authState.collectAsState()
            val error by session.authError.collectAsState()
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                when (val s = state) {
                    AuthState.Starting, AuthState.LoggingOut -> CircularProgressIndicator()
                    AuthState.MissingCredentials -> MissingCredentials()
                    AuthState.WaitPhone -> PhoneStep(session, preferQr, error?.message)
                    is AuthState.WaitQr -> QrStep(s.link, error?.message)
                    is AuthState.WaitCode -> CodeStep(session, s, error?.message)
                    is AuthState.WaitPassword -> PasswordStep(session, s.hint, error?.message)
                    is AuthState.Ready -> VideoList(session, s.displayName, onPlay)
                    is AuthState.Unsupported -> Message("Teragram can't do ${s.step} yet. Finish it in the Telegram app, then come back.")
                    AuthState.Closed -> Message("Session closed.")
                }
            }
        }
    }
}

@Composable
private fun Narrow(content: @Composable () -> Unit) {
    Column(
        Modifier.widthIn(max = 420.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) { content() }
}

@Composable
private fun ErrorText(message: String?) {
    if (message != null) Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun Message(text: String) = Narrow { Text(text, style = MaterialTheme.typography.bodyLarge) }

@Composable
private fun MissingCredentials() = Narrow {
    Text("Telegram API credentials are missing", style = MaterialTheme.typography.headlineSmall)
    Text(
        "Get an API ID and hash at my.telegram.org, add TG_API_ID and TG_API_HASH to local.properties " +
            "in the project folder, then rebuild.",
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun PhoneStep(session: TelegramSession, preferQr: Boolean, error: String?) {
    val scope = rememberCoroutineScope()
    var phone by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var autoQrDone by remember { mutableStateOf(false) }
    LaunchedEffect(preferQr) {
        if (preferQr && !autoQrDone) {
            autoQrDone = true
            session.requestQr()
        }
    }
    Narrow {
        Text("Sign in to Telegram", style = MaterialTheme.typography.headlineSmall)
        Text("Use the phone number of your Telegram account.", style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(
            value = phone, onValueChange = { phone = it }, singleLine = true,
            label = { Text("Phone number") }, placeholder = { Text("+91 98765 43210") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth(),
        )
        ErrorText(error)
        Button(
            enabled = !busy && phone.count(Char::isDigit) >= 7,
            onClick = { scope.launch { busy = true; session.submitPhone(phone); busy = false } },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Continue") }
        TextButton(onClick = { scope.launch { session.requestQr() } }, modifier = Modifier.fillMaxWidth()) {
            Text("Sign in with a QR code instead")
        }
    }
}

@Composable
private fun QrStep(link: String, error: String?) = Narrow {
    Text("Scan with your phone", style = MaterialTheme.typography.headlineSmall)
    Text(
        "On your phone, open Telegram > Settings > Devices > Link Desktop Device, then point it at this code.",
        style = MaterialTheme.typography.bodyMedium,
    )
    val matrix = remember(link) { encodeQr(link) }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(240.dp).background(Color.White).padding(12.dp)) {
            val cell = size.width / matrix.size
            for (y in 0 until matrix.size) for (x in 0 until matrix.size) {
                if (matrix[x, y]) drawRect(Color.Black, Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f))
            }
        }
    }
    ErrorText(error)
    Text("The code refreshes by itself.", style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun CodeStep(session: TelegramSession, s: AuthState.WaitCode, error: String?) {
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Narrow {
        Text("Enter the code", style = MaterialTheme.typography.headlineSmall)
        Text(
            if (s.sentToTelegramApp) "We sent a code to your Telegram app on another device."
            else "We sent a code by SMS to ${s.phoneNumber}.",
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedTextField(
            value = code, onValueChange = { code = it.filter(Char::isDigit) }, singleLine = true,
            label = { Text("Code") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        ErrorText(error)
        Button(
            enabled = !busy && code.length >= maxOf(s.codeLength, 4),
            onClick = { scope.launch { busy = true; session.submitCode(code); busy = false } },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Sign in") }
    }
}

@Composable
private fun PasswordStep(session: TelegramSession, hint: String, error: String?) {
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Narrow {
        Text("Two-step verification", style = MaterialTheme.typography.headlineSmall)
        Text("Enter your Telegram cloud password.", style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(
            value = password, onValueChange = { password = it }, singleLine = true,
            label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(),
            supportingText = if (hint.isNotBlank()) ({ Text("Hint: $hint") }) else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
        )
        ErrorText(error)
        Button(
            enabled = !busy && password.isNotEmpty(),
            onClick = { scope.launch { busy = true; session.submitPassword(password); busy = false } },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Unlock") }
    }
}

@Composable
private fun VideoList(session: TelegramSession, name: String, onPlay: (VideoItem) -> Unit) {
    val scope = rememberCoroutineScope()
    var videos by remember { mutableStateOf<List<VideoItem>?>(null) }
    var reload by remember { mutableStateOf(0) }
    LaunchedEffect(reload) {
        videos = null
        videos = session.savedMessagesVideos()
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Saved Messages videos", style = MaterialTheme.typography.headlineSmall)
                Text("Signed in as $name · Phase 0 spike", style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = { reload++ }) { Text("Refresh") }
            TextButton(onClick = { scope.launch { session.logOut() } }) { Text("Sign out") }
        }
        Spacer(Modifier.height(12.dp))
        val list = videos
        when {
            list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            list.isEmpty() -> Message("No videos in Saved Messages yet. Forward a large video there, then press Refresh.")
            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(list, key = { it.messageId }) { v ->
                    Column(Modifier.fillMaxWidth().clickable { onPlay(v) }.padding(vertical = 12.dp)) {
                        Text(v.name, style = MaterialTheme.typography.bodyLarge, maxLines = 2)
                        Text(
                            listOfNotNull(
                                formatBytes(v.sizeBytes),
                                formatDuration(v.durationSeconds).ifEmpty { null },
                                if (v.width > 0) "${v.width}×${v.height}" else null,
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

package com.teragram.ui.auth

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.QrCode
import com.composables.icons.lucide.Smartphone
import com.teragram.core.auth.AuthState
import com.teragram.core.telegram.TelegramSession
import com.teragram.core.telegram.encodeQr
import com.teragram.ui.components.ButtonKind
import com.teragram.ui.components.TgButton
import com.teragram.ui.components.TgTextField
import com.teragram.ui.res.*
import com.teragram.ui.theme.Tg
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.launch

/** Sign-in (AUTH-1, AUTH-2): QR first on desktop, phone number first on Android. */
@Composable
fun SignInScreen(session: TelegramSession, preferQr: Boolean, onOpenLink: (String) -> Unit) {
    val state by session.authState.collectAsState()
    val error by session.authError.collectAsState()
    Box(Modifier.fillMaxSize().background(Tg.backdrop).windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(Tg.space.spaceInsetLg), contentAlignment = Alignment.TopCenter) {
        com.teragram.ui.components.FloatingPanel(Modifier.widthIn(max = Tg.space.space96 * 5).fillMaxWidth().padding(top = Tg.space.spaceSectionSm)) {
        Column(
            Modifier.fillMaxWidth().padding(Tg.space.spaceInsetXl),
            verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackMd),
        ) {
            com.teragram.ui.components.AppIcon(Modifier.size(Tg.space.sizeAppIcon))
            com.teragram.ui.components.Wordmark()
            when (val s = state) {
                AuthState.Starting, AuthState.LoggingOut -> Busy(stringResource(Res.string.auth_connecting))
                AuthState.MissingCredentials -> MissingCredentials(onOpenLink)
                AuthState.WaitPhone -> PhoneStep(session, preferQr, error?.message)
                is AuthState.WaitQr -> QrStep(session, s.link, error?.message)
                is AuthState.WaitCode -> CodeStep(session, s, error?.message)
                is AuthState.WaitPassword -> PasswordStep(session, s.hint, error?.message)
                is AuthState.Unsupported -> Intro(stringResource(Res.string.auth_unsupported_title), stringResource(Res.string.auth_unsupported_body, s.step))
                is AuthState.Ready -> Busy(stringResource(Res.string.auth_opening))
                AuthState.Closed -> Busy(stringResource(Res.string.auth_restarting))
            }
        }
        }
    }
}

@Composable
private fun Busy(text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackMd)) {
        CircularProgressIndicator(color = Tg.colors.bgActionPrimary, modifier = Modifier.size(Tg.space.sizeIconLg))
        Text(text, style = Tg.type.bodyMd, color = Tg.colors.textSecondary)
    }
}

@Composable
private fun Intro(title: String, body: String) {
    Text(title, style = Tg.type.headlineSm, color = Tg.colors.textPrimary)
    Text(body, style = Tg.type.bodyLg, color = Tg.colors.textSecondary)
}

@Composable
private fun ErrorLine(message: String?) {
    if (message != null) Text(message, style = Tg.type.bodyMd, color = Tg.colors.textDanger)
}

@Composable
private fun MissingCredentials(onOpenLink: (String) -> Unit) {
    Intro(stringResource(Res.string.auth_missing_title), stringResource(Res.string.auth_missing_body))
    TgButton(stringResource(Res.string.auth_open_my_telegram), { onOpenLink("https://my.telegram.org") }, kind = ButtonKind.Secondary)
}

@Composable
private fun PhoneStep(session: TelegramSession, preferQr: Boolean, error: String?) {
    val scope = rememberCoroutineScope()
    var phone by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var askedQr by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(preferQr) {
        if (preferQr && !askedQr) {
            askedQr = true
            session.requestQr()
        }
    }
    val submit = { if (!busy && phone.count(Char::isDigit) >= 7) scope.launch { busy = true; session.submitPhone(phone); busy = false } }
    Intro(stringResource(Res.string.auth_phone_title), stringResource(Res.string.auth_phone_body))
    TgTextField(
        phone, { phone = it }, stringResource(Res.string.auth_phone_label), placeholder = stringResource(Res.string.auth_phone_placeholder),
        keyboardType = KeyboardType.Phone, leading = Lucide.Smartphone, error = error, onDone = { submit() },
    )
    TgButton(stringResource(Res.string.auth_continue), { submit() }, Modifier.fillMaxWidth(), enabled = !busy && phone.count(Char::isDigit) >= 7)
    TgButton(stringResource(Res.string.auth_use_qr), { scope.launch { session.clearError(); session.requestQr() } }, Modifier.fillMaxWidth(), kind = ButtonKind.Ghost, icon = Lucide.QrCode)
}

@Composable
private fun QrStep(session: TelegramSession, link: String, error: String?) {
    Intro(stringResource(Res.string.auth_qr_title), stringResource(Res.string.auth_qr_body))
    val qrDescription = stringResource(Res.string.auth_qr_description)
    val matrix = remember(link) { encodeQr(link) }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            // Always dark modules on a light card, in either theme, so every camera reads it.
            Modifier.clip(RoundedCornerShape(Tg.space.radiusContainer)).background(ds.tokens.DsLightColors.surfaceRaised).padding(Tg.space.spaceInsetLg)
                .semantics { contentDescription = qrDescription },
        ) {
            Canvas(Modifier.size(Tg.space.space96 * 2 + Tg.space.space32)) {
                val cell = size.width / matrix.size
                for (y in 0 until matrix.size) for (x in 0 until matrix.size) {
                    if (matrix[x, y]) drawRect(ds.tokens.DsLightColors.textPrimary, Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f))
                }
            }
        }
    }
    ErrorLine(error)
    Text(stringResource(Res.string.auth_qr_footer), style = Tg.type.bodySm, color = Tg.colors.textTertiary)
}

@Composable
private fun CodeStep(session: TelegramSession, s: AuthState.WaitCode, error: String?) {
    val scope = rememberCoroutineScope()
    var code by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val ready = code.length >= maxOf(s.codeLength, 4)
    val submit = { if (ready && !busy) scope.launch { busy = true; session.submitCode(code); busy = false } }
    Intro(
        stringResource(Res.string.auth_code_title),
        if (s.sentToTelegramApp) stringResource(Res.string.auth_code_body_app) else stringResource(Res.string.auth_code_body_sms, s.phoneNumber),
    )
    TgTextField(code, { code = it.filter(Char::isDigit).take(8) }, stringResource(Res.string.auth_code_label), keyboardType = KeyboardType.Number, error = error, onDone = { submit() })
    TgButton(stringResource(Res.string.auth_sign_in), { submit() }, Modifier.fillMaxWidth(), enabled = ready && !busy)
}

@Composable
private fun PasswordStep(session: TelegramSession, hint: String, error: String?) {
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val submit = { if (password.isNotEmpty() && !busy) scope.launch { busy = true; session.submitPassword(password); busy = false } }
    Intro(stringResource(Res.string.auth_password_title), stringResource(Res.string.auth_password_body))
    val hintText = if (hint.isNotBlank()) stringResource(Res.string.auth_password_hint, hint) else null
    TgTextField(
        password, { password = it }, stringResource(Res.string.auth_password_label), password = true, keyboardType = KeyboardType.Password,
        leading = Lucide.Lock, supporting = hintText, error = error, onDone = { submit() },
    )
    TgButton(stringResource(Res.string.auth_unlock), { submit() }, Modifier.fillMaxWidth(), enabled = password.isNotEmpty() && !busy)
}

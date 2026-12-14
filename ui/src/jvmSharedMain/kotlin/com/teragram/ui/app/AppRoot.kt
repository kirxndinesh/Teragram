package com.teragram.ui.app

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.composables.icons.lucide.Cloud
import com.composables.icons.lucide.Lucide
import com.teragram.core.app.Account
import com.teragram.core.app.TeragramCore
import com.teragram.core.auth.AuthState
import com.teragram.core.drive.DriveStatus
import com.teragram.ui.auth.SignInScreen
import com.teragram.ui.components.ButtonKind
import com.teragram.ui.components.EmptyState
import com.teragram.ui.components.TgButton
import com.teragram.ui.theme.Appearance
import com.teragram.ui.theme.TeragramTheme
import com.teragram.ui.res.*
import com.teragram.ui.theme.Tg
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.launch

/** The whole app: theme, sign-in, first-run setup, then the shell (PRD §7 flow 1). */
@Composable
fun AppRoot(
    core: TeragramCore,
    platform: AppPlatform,
    drops: kotlinx.coroutines.flow.Flow<List<java.io.File>>? = null,
    commands: kotlinx.coroutines.flow.Flow<Command>? = null,
) {
    val settings by core.settings.collectAsState()
    val appearance = when (settings.appearance) {
        "light" -> Appearance.Light
        "dark" -> Appearance.Dark
        else -> Appearance.System
    }
    TeragramTheme(appearance) {
        val auth by core.session.authState.collectAsState()
        val account by core.account.collectAsState()
        val acc = account
        if (auth !is AuthState.Ready || acc == null) {
            SignInScreen(core.session, preferQr = platform.isDesktop, onOpenLink = platform::openLink)
        } else {
            DriveGate(core, acc, platform, drops, commands)
        }
    }
}

@Composable
private fun DriveGate(
    core: TeragramCore,
    account: Account,
    platform: AppPlatform,
    drops: kotlinx.coroutines.flow.Flow<List<java.io.File>>?,
    commands: kotlinx.coroutines.flow.Flow<Command>?,
) {
    val status by account.drive.status.collectAsState()
    when (val s = status) {
        DriveStatus.Unknown, DriveStatus.Looking -> Centered {
            CircularProgressIndicator(color = Tg.colors.bgActionPrimary, modifier = Modifier.size(Tg.space.sizeIconLg))
            Text(stringResource(Res.string.root_finding), style = Tg.type.bodyMd, color = Tg.colors.textSecondary)
        }
        DriveStatus.NeedsSetup -> SetupScreen(account.drive)
        is DriveStatus.Failed -> Centered {
            val scope = rememberCoroutineScope()
            Text(stringResource(Res.string.root_failed_title), style = Tg.type.titleLg, color = Tg.colors.textPrimary)
            Text(s.message, style = Tg.type.bodyMd, color = Tg.colors.textSecondary)
            TgButton(stringResource(Res.string.root_try_again), { scope.launch { account.drive.connect(create = false) } })
        }
        DriveStatus.Ready -> Shell(core, account.drive, account.transfers, platform, drops, commands = commands)
    }
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Tg.backdrop).windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.safeDrawing).padding(Tg.space.spaceInsetLg), contentAlignment = Alignment.Center) {
        com.teragram.ui.components.FloatingPanel(Modifier.widthIn(max = Tg.space.space96 * 5)) {
            Column(
                Modifier.padding(Tg.space.spaceInsetXl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackMd),
            ) { content() }
        }
    }
}

/** First run in an account (ONB-1): explains the two channels, creates them only on a yes. */
@Composable
fun SetupScreen(drive: com.teragram.core.app.DriveApi) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    Centered {
        EmptyState(
            icon = Lucide.Cloud,
            title = stringResource(Res.string.setup_title),
            body = stringResource(Res.string.setup_body),
        )
        TgButton(
            stringResource(if (busy) Res.string.setup_busy else Res.string.setup_confirm),
            { busy = true; scope.launch { drive.connect(create = true); busy = false } },
            Modifier.fillMaxWidth(), enabled = !busy,
        )
        TgButton(stringResource(Res.string.setup_check_again), { scope.launch { drive.connect(create = false) } }, Modifier.fillMaxWidth(), kind = ButtonKind.Ghost, enabled = !busy)
    }
}

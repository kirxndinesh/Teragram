package com.teragram.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import com.composables.icons.lucide.Copy
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.teragram.core.drive.NodeIds
import com.teragram.core.drive.Op
import com.teragram.ui.app.ScreenContext
import com.teragram.ui.components.ButtonKind
import com.teragram.ui.components.TgButton
import com.teragram.ui.components.TgDialog
import com.teragram.ui.components.TgTextField
import com.teragram.ui.theme.Tg
import com.teragram.ui.app.formatCount
import com.teragram.ui.res.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.launch

/** Shortest passphrase accepted. Argon2id slows guessing; a short passphrase still loses (VAULT_FORMAT.md §1). */
const val MIN_PASSPHRASE = 10

/** Plain-words strength hint; not a gate beyond the minimum length. */
@Composable
fun passphraseHint(p: String): String? = when {
    p.isEmpty() -> null
    p.length < MIN_PASSPHRASE -> pluralStringResource(Res.plurals.vault_hint_min_length, MIN_PASSPHRASE, formatCount(MIN_PASSPHRASE))
    p.length < 16 && p.all { it.isLetter() } -> stringResource(Res.string.vault_hint_longer)
    else -> null
}

/**
 * Creating a Vault (VLT-1, VLT-3): name and passphrase, then the recovery key, shown once, with a
 * plain warning and an "I saved it" check before the dialog can close.
 */
@Composable
fun CreateVaultDialog(ctx: ScreenContext, parentId: String, onDone: (vaultId: String?) -> Unit) {
    val defaultName = stringResource(Res.string.vault_default_name)
    var name by remember { mutableStateOf(defaultName) }
    var pass by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<StringResource?>(null) }
    var created by remember { mutableStateOf<Pair<String, String>?>(null) }
    var saved by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val result = created
    if (result == null) {
        val ok = name.isNotBlank() && pass.length >= MIN_PASSPHRASE && pass == again && !busy
        TgDialog(
            stringResource(Res.string.vault_new), onDismiss = { if (!busy) onDone(null) }, confirmText = stringResource(if (busy) Res.string.vault_creating else Res.string.vault_create),
            onConfirm = {
                busy = true; error = null
                // In the app's scope: Argon2id takes a moment, and closing the dialog mustn't cancel it halfway.
                ctx.scope.launch {
                    val id = NodeIds.new()
                    val recovery = if (ctx.drive.submit(Op.CreateFolder(id, parentId, name.trim()))) ctx.drive.createVault(id, pass.toCharArray()) else null
                    busy = false
                    if (recovery == null) error = Res.string.vault_create_failed
                    else { pass = ""; again = ""; created = id to recovery }
                }
            },
            confirmEnabled = ok,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm), modifier = Modifier.widthIn(max = Tg.space.space96 * 5)) {
                Text(
                    stringResource(Res.string.vault_create_body),
                    style = Tg.type.bodyMd, color = Tg.colors.textSecondary,
                )
                TgTextField(name, { name = it }, stringResource(Res.string.file_name_label))
                TgTextField(pass, { pass = it }, stringResource(Res.string.vault_passphrase), password = true, supporting = passphraseHint(pass) ?: stringResource(Res.string.vault_passphrase_supporting))
                TgTextField(again, { again = it }, stringResource(Res.string.vault_passphrase_again), password = true, error = if (again.isNotEmpty() && again != pass) stringResource(Res.string.vault_passphrase_mismatch) else null)
                error?.let { Text(stringResource(it), style = Tg.type.bodySm, color = Tg.colors.textDanger) }
                if (busy) CircularProgressIndicator(color = Tg.colors.bgActionPrimary, modifier = Modifier.size(Tg.space.sizeIconLg))
            }
        }
    } else {
        TgDialog(
            stringResource(Res.string.vault_recovery_title), onDismiss = {}, confirmText = stringResource(Res.string.vault_done), onConfirm = { onDone(result.first) },
            dismissText = null, confirmEnabled = saved,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackMd), modifier = Modifier.widthIn(max = Tg.space.space96 * 5)) {
                Text(
                    stringResource(Res.string.vault_recovery_warning),
                    style = Tg.type.bodyMd, color = Tg.colors.textPrimary,
                )
                SelectionContainer {
                    Text(
                        result.second, style = Tg.type.bodyLg, color = Tg.colors.textPrimary,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(Tg.space.radiusNested)).background(Tg.colors.surfaceSunken).padding(Tg.space.spaceInsetLg),
                    )
                }
                TgButton(stringResource(Res.string.vault_copy), { clipboard.setText(AnnotatedString(result.second)) }, kind = ButtonKind.Secondary, icon = Lucide.Copy)
                Text(stringResource(Res.string.vault_recovery_keep), style = Tg.type.bodySm, color = Tg.colors.textSecondary)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(Tg.space.radiusNested)).clickable(role = Role.Checkbox) { saved = !saved },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(saved, { saved = it }, colors = CheckboxDefaults.colors(checkedColor = Tg.colors.bgActionPrimary))
                    Text(stringResource(Res.string.vault_recovery_saved), style = Tg.type.bodyMd, color = Tg.colors.textPrimary)
                }
            }
        }
    }
}

/** What a locked Vault folder shows instead of its contents (VLT-5). */
@Composable
fun VaultUnlock(ctx: ScreenContext, vaultId: String, name: String) {
    var useRecovery by remember(vaultId) { mutableStateOf(false) }
    var secret by remember(vaultId) { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember(vaultId) { mutableStateOf<StringResource?>(null) }
    val scope = rememberCoroutineScope()
    fun unlock() {
        if (secret.isBlank() || busy) return
        busy = true; error = null
        scope.launch {
            val ok = if (useRecovery) ctx.drive.unlockVaultWithRecovery(vaultId, secret) else ctx.drive.unlockVault(vaultId, secret.toCharArray())
            busy = false
            if (ok) secret = "" else error = if (useRecovery) Res.string.vault_wrong_recovery else Res.string.vault_wrong_passphrase
        }
    }
    Box(Modifier.fillMaxWidth().padding(vertical = Tg.space.spaceSectionSm), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = Tg.space.space96 * 4), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackMd)) {
            Box(Modifier.size(Tg.space.sizeControlLg).clip(CircleShape).background(Tg.colors.bgNeutralSubtle), contentAlignment = Alignment.Center) {
                Icon(Lucide.Lock, null, tint = Tg.colors.iconDefault, modifier = Modifier.size(Tg.space.sizeIconLg))
            }
            Text(stringResource(Res.string.vault_is_locked, name), style = Tg.type.titleMd, color = Tg.colors.textPrimary, textAlign = TextAlign.Center)
            Text(stringResource(Res.string.vault_unlock_body), style = Tg.type.bodyMd, color = Tg.colors.textSecondary, textAlign = TextAlign.Center)
            val errorText = error?.let { stringResource(it) }
            if (useRecovery) TgTextField(secret, { secret = it; error = null }, stringResource(Res.string.vault_recovery_key), error = errorText, onDone = ::unlock)
            else TgTextField(secret, { secret = it; error = null }, stringResource(Res.string.vault_passphrase), password = true, keyboardType = KeyboardType.Password, error = errorText, onDone = ::unlock)
            TgButton(stringResource(if (busy) Res.string.vault_unlocking else Res.string.vault_unlock), ::unlock, Modifier.fillMaxWidth(), enabled = secret.isNotBlank() && !busy)
            TgButton(stringResource(if (useRecovery) Res.string.vault_use_passphrase else Res.string.vault_use_recovery), { useRecovery = !useRecovery; secret = ""; error = null }, kind = ButtonKind.Ghost)
        }
    }
}

/** A new passphrase for an unlocked Vault; the recovery key doesn't change (VAULT_FORMAT.md §3). */
@Composable
fun ChangePassphraseDialog(ctx: ScreenContext, vaultId: String, onDone: () -> Unit) {
    var pass by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    TgDialog(
        stringResource(Res.string.vault_change_title), onDismiss = { if (!busy) onDone() }, confirmText = stringResource(if (busy) Res.string.vault_saving else Res.string.vault_change),
        onConfirm = {
            busy = true
            ctx.scope.launch {
                val ok = ctx.drive.changeVaultPassphrase(vaultId, pass.toCharArray())
                busy = false
                ctx.say(if (ok) Res.string.vault_changed else Res.string.vault_change_failed)
                onDone()
            }
        },
        confirmEnabled = pass.length >= MIN_PASSPHRASE && pass == again && !busy,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm)) {
            TgTextField(pass, { pass = it }, stringResource(Res.string.vault_new_passphrase), password = true, supporting = passphraseHint(pass))
            TgTextField(again, { again = it }, stringResource(Res.string.vault_new_passphrase_again), password = true, error = if (again.isNotEmpty() && again != pass) stringResource(Res.string.vault_passphrase_mismatch) else null)
        }
    }
}

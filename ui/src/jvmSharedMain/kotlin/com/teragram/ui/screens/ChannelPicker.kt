package com.teragram.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Radio
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Square
import com.composables.icons.lucide.SquareCheck
import com.teragram.core.telegram.ChannelInfo
import com.teragram.ui.app.ScreenContext
import com.teragram.ui.app.formatCount
import com.teragram.ui.components.ButtonKind
import com.teragram.ui.components.TgButton
import com.teragram.ui.components.TgDialog
import com.teragram.ui.components.TgTextField
import com.teragram.ui.res.*
import com.teragram.ui.theme.Tg
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Picks one of the user's Telegram channels to show as a folder (D-040). With [library], its
 * videos also show in Media. Nothing is copied: the folder links the channel's posts in place.
 * With [multiple] (Settings › Import folders, D-041) several can be picked at once; Teragram v1
 * folders start picked.
 */
@Composable
fun LinkChannelDialog(ctx: ScreenContext, library: Boolean, onDismiss: () -> Unit, multiple: Boolean = false, onLinked: (String) -> Unit = {}) {
    var channels by remember { mutableStateOf<List<ChannelInfo>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var busy by remember { mutableStateOf(false) }
    val state by ctx.drive.state.collectAsState()
    // A channel counts as brought in when a folder stands for it, or when its files are already in the
    // Drive (the old v1 import made plain folders): importing it again would add a near-empty twin.
    val bound = remember(state) {
        state.boundChats().keys + state.nodes.values.filter { it.linked && it.trashedAt == null }.flatMap { n -> n.parts.map { it.chat } }
    }

    LaunchedEffect(attempt) {
        failed = false
        channels = null
        runCatching { ctx.drive.linkableChannels() }
            .onSuccess { list ->
                channels = list
                if (multiple) picked = list.filter { it.v1 && it.chatId !in bound }.map { it.chatId }.toSet()
            }
            .onFailure { failed = true }
    }

    val shown = channels.orEmpty().filter { query.isBlank() || it.title.contains(query.trim(), ignoreCase = true) }
    TgDialog(
        title = stringResource(if (multiple) Res.string.import_folders else if (library) Res.string.channel_link_media else Res.string.channel_link),
        onDismiss = onDismiss,
        confirmText = when {
            !multiple -> stringResource(Res.string.channel_link)
            picked.isEmpty() -> stringResource(Res.string.import_folders_none_picked)
            else -> pluralStringResource(Res.plurals.import_folders_confirm, picked.size, formatCount(picked.size))
        },
        confirmEnabled = picked.isNotEmpty() && !busy,
        onConfirm = {
            val chosen = channels.orEmpty().filter { it.chatId in picked }
            if (chosen.isEmpty()) return@TgDialog
            busy = true
            ctx.scope.launch {
                val ids = chosen.mapNotNull { c -> runCatching { ctx.drive.linkChannel(c.chatId, library) }.getOrNull()?.let { c to it } }
                busy = false
                when {
                    ids.isEmpty() -> ctx.say(Res.string.channel_link_failed)
                    multiple -> ctx.sayPlural(Res.plurals.import_folders_done, ids.size, formatCount(ids.size))
                    else -> ctx.say(Res.string.channel_linked_snack, ids[0].first.title)
                }
                ids.firstOrNull()?.let { onLinked(it.second) }
                onDismiss()
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackMd)) {
            Text(
                stringResource(if (multiple) Res.string.import_folders_body else if (library) Res.string.channel_link_media_body else Res.string.channel_link_body),
                style = Tg.type.bodyMd, color = Tg.colors.textSecondary,
            )
            when {
                failed -> Column(verticalArrangement = Arrangement.spacedBy(Tg.space.spaceStackSm)) {
                    Text(stringResource(Res.string.channel_failed), style = Tg.type.bodyMd, color = Tg.colors.textPrimary)
                    TgButton(stringResource(Res.string.channel_retry), { attempt++ }, kind = ButtonKind.Secondary, small = true)
                }
                channels == null -> Row(horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineMd), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = Tg.colors.bgActionPrimary, modifier = Modifier.size(Tg.space.sizeIconMd))
                    Text(stringResource(Res.string.channel_loading), style = Tg.type.bodyMd, color = Tg.colors.textSecondary)
                }
                channels.orEmpty().isEmpty() -> Text(stringResource(Res.string.channel_none), style = Tg.type.bodyMd, color = Tg.colors.textSecondary)
                else -> {
                    TgTextField(query, { query = it }, stringResource(Res.string.channel_search), leading = Lucide.Search)
                    if (shown.isEmpty()) Text(stringResource(Res.string.channel_none_match, query.trim()), style = Tg.type.bodyMd, color = Tg.colors.textSecondary)
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = Tg.space.space96 * 3)) {
                        items(shown, key = { it.chatId }) { c ->
                            ChannelRow(c, selected = c.chatId in picked, already = c.chatId in bound, multiple = multiple) {
                                // Importing a channel that's already in the Drive again would only add an empty twin.
                                if (multiple && c.chatId in bound) return@ChannelRow
                                picked = if (!multiple) setOf(c.chatId) else if (c.chatId in picked) picked - c.chatId else picked + c.chatId
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelRow(c: ChannelInfo, selected: Boolean, already: Boolean, multiple: Boolean, onPick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Tg.space.radiusControl))
            .background(if (selected) Tg.colors.bgAccentSubtle else Tg.colors.surfaceOverlay)
            .clickable(role = if (multiple) Role.Checkbox else Role.RadioButton, onClick = onPick)
            .padding(horizontal = Tg.space.spaceInsetSm, vertical = Tg.space.spaceStackSm),
        horizontalArrangement = Arrangement.spacedBy(Tg.space.spaceInlineMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(Tg.space.sizeControlMd).clip(RoundedCornerShape(Tg.space.radiusControl)).background(Tg.colors.bgNeutralSubtle),
            contentAlignment = Alignment.Center,
        ) { Icon(Lucide.Radio, null, tint = Tg.colors.iconSubtle, modifier = Modifier.size(Tg.space.sizeIconSm)) }
        Column(Modifier.weight(1f)) {
            Text(c.title, style = Tg.type.bodyMd, color = Tg.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val facts = listOfNotNull(
                pluralStringResource(Res.plurals.channel_members, c.members, formatCount(c.members)),
                if (c.creator) stringResource(Res.string.channel_yours) else null,
                if (c.v1) stringResource(Res.string.import_folders_v1) else null,
                if (already) stringResource(Res.string.channel_already) else null,
            ).joinToString(", ")
            Text(facts, style = Tg.type.bodySm, color = Tg.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (multiple) Icon(
            if (selected) Lucide.SquareCheck else Lucide.Square, null,
            tint = if (selected) Tg.colors.iconAccent else Tg.colors.iconSubtle, modifier = Modifier.size(Tg.space.sizeIconMd),
        )
    }
}

package com.teragram.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.teragram.core.drive.Node
import com.teragram.ui.theme.Tg

/** A folder's two colours: the lighter front and the deeper back and tab. */
private class FolderTint(val top: Color, val deep: Color)

/** Each folder keeps its tint across launches and devices: picked from its id, not its position. Vaults stay grey. */
@Composable
private fun folderTint(folder: Node?): FolderTint {
    val c = Tg.colors
    if (folder == null) return FolderTint(c.surfaceFolderBlue, c.surfaceFolderBlueDeep)
    if (folder.vault != null) return FolderTint(c.bgNeutralSubtlePressed, c.iconSubtle)
    val tints = listOf(
        FolderTint(c.surfaceFolderBlue, c.surfaceFolderBlueDeep), FolderTint(c.surfaceFolderLilac, c.surfaceFolderLilacDeep),
        FolderTint(c.surfaceFolderPeach, c.surfaceFolderPeachDeep), FolderTint(c.surfaceFolderMint, c.surfaceFolderMintDeep),
        FolderTint(c.surfaceFolderSand, c.surfaceFolderSandDeep),
    )
    return tints[Math.floorMod(folder.id.hashCode(), tints.size)]
}

/**
 * Style 5's folder, drawn flat in two tones: the tab and back in the deep colour, the front in the
 * lighter one. [folder] null is the Drive's root (blue). A [locked] Vault shows a lock on its front.
 * Decoration: the row or card around it carries the name.
 */
@Composable
fun FolderIcon(folder: Node?, locked: Boolean, modifier: Modifier) {
    val tint = folderTint(folder)
    BoxWithConstraints(modifier) {
        val small = maxWidth < Tg.space.space40
        val r = if (small) Tg.space.radius4 else Tg.space.radius8
        Box(Modifier.align(Alignment.TopStart).width(maxWidth * 0.42f).height(maxHeight * 0.3f).clip(RoundedCornerShape(topStart = r, topEnd = r)).background(tint.deep))
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.86f).clip(RoundedCornerShape(r)).background(tint.deep))
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.66f).clip(RoundedCornerShape(r)).background(tint.top), contentAlignment = Alignment.Center) {
            if (locked) Icon(Lucide.Lock, null, tint = Tg.colors.iconDefault, modifier = Modifier.size(if (small) Tg.space.sizeIconSm * 0.75f else Tg.space.sizeIconSm))
        }
    }
}

package com.teragram.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import com.composables.icons.lucide.File
import com.composables.icons.lucide.FileArchive
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.Film
import com.composables.icons.lucide.Folder
import com.composables.icons.lucide.Image
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.FolderLock
import com.composables.icons.lucide.Music
import com.teragram.core.media.FileKind
import com.teragram.ui.res.*
import com.teragram.ui.theme.Tg
import org.jetbrains.compose.resources.stringResource

fun FileKind.icon(): ImageVector = when (this) {
    FileKind.Folder -> Lucide.Folder
    FileKind.Video -> Lucide.Film
    FileKind.Image -> Lucide.Image
    FileKind.Audio -> Lucide.Music
    FileKind.Pdf, FileKind.Text, FileKind.Document -> Lucide.FileText
    FileKind.Archive -> Lucide.FileArchive
    FileKind.Other -> Lucide.File
}

/** Plain-language type names for details and filters (APP-6: from resources). */
@Composable
fun FileKind.label(): String = stringResource(
    when (this) {
        FileKind.Folder -> Res.string.kind_folder
        FileKind.Video -> Res.string.kind_video
        FileKind.Image -> Res.string.kind_photo
        FileKind.Audio -> Res.string.kind_audio
        FileKind.Pdf -> Res.string.kind_pdf
        FileKind.Text -> Res.string.kind_text
        FileKind.Document -> Res.string.kind_document
        FileKind.Archive -> Res.string.kind_archive
        FileKind.Other -> Res.string.kind_file
    },
)

/** The type tile shown when a file has no thumbnail. Folders use the accent; files stay neutral. */
@Composable
fun FileGlyph(kind: FileKind, size: Dp, modifier: Modifier = Modifier, vault: Boolean = false) {
    val accent = kind == FileKind.Folder
    // One neutral circle for every kind (the accent-subtle fill vanished on dark panels); folders
    // stand out by a stronger icon instead.
    val bg: Color = Tg.colors.bgNeutralSubtle
    val fg: Color = if (accent) Tg.colors.iconDefault else Tg.colors.iconSubtle
    Box(modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Icon(if (vault) Lucide.FolderLock else kind.icon(), contentDescription = null, tint = fg, modifier = Modifier.size(size * 0.5f))
    }
}

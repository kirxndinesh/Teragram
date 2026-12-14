package com.teragram.ui.app

import androidx.compose.runtime.Composable
import com.teragram.core.UserText
import com.teragram.ui.res.Res
import com.teragram.ui.res.allStringResources
import org.jetbrains.compose.resources.stringResource

/**
 * A core message in the user's language (APP-6): looked up by its key in strings_core.xml, or its
 * English text when this build doesn't know the key (an older client reading a newer message).
 */
@Composable
fun UserText.localized(): String {
    val res = Res.allStringResources[key] ?: return english
    return stringResource(res, *args.toTypedArray())
}

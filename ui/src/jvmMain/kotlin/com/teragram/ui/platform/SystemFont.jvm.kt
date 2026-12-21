package com.teragram.ui.platform

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.SystemFont

/** The weights the app draws, each asked of the OS so a variable system font gets the right one. */
private val WEIGHTS = listOf(FontWeight.Light, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
actual fun systemUiFontFamily(): FontFamily {
    val os = System.getProperty("os.name").orEmpty().lowercase()
    // macOS names its interface font (SF Pro) by this private alias; Windows uses Segoe UI.
    val name = when {
        "mac" in os -> ".AppleSystemUIFont"
        "win" in os -> "Segoe UI"
        else -> return FontFamily.SansSerif
    }
    return FontFamily(WEIGHTS.map { SystemFont(name, it) })
}

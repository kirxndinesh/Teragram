package com.teragram.ui.platform

import androidx.compose.ui.text.font.FontFamily

/**
 * The operating system's own interface font, as Space uses it (D-038): SF Pro on macOS,
 * Segoe UI on Windows, Roboto on Android. Nothing is bundled or fetched.
 */
expect fun systemUiFontFamily(): FontFamily

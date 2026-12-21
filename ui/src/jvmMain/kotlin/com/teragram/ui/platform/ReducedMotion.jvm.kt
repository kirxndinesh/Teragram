package com.teragram.ui.platform

import androidx.compose.runtime.Composable

/** Read once: macOS keeps the Reduce motion switch in the universal access defaults. Windows reads as off for now. */
private val reduced: Boolean by lazy {
    val os = System.getProperty("os.name").orEmpty().lowercase()
    if ("mac" !in os) return@lazy false
    runCatching {
        val p = ProcessBuilder("defaults", "read", "com.apple.universalaccess", "reduceMotion").redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText().trim()
        p.waitFor()
        out == "1"
    }.getOrDefault(false)
}

@Composable
actual fun prefersReducedMotion(): Boolean = reduced

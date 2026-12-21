package com.teragram.ui.platform

import androidx.compose.ui.graphics.ImageBitmap

/** Decodes JPEG/PNG/WebP bytes, scaled down so neither side exceeds [maxDimension]. Null if unreadable. */
expect fun decodeImageBitmap(bytes: ByteArray, maxDimension: Int): ImageBitmap?

/**
 * Draws SVG bytes as a picture whose longer side is [maxDimension] (D-064). Null if unreadable or
 * where the platform has no SVG renderer (Android, for now).
 */
expect fun decodeSvgBitmap(bytes: ByteArray, maxDimension: Int): ImageBitmap?

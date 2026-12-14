package com.teragram.ui.platform

import androidx.compose.ui.graphics.ImageBitmap

/** Decodes JPEG/PNG/WebP bytes, scaled down so neither side exceeds [maxDimension]. Null if unreadable. */
expect fun decodeImageBitmap(bytes: ByteArray, maxDimension: Int): ImageBitmap?

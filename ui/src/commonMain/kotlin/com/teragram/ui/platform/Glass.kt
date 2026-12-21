package com.teragram.ui.platform

/**
 * Whether a layer can be blurred, which frosted glass needs (D-066). Android draws blur from
 * Android 12; older phones get the opaque glass colour instead.
 */
expect val canBlurBehind: Boolean

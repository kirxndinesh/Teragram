package com.teragram.ui.platform

import androidx.compose.runtime.Composable

/** Whether the system asks for less motion (macOS Reduce motion, Android's animations off). Then motion becomes fades only. */
@Composable
expect fun prefersReducedMotion(): Boolean

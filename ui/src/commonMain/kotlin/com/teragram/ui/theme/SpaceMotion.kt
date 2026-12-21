package com.teragram.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween

/**
 * Space's one curve (`--ease`, D-038): a quick start that settles gently. Every Space transition
 * uses it. The Compose token export carries durations but no easing curves, so it lives here.
 */
val SpaceEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f) // od-ignore: Space's --ease, the Compose export has no easing tokens

/** A tween on Space's curve; [ms] and [delay] come from the motion tokens. */
fun <T> spaceTween(ms: Int, delay: Int = 0): FiniteAnimationSpec<T> = tween(ms, delay, SpaceEase)

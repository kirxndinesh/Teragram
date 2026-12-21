package com.teragram.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import com.teragram.ui.res.Res
import com.teragram.ui.res.app_name
import com.teragram.ui.res.teragram_icon
import com.teragram.ui.theme.Tg
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The Teragram wordmark, in the text colour, wherever the app shows its name. Drawn from the
 * owner's brand/Wordmark.svg, so it stays sharp at any size; it reads as the app's name to
 * screen readers.
 */
@Composable
fun Wordmark(modifier: Modifier = Modifier, color: Color = Tg.colors.textPrimary) {
    val art = remember(color) { wordmarkArt(color) }
    Image(
        rememberVectorPainter(art),
        contentDescription = stringResource(Res.string.app_name),
        modifier = modifier.height(Tg.space.sizeWordmark).aspectRatio(WORDMARK_WIDTH / WORDMARK_HEIGHT),
    )
}

/** The app's icon (brand/Icon.svg), as on the Dock and home screen. Decorative: the name is beside it. */
@Composable
fun AppIcon(modifier: Modifier = Modifier) {
    Image(painterResource(Res.drawable.teragram_icon), contentDescription = null, modifier = modifier)
}

private const val WORDMARK_WIDTH = 5181.36f
private const val WORDMARK_HEIGHT = 1057.86f

/** The wordmark's outlines in [color], in its own units; [Wordmark] sizes it. */
private fun wordmarkArt(color: Color): ImageVector =
    // The default size only matters to callers that don't size it; [Wordmark] always does.
    ImageVector.Builder("Wordmark", Dp(WORDMARK_WIDTH / 100f), Dp(WORDMARK_HEIGHT / 100f), WORDMARK_WIDTH, WORDMARK_HEIGHT).apply {
        for (d in WORDMARK_PATHS) addPath(addPathNodes(d), fill = SolidColor(color))
    }.build()

private val WORDMARK_PATHS = listOf(
    "M254.11,300.53l-43.92,309.97q-13.17,90.98,82.2,90.97,42.02,0,92.86-22.58l-19.45,134.89q-56.49,26.98-122.97,26.99-103.55,0-148.72-54.58t-31.36-152.49l47.69-333.17H0l17.56-130.5h110.44L152.47,0h144.31l-24.47,170.03h185.1l-19.46,130.5H254.11Z",
    "M807.08,154.34q96.61,0,169.4,44.55t106.36,123.61,19.77,176.31q-4.41,30.75-11.3,56.47h-532.06q8.76,70.9,59.28,113.25,50.51,42.38,129.58,42.36,62.11,0,118.26-25.72,56.16-25.73,92.55-64.64l85.97,83.45q-60.89,64.01-144.33,100.4-83.44,36.37-174.42,36.39-102.28,0-178.81-45.18-76.55-45.18-112-124.23-35.46-79.06-22.28-176.31,21.32-145.55,133.96-243.13Q659.63,154.35,807.08,154.34ZM904.64,326.27q-46.13-42.05-116.39-42.05-70.27,0-128.31,42.05-58.03,42.04-85,111.04h382.73Q950.76,368.31,904.64,326.27Z",
    "M1558.23,159.36h24.47l-20.7,148.08h-24.47q-94.76,0-156.88,53.01t-75.9,142.13l-44.57,322.5h-144.29l92.86-655.05h143.67l-13.8,96Q1430.85,159.37,1558.23,159.36Z",
    "M2114.98,170.03h144.31l-92.86,655.05h-143.69l12.55-94.11q-47.7,52.08-110.75,80.94t-134.58,28.86q-90.98,0-158.44-44.86-67.45-44.86-97.87-123.3-30.42-78.42-17.25-175.06,13.17-95.98,66.19-174.74,53.01-78.75,133.65-123.61,80.63-44.86,171.6-44.86,142.43,0,214.59,109.18L2114.98,170.03ZM1837.65,701.47q85.31,0,151.2-57.41,65.88-57.4,79.69-142.75v-3.76q11.91-87.19-37.64-145.88-49.57-58.66-135.53-58.67-86.58,0-153.1,58.98-66.51,59-78.42,145.58-11.93,86.58,37.64,145.25Q1751.04,701.48,1837.65,701.47Z",
    "M2956.45,75.91h52.7l-18.19,133.65h-45.81q-28.87,0-51.76,15.38t-29.18,41.09q48.94,73.41,35.77,175.05-17.58,122.37-116.39,204.25-98.81,81.89-228.08,81.87-66.51,0-119.2-21.34-40.17,23.86-43.92,62.75-3.78,28.24,14.73,45.5,18.52,17.23,53.03,17.25h225.25q95.35,0,152.14,49.87,56.79,49.88,58.67,136.47l-154.34,40.16q2.49-39.54-25.42-63.06-27.94-23.53-76.24-23.53h-225.87q-87.23,0-134.59-46.11-47.37-46.15-36.69-120.78,6.26-48.94,35.12-91.61,28.86-42.66,71.53-66.52-75.93-82.17-58.98-205.17,17.58-122.35,116.7-204.53,99.14-82.2,229.02-82.21,81.56,0,143.69,34.52,20.06-52.71,67.14-82.83Q2894.34,75.91,2956.45,75.91ZM2751.9,441.08q7.53-64.62-30.75-107.6-38.27-42.98-104.14-42.98-67.15,0-117.65,42.98-50.51,42.99-59.29,107.6-9.42,64.01,29.16,106.98,38.58,42.99,105.73,42.99,65.89,0,116.71-42.99Q2742.48,505.08,2751.9,441.08Z",
    "M3371.31,159.36h24.47l-20.7,148.08h-24.47q-94.76,0-156.88,53.01t-75.9,142.13l-44.57,322.5h-144.29l92.86-655.05h143.67l-13.8,96Q3243.93,159.37,3371.31,159.36Z",
    "M3928.06,170.03h144.31l-92.86,655.05h-143.69l12.55-94.11q-47.7,52.08-110.75,80.94t-134.58,28.86q-90.98,0-158.44-44.86-67.45-44.86-97.87-123.3-30.42-78.42-17.25-175.06,13.17-95.98,66.19-174.74,53.01-78.75,133.65-123.61,80.63-44.86,171.6-44.86,142.42,0,214.59,109.18L3928.06,170.03ZM3650.73,701.47q85.31,0,151.2-57.41,65.88-57.4,79.69-142.75v-3.76q11.9-87.19-37.64-145.88-49.57-58.66-135.53-58.67-86.58,0-153.1,58.98-66.51,59-78.42,145.58-11.93,86.58,37.64,145.25Q3564.12,701.48,3650.73,701.47Z",
    "M4967.17,154.34q111.68,0,169.09,67.14t41.74,178.19l-60.24,425.41h-143.68l55.21-382.74q8.77-67.75-25.73-108.54-34.5-40.78-100.39-40.8-67.76,0-116.06,40.8-48.33,40.78-60.24,107.28l-53.97,384h-143.68l55.21-382.74q8.77-67.75-25.73-108.54-34.5-40.78-100.37-40.8-69.05,0-117.66,41.73-48.63,41.72-58.03,110.11l-53.97,380.24h-144.3l92.86-655.05h143.67l-11.28,76.55q88.46-92.23,217.1-92.24,72.14,0,121.71,30.13,49.55,30.12,72.16,85.33Q4815.96,154.34,4967.17,154.34Z",
)

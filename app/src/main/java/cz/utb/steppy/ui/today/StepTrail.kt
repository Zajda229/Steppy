package cz.utb.steppy.ui.today

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

private const val SHOE_COUNT = 10

// Size of the coordinate system the trail is designed in
private const val TRAIL_WIDTH = 342f
private const val TRAIL_HEIGHT = 88f

// The same shoe print as in the app icon: toe up, centered at 0,0, from -20 to 20 vertically
private const val SHOE_PATH =
    "M-1,-20 C6,-20 9.5,-14 9.5,-7 C9.5,-1 7,1.5 6.5,5 L-6.5,5 C-7,1 -9.5,-2 -9.5,-8 " +
        "C-9.5,-15 -6,-20 -1,-20 Z M-6,9 L6.2,9 C6.8,15 4.5,20 0,20 C-4.5,20 -6.8,15 -6,9 Z"

/** Ten shoe prints, each stands for 10 % of the daily goal. The current one is filled partially. */
@Composable
fun StepTrail(
    progress: Float,
    filledColor: Color,
    emptyColor: Color,
    description: String,
    modifier: Modifier = Modifier,
) {
    val shoe = remember { PathParser().parsePathString(SHOE_PATH).toPath() }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(TRAIL_WIDTH / TRAIL_HEIGHT)
            .semantics { contentDescription = description },
    ) {
        val unit = size.width / TRAIL_WIDTH
        repeat(SHOE_COUNT) { index ->
            val fill = (progress * SHOE_COUNT - index).coerceIn(0f, 1f)
            // Prints go up to the right and alternate between the left and the right foot
            val x = 18f + index * 34f
            val y = 62f - index * 4f + if (index % 2 == 0) 10f else -10f
            withTransform({
                scale(unit, unit, pivot = Offset.Zero)
                translate(x, y)
                rotate(83f, pivot = Offset.Zero)
                scale(0.76f, 0.76f, pivot = Offset.Zero)
            }) {
                drawPath(
                    path = shoe,
                    brush = when (fill) {
                        0f -> SolidColor(emptyColor)
                        1f -> SolidColor(filledColor)
                        // Two stops at the same position make a sharp edge, from heel to toe
                        else -> Brush.linearGradient(
                            0f to filledColor,
                            fill to filledColor,
                            fill to emptyColor,
                            1f to emptyColor,
                            start = Offset(0f, 20f),
                            end = Offset(0f, -20f),
                        )
                    },
                )
            }
        }
    }
}

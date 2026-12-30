package cz.utb.steppy.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Green = Color(0xFF0F5E4B)
val DeepGreen = Color(0xFF0B3B30)
val PaleGreen = Color(0xFF3B8270)
val Mint = Color(0xFF9CC9BA)
val MutedGreen = Color(0xFF4A655B)
val Amber = Color(0xFFFFB02E)
val Cream = Color(0xFFFFF6E3)
val Sand = Color(0xFFD8CDB4)

private val SteppyColors = lightColorScheme(
    primary = Green,
    onPrimary = Cream,
    secondary = Amber,
    onSecondary = DeepGreen,
    background = Cream,
    onBackground = DeepGreen,
    surface = Color.White,
    onSurface = DeepGreen,
    onSurfaceVariant = MutedGreen,
    outline = Sand,
)

@Composable
fun SteppyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SteppyColors,
        typography = SteppyTypography,
        content = content,
    )
}

package cz.utb.steppy.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import cz.utb.steppy.R

private val Nunito = FontFamily(
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
    Font(R.font.nunito_black, FontWeight.Black),
)

private fun nunito(weight: FontWeight, size: TextUnit, lineHeight: TextUnit) = TextStyle(
    fontFamily = Nunito,
    fontWeight = weight,
    fontSize = size,
    lineHeight = lineHeight,
)

val SteppyTypography = Typography(
    // Step count
    displayLarge = nunito(FontWeight.Black, 88.sp, 88.sp).copy(letterSpacing = (-3).sp),
    // Steps of the day selected in the chart
    displayMedium = nunito(FontWeight.Black, 56.sp, 62.sp).copy(letterSpacing = (-1.5).sp),
    // Screen title
    headlineSmall = nunito(FontWeight.ExtraBold, 24.sp, 32.sp),
    // Quote and card title
    titleLarge = nunito(FontWeight.Bold, 20.sp, 27.sp),
    // Buttons
    titleMedium = nunito(FontWeight.ExtraBold, 17.sp, 24.sp),
    // Small headings
    titleSmall = nunito(FontWeight.ExtraBold, 15.sp, 21.sp),
    bodyLarge = nunito(FontWeight.SemiBold, 18.sp, 26.sp),
    bodyMedium = nunito(FontWeight.SemiBold, 15.sp, 21.sp),
    // Navigation and days of the week
    labelMedium = nunito(FontWeight.Bold, 13.sp, 18.sp),
)

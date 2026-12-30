package cz.utb.steppy.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import cz.utb.steppy.R
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Language of the loaded strings.xml, so numbers and dates always match the translated texts. */
@Composable
private fun textLocale(): Locale = Locale.forLanguageTag(stringResource(R.string.locale_tag))

@Composable
fun Int.formatted(): String = NumberFormat.getIntegerInstance(textLocale()).format(this)

@Composable
fun LocalDate.formatted(@StringRes pattern: Int = R.string.date_pattern_full): String =
    DateTimeFormatter.ofPattern(stringResource(pattern), textLocale()).format(this)

@Composable
fun LocalDate.shortDayName(): String = dayOfWeek.getDisplayName(TextStyle.SHORT, textLocale())

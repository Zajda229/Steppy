package cz.utb.steppy.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import cz.utb.steppy.R
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Language of the loaded strings.xml, so numbers and dates always match the translated texts. */
@Composable
private fun textLocale(): Locale = Locale.forLanguageTag(stringResource(R.string.locale_tag))

/** For texts outside of Compose, such as notifications. */
fun Context.formatNumber(value: Int): String =
    NumberFormat.getIntegerInstance(Locale.forLanguageTag(getString(R.string.locale_tag)))
        .format(value)

@Composable
fun Int.formatted(): String = NumberFormat.getIntegerInstance(textLocale()).format(this)

@Composable
fun Long.formatted(): String = NumberFormat.getIntegerInstance(textLocale()).format(this)

/** With at most one decimal place. */
@Composable
fun Float.formatted(): String =
    NumberFormat.getNumberInstance(textLocale()).apply { maximumFractionDigits = 1 }.format(this)

/** For example 1 h 24 min. */
@Composable
fun formatDuration(millis: Long): String {
    val minutes = (millis / 60_000).toInt()
    return if (minutes < 60) {
        stringResource(R.string.duration_minutes, minutes)
    } else {
        stringResource(R.string.duration_hours_minutes, minutes / 60, minutes % 60)
    }
}

/** For example 16:00–18:00. */
@Composable
fun formatHours(startHour: Int, hourCount: Int): String =
    stringResource(R.string.hour_range, startHour, startHour + hourCount)

@Composable
fun LocalDate.formatted(@StringRes pattern: Int = R.string.date_pattern_full): String =
    DateTimeFormatter.ofPattern(stringResource(pattern), textLocale()).format(this)

@Composable
fun LocalDate.shortDayName(): String = dayOfWeek.shortName()

@Composable
fun DayOfWeek.shortName(): String = getDisplayName(TextStyle.SHORT, textLocale())

@Composable
fun DayOfWeek.fullName(): String = getDisplayName(TextStyle.FULL_STANDALONE, textLocale())

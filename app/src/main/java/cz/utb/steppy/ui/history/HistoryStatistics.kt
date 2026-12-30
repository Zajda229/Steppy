package cz.utb.steppy.ui.history

import cz.utb.steppy.data.DaySummary
import cz.utb.steppy.data.local.HourlyActivity
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt

private const val HOURS_IN_DAY = 24

/** Length of the time slot searched for as the most active one. */
const val ACTIVE_SLOT_HOURS = 2

private const val METERS_PER_FLOOR = 3f

enum class HistoryPeriod {
    Day, Week, Month, Year;

    fun startDate(today: LocalDate): LocalDate = when (this) {
        Day -> today
        Week -> today.minusDays(6)
        Month -> today.minusDays(29)
        Year -> today.withDayOfMonth(1).minusMonths(11)
    }

    /** Start of the equally long period right before this one. */
    fun previousStartDate(today: LocalDate): LocalDate = when (this) {
        Day -> startDate(today).minusDays(1)
        Week -> startDate(today).minusDays(7)
        Month -> startDate(today).minusDays(30)
        Year -> startDate(today).minusMonths(12)
    }
}

/** One bar of the chart: an hour, a day, or a whole month with its daily average. */
data class ChartBar(
    val date: LocalDate,
    /** Set only when the bar is an hour. */
    val hour: Int? = null,
    val steps: Int,
    val goal: Int,
    /** The goal was met, or the hour belongs to the most active time of the day. */
    val isHighlighted: Boolean = steps >= goal,
)

data class PeriodStatistics(
    val totalSteps: Long,
    /** Daily average without today, which is not over yet. Null when there is no finished day. */
    val averageSteps: Int?,
    /** Change of the average in percent. Null when the previous period was not fully recorded. */
    val changePercent: Int?,
    val goalMetCount: Int,
    val dayCount: Int,
    val bestDay: DaySummary?,
) {
    val goalMetPercent: Int get() = goalMetCount * 100 / dayCount
}

data class OverallStatistics(
    val totalSteps: Long,
    val goalMetCount: Int,
    val currentStreak: Int,
    val longestStreak: Int,
    val bestDay: DaySummary?,
)

/** Statistics from hourly data. Averages are per day with at least one recorded hour. */
data class ActivityStatistics(
    /** Average steps in each of 24 hours. */
    val hourlySteps: List<Int>,
    /** First hour of the most active slot, null when there are no hourly data. */
    val activeSlotStart: Int?,
    val averageActiveMillis: Long,
    /** Steps per minute of walking, null when there is too little walking to measure it. */
    val cadence: Int?,
    val ascentMeters: Float,
    val descentMeters: Float,
    val dayCount: Int,
) {
    val floors: Int get() = (ascentMeters / METERS_PER_FLOOR).roundToInt()
    val averageFloors: Float get() = if (dayCount == 0) 0f else floors.toFloat() / dayCount
}

data class WeekdayAverage(val weekday: DayOfWeek, val steps: Int)

/** All functions expect [days] without gaps, from the first recorded day to today. */
fun createChartBars(days: List<DaySummary>, period: HistoryPeriod): List<ChartBar> {
    val today = days.last()
    val start = period.startDate(today.date)
    return if (period == HistoryPeriod.Year) {
        (0L..11L).map { index ->
            val month = start.plusMonths(index)
            val monthDays = days.filter { it.date.withDayOfMonth(1) == month }
            val average = monthDays.filter { it.date < today.date }.averageSteps()
            // On the first day of a month there is no finished day yet
            ChartBar(
                date = month,
                steps = average ?: monthDays.lastOrNull()?.steps ?: 0,
                goal = today.goal,
            )
        }
    } else {
        val daysByDate = days.associateBy { it.date }
        generateSequence(start) { it.plusDays(1) }
            .takeWhile { it <= today.date }
            .map { date ->
                val day = daysByDate[date]
                ChartBar(date = date, steps = day?.steps ?: 0, goal = day?.goal ?: today.goal)
            }
            .toList()
    }
}

fun createHourBars(day: DaySummary, activity: ActivityStatistics): List<ChartBar> =
    activity.hourlySteps.mapIndexed { hour, steps ->
        ChartBar(
            date = day.date,
            hour = hour,
            steps = steps,
            goal = day.goal,
            isHighlighted = isInActiveSlot(hour, activity.activeSlotStart),
        )
    }

fun isInActiveSlot(hour: Int, slotStart: Int?): Boolean =
    slotStart != null && hour in slotStart until slotStart + ACTIVE_SLOT_HOURS

fun calculatePeriodStatistics(days: List<DaySummary>, period: HistoryPeriod): PeriodStatistics {
    val today = days.last().date
    val start = period.startDate(today)
    val previousStart = period.previousStartDate(today)
    val periodDays = days.filter { it.date >= start }

    val average = periodDays.filter { it.date < today }.averageSteps()
    val previousAverage = if (days.first().date <= previousStart) {
        days.filter { it.date >= previousStart && it.date < start }.averageSteps()
    } else {
        null
    }
    val change = if (average != null && previousAverage != null && previousAverage > 0) {
        ((average - previousAverage) * 100f / previousAverage).roundToInt()
    } else {
        null
    }

    return PeriodStatistics(
        totalSteps = periodDays.sumOf { it.steps.toLong() },
        averageSteps = average,
        changePercent = change,
        goalMetCount = periodDays.count { it.isGoalMet },
        dayCount = periodDays.size,
        bestDay = periodDays.bestDay(),
    )
}

/** Averages of the period from Monday to Sunday. Null until there is a full finished week. */
fun calculateWeekdayAverages(days: List<DaySummary>, period: HistoryPeriod): List<WeekdayAverage>? {
    val today = days.last().date
    val finishedDays = days.filter { it.date >= period.startDate(today) && it.date < today }
    val byWeekday = finishedDays.groupBy { it.date.dayOfWeek }
    return DayOfWeek.entries.map { weekday ->
        WeekdayAverage(weekday, byWeekday[weekday]?.averageSteps() ?: return null)
    }
}

fun calculateOverallStatistics(days: List<DaySummary>): OverallStatistics {
    var streak = 0
    var longestStreak = 0
    days.forEach { day ->
        streak = if (day.isGoalMet) streak + 1 else 0
        longestStreak = maxOf(longestStreak, streak)
    }
    // Today can still be finished, so it must not break the streak
    val streakDays = if (days.last().isGoalMet) days else days.dropLast(1)

    return OverallStatistics(
        totalSteps = days.sumOf { it.steps.toLong() },
        goalMetCount = days.count { it.isGoalMet },
        currentStreak = streakDays.takeLastWhile { it.isGoalMet }.size,
        longestStreak = longestStreak,
        bestDay = days.bestDay(),
    )
}

fun calculateActivityStatistics(hours: List<HourlyActivity>): ActivityStatistics {
    val dayCount = hours.distinctBy { it.date }.size
    val divisor = maxOf(dayCount, 1)
    val totalByHour = IntArray(HOURS_IN_DAY)
    hours.forEach { totalByHour[it.hour] += it.steps }

    val slots = 0..HOURS_IN_DAY - ACTIVE_SLOT_HOURS
    fun slotSteps(start: Int) = (start until start + ACTIVE_SLOT_HOURS).sumOf { totalByHour[it] }

    val totalSteps = totalByHour.sum()
    val activeMillis = hours.sumOf { it.activeMillis }
    val activeMinutes = activeMillis / 60_000f

    return ActivityStatistics(
        hourlySteps = totalByHour.map { (it.toFloat() / divisor).roundToInt() },
        activeSlotStart = if (totalSteps == 0) null else slots.maxByOrNull(::slotSteps),
        averageActiveMillis = activeMillis / divisor,
        cadence = if (activeMinutes < 5) null else (totalSteps / activeMinutes).roundToInt(),
        ascentMeters = hours.map { it.ascentMeters }.sum(),
        descentMeters = hours.map { it.descentMeters }.sum(),
        dayCount = dayCount,
    )
}

private fun List<DaySummary>.averageSteps(): Int? =
    if (isEmpty()) null else map { it.steps }.average().roundToInt()

private fun List<DaySummary>.bestDay(): DaySummary? =
    maxByOrNull { it.steps }?.takeIf { it.steps > 0 }

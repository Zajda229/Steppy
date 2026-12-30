package cz.utb.steppy.ui.history

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cz.utb.steppy.R
import cz.utb.steppy.data.DaySummary
import cz.utb.steppy.data.local.HourlyActivity
import cz.utb.steppy.ui.StatusBarIcons
import cz.utb.steppy.ui.formatDuration
import cz.utb.steppy.ui.formatHours
import cz.utb.steppy.ui.formatted
import cz.utb.steppy.ui.fullName
import cz.utb.steppy.ui.shortName
import cz.utb.steppy.ui.theme.SteppyTheme
import java.time.LocalDate
import kotlin.math.roundToInt

/** Value of the selected bar index when the whole day is shown instead of one hour. */
private const val WHOLE_DAY = -1

@Composable
fun HistoryRoute(viewModel: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    StatusBarIcons(dark = false)
    state?.let {
        HistoryScreen(
            state = it,
            hasBarometer = viewModel.hasBarometer,
            onSelectPeriod = viewModel::selectPeriod,
            onShowOlderDay = viewModel::showOlderDay,
            onShowNewerDay = viewModel::showNewerDay,
        )
    }
}

@Composable
fun HistoryScreen(
    state: HistoryUiState,
    hasBarometer: Boolean,
    onSelectPeriod: (HistoryPeriod) -> Unit,
    onShowOlderDay: () -> Unit,
    onShowNewerDay: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        HistoryHeader(state, onSelectPeriod, onShowOlderDay, onShowNewerDay)
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (state.period == HistoryPeriod.Day) {
                DayCard(state.day, state.activity)
                ClimbCard(state, hasBarometer)
            } else {
                PeriodCard(
                    title = stringResource(state.period.description()),
                    statistics = state.periodStatistics,
                )
                DayProfileCard(state.activity)
                if (state.period != HistoryPeriod.Week) WeekdayCard(state.weekdayAverages)
                ClimbCard(state, hasBarometer)
                OverallCard(state.overallStatistics)
            }
        }
    }
}

@Composable
private fun HistoryHeader(
    state: HistoryUiState,
    onSelectPeriod: (HistoryPeriod) -> Unit,
    onShowOlderDay: () -> Unit,
    onShowNewerDay: () -> Unit,
) {
    val isDay = state.period == HistoryPeriod.Day
    // Starts again after every change of the period or the day: with the latest bar, or the whole day
    var selectedIndex by rememberSaveable(state.period, state.day.date) {
        mutableIntStateOf(if (isDay) WHOLE_DAY else state.bars.lastIndex)
    }
    val typography = MaterialTheme.typography

    Surface(
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 24.dp, top = 16.dp, end = 24.dp, bottom = 26.dp),
        ) {
            Text(
                text = stringResource(R.string.nav_history),
                style = typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            PeriodSelector(
                selected = state.period,
                onSelect = onSelectPeriod,
                modifier = Modifier.padding(top = 14.dp),
            )
            if (isDay) {
                DaySwitcher(
                    state = state,
                    onShowOlderDay = onShowOlderDay,
                    onShowNewerDay = onShowNewerDay,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            SelectedValue(
                state = state,
                selectedBar = state.bars.getOrNull(selectedIndex),
                modifier = Modifier.padding(top = if (isDay) 4.dp else 18.dp),
            )
            StepsChart(
                period = state.period,
                bars = state.bars,
                goal = if (isDay) null else state.day.goal,
                selectedIndex = selectedIndex,
                onSelect = { index ->
                    // The second tap on the same hour returns to the whole day
                    selectedIndex = if (isDay && index == selectedIndex) WHOLE_DAY else index
                },
                onDrag = { selectedIndex = it },
                modifier = Modifier.padding(top = 22.dp),
            )
        }
    }
}

@Composable
private fun DaySwitcher(
    state: HistoryUiState,
    onShowOlderDay: () -> Unit,
    onShowNewerDay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = state.day.date.formatted(),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onShowOlderDay, enabled = state.hasOlderDay) {
            Icon(painterResource(R.drawable.ic_chevron_left), stringResource(R.string.older_day))
        }
        IconButton(onClick = onShowNewerDay, enabled = state.hasNewerDay) {
            Icon(painterResource(R.drawable.ic_chevron_right), stringResource(R.string.newer_day))
        }
    }
}

/** Big number above the chart. Shows the whole day when no bar is selected. */
@Composable
private fun SelectedValue(state: HistoryUiState, selectedBar: ChartBar?, modifier: Modifier) {
    val typography = MaterialTheme.typography
    val goal = (selectedBar?.goal ?: state.day.goal).formatted()
    Column(modifier = modifier) {
        if (selectedBar != null && selectedBar.hour == null) {
            Text(
                text = selectedBar.date.formatted(state.period.titlePattern()),
                style = typography.bodyLarge,
            )
        }
        Text(
            text = (selectedBar?.steps ?: state.day.steps).formatted(),
            style = typography.displayMedium,
        )
        Text(
            text = when {
                selectedBar?.hour != null ->
                    stringResource(R.string.hour_steps, formatHours(selectedBar.hour, 1))
                state.period == HistoryPeriod.Year ->
                    stringResource(R.string.month_average_of_goal, goal)
                else -> stringResource(R.string.steps_of_goal, goal)
            },
            style = typography.bodyLarge,
        )
    }
}

@Composable
private fun PeriodSelector(
    selected: HistoryPeriod,
    onSelect: (HistoryPeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(colors.onSecondary)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        HistoryPeriod.entries.forEach { period ->
            val isSelected = period == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (isSelected) colors.onPrimary else Color.Transparent)
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(period) },
                    )
                    .heightIn(min = 44.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(period.label()),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isSelected) colors.primary else colors.onPrimary,
                )
            }
        }
    }
}

@Composable
private fun PeriodCard(title: String, statistics: PeriodStatistics) {
    val notEnoughData = stringResource(R.string.stat_not_enough_data)
    StatisticsCard(
        title = title,
        rows = listOf(
            stringResource(R.string.stat_total_steps) to statistics.totalSteps.formatted(),
            stringResource(R.string.stat_average) to
                (statistics.averageSteps?.formatted() ?: notEnoughData),
            stringResource(R.string.stat_change) to
                (statistics.changePercent?.let { stringResource(R.string.stat_change_value, it) }
                    ?: notEnoughData),
            stringResource(R.string.stat_goals_met) to stringResource(
                R.string.stat_goals_met_value,
                statistics.goalMetCount,
                statistics.dayCount,
                statistics.goalMetPercent,
            ),
            stringResource(R.string.stat_best_day) to bestDayText(statistics.bestDay),
        ),
    )
}

@Composable
private fun DayCard(day: DaySummary, activity: ActivityStatistics) {
    StatisticsCard(
        title = stringResource(R.string.day_summary),
        rows = listOf(
            stringResource(R.string.stat_goal_progress) to
                stringResource(R.string.percent, (day.steps * 100L / day.goal).toInt()),
            stringResource(R.string.stat_active_slot) to activeSlotText(activity),
            stringResource(R.string.stat_active_time) to
                formatDuration(activity.averageActiveMillis),
            stringResource(R.string.stat_cadence) to cadenceText(activity),
        ),
    )
}

@Composable
private fun DayProfileCard(activity: ActivityStatistics) {
    StatisticsCard(
        title = stringResource(R.string.day_profile),
        rows = listOf(
            stringResource(R.string.stat_active_slot) to activeSlotText(activity),
            stringResource(R.string.stat_average_active_time) to
                formatDuration(activity.averageActiveMillis),
            stringResource(R.string.stat_cadence) to cadenceText(activity),
        ),
    ) {
        ProfileChart(
            values = activity.hourlySteps,
            isHighlighted = { isInActiveSlot(it, activity.activeSlotStart) },
            axisLabels = DayAxisHours.map { stringResource(R.string.hour, it) },
            description = stringResource(R.string.profile_description, activeSlotText(activity)),
        )
    }
}

@Composable
private fun WeekdayCard(averages: List<WeekdayAverage>?) {
    val title = stringResource(R.string.weekday_profile)
    val best = averages?.maxByOrNull { it.steps }
    val worst = averages?.minByOrNull { it.steps }
    if (averages == null || best == null || worst == null) {
        StatisticsCard(title, note = stringResource(R.string.stat_not_enough_data))
        return
    }
    StatisticsCard(
        title = title,
        rows = listOf(
            stringResource(R.string.stat_most_active_weekday) to weekdayText(best),
            stringResource(R.string.stat_least_active_weekday) to weekdayText(worst),
        ),
    ) {
        ProfileChart(
            values = averages.map { it.steps },
            isHighlighted = { averages[it] == best },
            axisLabels = averages.map { it.weekday.shortName() },
            description = stringResource(R.string.profile_description, weekdayText(best)),
            isLabelPerBar = true,
        )
    }
}

@Composable
private fun ClimbCard(state: HistoryUiState, hasBarometer: Boolean) {
    val title = stringResource(R.string.climb_title)
    if (!hasBarometer) {
        StatisticsCard(title, note = stringResource(R.string.climb_no_barometer))
        return
    }
    val total = state.activityWithToday
    val floors = stringResource(R.string.stat_floors) to total.floors.formatted()
    val averageFloors =
        stringResource(R.string.stat_average_floors) to state.activity.averageFloors.formatted()
    val meters = listOf(
        stringResource(R.string.stat_ascent) to metersText(total.ascentMeters),
        stringResource(R.string.stat_descent) to metersText(total.descentMeters),
    )
    StatisticsCard(
        title = title,
        rows = if (state.period == HistoryPeriod.Day) {
            listOf(floors) + meters
        } else {
            listOf(floors, averageFloors) + meters
        },
        note = stringResource(R.string.climb_note),
    )
}

@Composable
private fun OverallCard(statistics: OverallStatistics) {
    StatisticsCard(
        title = stringResource(R.string.overall),
        rows = listOf(
            stringResource(R.string.stat_total_steps) to statistics.totalSteps.formatted(),
            stringResource(R.string.stat_goals_met) to daysText(statistics.goalMetCount),
            stringResource(R.string.stat_current_streak) to daysText(statistics.currentStreak),
            stringResource(R.string.stat_longest_streak) to daysText(statistics.longestStreak),
            stringResource(R.string.stat_best_day) to bestDayText(statistics.bestDay),
        ),
    )
}

@Composable
private fun activeSlotText(activity: ActivityStatistics): String =
    activity.activeSlotStart?.let { formatHours(it, ACTIVE_SLOT_HOURS) }
        ?: stringResource(R.string.stat_not_enough_data)

@Composable
private fun cadenceText(activity: ActivityStatistics): String =
    activity.cadence?.let { stringResource(R.string.stat_cadence_value, it.formatted()) }
        ?: stringResource(R.string.stat_not_enough_data)

@Composable
private fun weekdayText(average: WeekdayAverage): String =
    average.weekday.fullName() + "\n" + average.steps.formatted()

@Composable
private fun metersText(meters: Float): String =
    stringResource(R.string.meters, meters.roundToInt().formatted())

@Composable
private fun daysText(count: Int): String =
    pluralStringResource(R.plurals.days, count, count.formatted())

/** Number of steps and the date on two lines. */
@Composable
private fun bestDayText(day: DaySummary?): String =
    if (day == null) {
        stringResource(R.string.stat_not_enough_data)
    } else {
        day.steps.formatted() + "\n" + day.date.formatted(R.string.date_pattern_numeric)
    }

@Composable
private fun StatisticsCard(
    title: String,
    rows: List<Pair<String, String>> = emptyList(),
    note: String? = null,
    chart: @Composable () -> Unit = {},
) {
    Surface(shape = RoundedCornerShape(20.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .semantics { heading() },
            )
            chart()
            rows.forEachIndexed { index, (label, value) ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.background)
                StatisticRow(label, value)
            }
            if (note != null) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun StatisticRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .weight(1f)
                .alignByBaseline(),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.alignByBaseline(),
        )
    }
}

@StringRes
private fun HistoryPeriod.label(): Int = when (this) {
    HistoryPeriod.Day -> R.string.period_day
    HistoryPeriod.Week -> R.string.period_week
    HistoryPeriod.Month -> R.string.period_month
    HistoryPeriod.Year -> R.string.period_year
}

@StringRes
private fun HistoryPeriod.description(): Int = when (this) {
    HistoryPeriod.Day -> R.string.day_summary
    HistoryPeriod.Week -> R.string.last_seven_days
    HistoryPeriod.Month -> R.string.last_thirty_days
    HistoryPeriod.Year -> R.string.last_twelve_months
}

/** Date pattern for one bar: a day, or a month in the yearly chart. */
@StringRes
internal fun HistoryPeriod.titlePattern(): Int =
    if (this == HistoryPeriod.Year) R.string.date_pattern_month else R.string.date_pattern_full

private fun previewState(period: HistoryPeriod): HistoryUiState {
    val today = LocalDate.of(2026, 12, 30)
    val steps = listOf(10_420, 7_350, 12_310, 10_080, 4_890, 11_160, 6_482)
    val days = List(420) { index ->
        DaySummary(today.minusDays(419L - index), steps[index % 7] + index * 3, 10_000)
    }
    val hours = days.takeLast(if (period == HistoryPeriod.Day) 1 else 30).flatMap { day ->
        listOf(7 to 900, 8 to 1_400, 12 to 700, 16 to 1_900, 17 to 1_200, 20 to 380)
            .map { (hour, hourSteps) ->
                HourlyActivity(day.date.toString(), hour, hourSteps, hourSteps * 560L, 4.5f, 4f)
            }
    }
    return createHistoryUiState(period, today, days, hours)
}

@Composable
private fun HistoryPreview(period: HistoryPeriod) = SteppyTheme {
    HistoryScreen(previewState(period), hasBarometer = true, {}, {}, {})
}

@Preview(name = "Day", widthDp = 390, heightDp = 1200, backgroundColor = 0xFFFFF6E3, showBackground = true)
@Composable
private fun DayPreview() = HistoryPreview(HistoryPeriod.Day)

@Preview(name = "Month", widthDp = 390, heightDp = 2200, backgroundColor = 0xFFFFF6E3, showBackground = true)
@Composable
private fun MonthPreview() = HistoryPreview(HistoryPeriod.Month)

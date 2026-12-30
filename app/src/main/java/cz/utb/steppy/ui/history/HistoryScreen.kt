package cz.utb.steppy.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cz.utb.steppy.R
import cz.utb.steppy.data.DaySummary
import cz.utb.steppy.ui.StatusBarIcons
import cz.utb.steppy.ui.formatted
import cz.utb.steppy.ui.theme.SteppyTheme
import java.time.LocalDate

@Composable
fun HistoryRoute(viewModel: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    StatusBarIcons(dark = false)
    state?.let { HistoryScreen(it) }
}

@Composable
fun HistoryScreen(state: HistoryUiState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        HistoryHeader(state.week)
        StatisticsCard(state, modifier = Modifier.padding(20.dp))
    }
}

@Composable
private fun HistoryHeader(week: List<DaySummary>) {
    // Today is selected first
    var selectedIndex by rememberSaveable { mutableIntStateOf(week.lastIndex) }
    val selectedDay = week[selectedIndex]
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.nav_history),
                    style = typography.headlineSmall,
                    modifier = Modifier
                        .alignByBaseline()
                        .semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.last_seven_days),
                    style = typography.bodyMedium,
                    modifier = Modifier.alignByBaseline(),
                )
            }
            Text(
                text = selectedDay.date.formatted(),
                style = typography.bodyLarge,
                modifier = Modifier.padding(top = 18.dp),
            )
            Text(
                text = selectedDay.steps.formatted(),
                style = typography.displayMedium,
            )
            Text(
                text = stringResource(R.string.steps_of_goal, selectedDay.goal.formatted()),
                style = typography.bodyLarge,
            )
            WeekChart(
                week = week,
                goal = week.last().goal,
                selectedIndex = selectedIndex,
                onSelect = { selectedIndex = it },
                modifier = Modifier.padding(top = 22.dp),
            )
        }
    }
}

@Composable
private fun StatisticsCard(state: HistoryUiState, modifier: Modifier = Modifier) {
    val bestDay = state.bestDay
    Surface(modifier = modifier, shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
            StatisticRow(
                label = stringResource(R.string.stat_week_goals),
                value = stringResource(
                    R.string.stat_week_goals_value,
                    state.weekGoalMetCount,
                    state.week.size,
                ),
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.background)
            StatisticRow(
                label = stringResource(R.string.stat_week_steps),
                value = state.weekSteps.formatted(),
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.background)
            StatisticRow(
                label = stringResource(R.string.stat_best_day),
                value = if (bestDay == null) {
                    stringResource(R.string.stat_no_best_day)
                } else {
                    bestDay.date.formatted(R.string.date_pattern_short)
                },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.background)
            StatisticRow(
                label = stringResource(R.string.stat_total_goals),
                value = state.totalGoalMetCount.formatted(),
            )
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
            modifier = Modifier.alignByBaseline(),
        )
    }
}

@Preview(widthDp = 390, heightDp = 764, backgroundColor = 0xFFFFF6E3, showBackground = true)
@Composable
private fun HistoryPreview() = SteppyTheme {
    val today = LocalDate.of(2026, 12, 30)
    val week = listOf(10_420, 7_350, 12_310, 10_080, 4_890, 11_160, 6_482)
        .mapIndexed { index, steps -> DaySummary(today.minusDays(6L - index), steps, 10_000) }
    HistoryScreen(HistoryUiState(week, totalGoalMetCount = 23))
}

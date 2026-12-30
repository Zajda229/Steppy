package cz.utb.steppy.ui.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cz.utb.steppy.R
import cz.utb.steppy.ui.formatHours
import cz.utb.steppy.ui.formatted
import cz.utb.steppy.ui.shortDayName
import cz.utb.steppy.ui.theme.Mint

/** Hours written under a chart of one day. */
internal val DayAxisHours = listOf(0, 6, 12, 18, 24)

/**
 * Bar chart of steps with a dashed line at [goal], when there is one.
 * A bar is selected by a tap, or by dragging a finger when the bars are narrow.
 */
@Composable
fun StepsChart(
    period: HistoryPeriod,
    bars: List<ChartBar>,
    goal: Int?,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDrag: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The scale always includes the goal, so its line never leaves the chart
    val maxValue = maxOf(goal ?: 1, bars.maxOf { it.steps })
    val colors = MaterialTheme.colorScheme

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .selectableGroup()
                    .pointerInput(bars.size) {
                        detectHorizontalDragGestures { change, _ ->
                            val index = (change.position.x / size.width * bars.size).toInt()
                            onDrag(index.coerceIn(bars.indices))
                        }
                    },
            ) {
                bars.forEachIndexed { index, bar ->
                    Bar(
                        bar = bar,
                        period = period,
                        heightFraction = bar.steps.toFloat() / maxValue,
                        selected = index == selectedIndex,
                        onClick = { onSelect(index) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (goal != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawGoalLine(
                        color = colors.onPrimary,
                        y = size.height * (1f - goal.toFloat() / maxValue),
                    )
                }
            }
        }
        when (period) {
            HistoryPeriod.Day -> SparseAxis(
                labels = DayAxisHours.map { stringResource(R.string.hour, it) },
                barCount = bars.size,
                selectedIndex = selectedIndex,
            )
            HistoryPeriod.Week -> FullAxis(bars.map { it.date.shortDayName() }, selectedIndex)
            HistoryPeriod.Month -> SparseAxis(
                labels = listOf(bars.first(), bars[bars.size / 2], bars.last())
                    .map { it.date.formatted(R.string.date_pattern_day_month) },
                barCount = bars.size,
                selectedIndex = selectedIndex,
            )
            HistoryPeriod.Year -> FullAxis(
                labels = bars.map { it.date.formatted(R.string.date_pattern_month_number) },
                selectedIndex = selectedIndex,
            )
        }
        if (goal != null) GoalLegend(goal)
    }
}

@Composable
private fun GoalLegend(goal: Int) {
    val lineColor = MaterialTheme.colorScheme.onPrimary
    Row(
        modifier = Modifier.padding(top = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(
            modifier = Modifier
                .width(26.dp)
                .height(2.dp),
        ) {
            drawGoalLine(lineColor, y = size.height / 2)
        }
        Text(
            text = stringResource(R.string.daily_goal_legend, goal.formatted()),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

private fun DrawScope.drawGoalLine(color: Color, y: Float) {
    val dash = 6.dp.toPx()
    drawLine(
        color = color,
        start = Offset(0f, y),
        end = Offset(size.width, y),
        strokeWidth = 2.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
    )
}

@Composable
private fun Bar(
    bar: ChartBar,
    period: HistoryPeriod,
    heightFraction: Float,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val steps = pluralStringResource(R.plurals.steps, bar.steps, bar.steps.formatted())
    val description = if (bar.hour != null) {
        stringResource(R.string.chart_hour_description, formatHours(bar.hour, 1), steps)
    } else {
        stringResource(
            R.string.chart_bar_description,
            bar.date.formatted(period.titlePattern()),
            steps,
            stringResource(if (bar.isHighlighted) R.string.day_met else R.string.day_missed),
        )
    }
    Box(
        modifier = modifier
            .fillMaxHeight()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.65f)
                // Bars without steps stay visible as a thin line
                .heightIn(min = 4.dp)
                .fillMaxHeight(heightFraction)
                .clip(RoundedCornerShape(topStartPercent = 25, topEndPercent = 25))
                .background(if (bar.isHighlighted) MaterialTheme.colorScheme.secondary else Mint),
        )
    }
}

/** Every bar has its label. */
@Composable
private fun FullAxis(labels: List<String>, selectedIndex: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    ) {
        labels.forEachIndexed { index, label ->
            BarLabel(
                text = label,
                selected = index == selectedIndex,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** For many bars. Only some labels fit, so a dot marks the selected bar. */
@Composable
private fun SparseAxis(labels: List<String>, barCount: Int, selectedIndex: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    ) {
        repeat(barCount) { index ->
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                val color =
                    if (index == selectedIndex) MaterialTheme.colorScheme.onPrimary else Color.Transparent
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(color, CircleShape),
                )
            }
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        labels.forEach { Text(text = it, style = MaterialTheme.typography.labelMedium) }
    }
}

@Composable
private fun BarLabel(text: String, selected: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(
            text = text,
            maxLines = 1,
            softWrap = false,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.primary else colors.onPrimary,
            modifier = Modifier
                .background(
                    color = if (selected) colors.onPrimary else Color.Transparent,
                    shape = RoundedCornerShape(12.dp),
                )
                .padding(horizontal = 6.dp, vertical = 3.dp),
        )
    }
}

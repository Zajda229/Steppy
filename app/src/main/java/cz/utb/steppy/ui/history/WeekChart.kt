package cz.utb.steppy.ui.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cz.utb.steppy.R
import cz.utb.steppy.data.DaySummary
import cz.utb.steppy.ui.formatted
import cz.utb.steppy.ui.shortDayName
import cz.utb.steppy.ui.theme.Mint

/** Bar chart of daily steps with a dashed line at [goal]. Tapping a bar selects its day. */
@Composable
fun WeekChart(
    week: List<DaySummary>,
    goal: Int,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The scale always includes the goal, so its line never leaves the chart
    val maxValue = maxOf(goal, week.maxOf { it.steps })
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
                    .selectableGroup(),
            ) {
                week.forEachIndexed { index, day ->
                    DayBar(
                        day = day,
                        heightFraction = day.steps.toFloat() / maxValue,
                        selected = index == selectedIndex,
                        onClick = { onSelect(index) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawGoalLine(colors.onPrimary, y = size.height * (1f - goal.toFloat() / maxValue))
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
        ) {
            week.forEachIndexed { index, day ->
                DayLabel(
                    text = day.date.shortDayName(),
                    selected = index == selectedIndex,
                    modifier = Modifier.weight(1f),
                )
            }
        }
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
                drawGoalLine(colors.onPrimary, y = size.height / 2)
            }
            Text(
                text = stringResource(R.string.daily_goal_legend, goal.formatted()),
                style = MaterialTheme.typography.labelMedium,
            )
        }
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
private fun DayBar(
    day: DaySummary,
    heightFraction: Float,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(
        R.string.chart_day_description,
        day.date.formatted(),
        pluralStringResource(R.plurals.steps, day.steps, day.steps.formatted()),
        stringResource(if (day.isGoalMet) R.string.day_met else R.string.day_missed),
    )
    Box(
        modifier = modifier
            .fillMaxHeight()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = Modifier
                .width(28.dp)
                // Days without steps stay visible as a thin line
                .heightIn(min = 4.dp)
                .fillMaxHeight(heightFraction)
                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .background(if (day.isGoalMet) MaterialTheme.colorScheme.secondary else Mint),
        )
    }
}

@Composable
private fun DayLabel(text: String, selected: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.primary else colors.onPrimary,
            modifier = Modifier
                .background(
                    color = if (selected) colors.onPrimary else Color.Transparent,
                    shape = RoundedCornerShape(12.dp),
                )
                .padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

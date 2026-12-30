package cz.utb.steppy.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cz.utb.steppy.ui.theme.Mint

/** Small chart inside a card, only for looking. Exact values are written below it. */
@Composable
fun ProfileChart(
    values: List<Int>,
    isHighlighted: (Int) -> Boolean,
    axisLabels: List<String>,
    description: String,
    isLabelPerBar: Boolean = false,
) {
    val maxValue = maxOf(values.max(), 1)
    Column(
        modifier = Modifier
            .padding(vertical = 10.dp)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp),
        ) {
            values.forEachIndexed { index, value ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .heightIn(min = 3.dp)
                            .fillMaxHeight(value.toFloat() / maxValue)
                            .clip(RoundedCornerShape(topStartPercent = 25, topEndPercent = 25))
                            .background(
                                if (isHighlighted(index)) MaterialTheme.colorScheme.primary else Mint,
                            ),
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            axisLabels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    modifier = if (isLabelPerBar) Modifier.weight(1f) else Modifier,
                )
            }
        }
    }
}

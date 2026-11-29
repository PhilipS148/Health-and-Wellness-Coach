package io.github.philips148.wellnesscoach.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.philips148.wellnesscoach.data.model.TrackingCategories
import io.github.philips148.wellnesscoach.data.summary.WeeklySummary
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// Information needed to display a weekly trend card.
private data class WeeklyTrendData(
    val title: String,
    val unit: String,
    val values: List<Double?>,
    val goal: Double,
    val icon: ImageVector,
    val color: Color
)

@Composable
fun WeeklyTrendSection(
    summary: WeeklySummary,
    onProgressClick: () -> Unit
) {
    val days = summary.days
    val goalSource = days.firstOrNull() ?: return
    val categories = goalSource.selectedCategories

    val today = LocalDate.now()
    val locale = LocalConfiguration.current.locales[0]

    val dateFormatter = DateTimeFormatter.ofPattern(
        "MMM d",
        locale
    )

    val dayFormatter = DateTimeFormatter.ofPattern(
        "EEEEE",
        locale
    )

    val startDate = LocalDate.parse(summary.startDate)
    val endDate = LocalDate.parse(summary.endDate)

    val dateRange =
        "${startDate.format(dateFormatter)} – " +
                endDate.format(dateFormatter)

    val dayLabels = days.map {
        LocalDate.parse(it.date).format(dayFormatter)
    }

    // Future dates should not contribute to weekly statistics.
    val recordedDays = days.map { day ->
        day.takeUnless {
            LocalDate.parse(it.date).isAfter(today)
        }
    }

    // Create trend cards for enabled goal categories.
    val trends = buildList {
        if (TrackingCategories.MEALS in categories) {
            add(
                WeeklyTrendData(
                    title = "Calories",
                    unit = "kcal/day",
                    values = recordedDays.map { day ->
                        day?.takeIf { it.hasMealRecords }
                            ?.calories?.toDouble()
                    },
                    goal = goalSource.calorieGoal.toDouble(),
                    icon = Icons.Default.LocalFireDepartment,
                    color = Color(0xFFC97D42)
                )
            )
        }

        if (TrackingCategories.HYDRATION in categories) {
            add(
                WeeklyTrendData(
                    title = "Hydration",
                    unit = "fl oz/day",
                    values = recordedDays.map { day ->
                        day?.takeIf { it.hasWaterRecords }
                            ?.waterOz?.toDouble()
                    },
                    goal = goalSource.waterGoalOz.toDouble(),
                    icon = Icons.Default.WaterDrop,
                    color = Color(0xFF4E83C5)
                )
            )
        }

        if (TrackingCategories.STEPS in categories) {
            add(
                WeeklyTrendData(
                    title = "Steps",
                    unit = "steps/day",
                    values = recordedDays.map {
                        it?.steps?.toDouble()
                    },
                    goal = goalSource.stepGoal.toDouble(),
                    icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                    color = Color(0xFF527E70)
                )
            )
        }

        if (TrackingCategories.SLEEP in categories) {
            add(
                WeeklyTrendData(
                    title = "Sleep",
                    unit = "hrs/night",
                    values = recordedDays.map {
                        it?.sleepHours
                    },
                    goal = goalSource.sleepGoalHours,
                    icon = Icons.Default.Bedtime,
                    color = Color(0xFF8070AD)
                )
            )
        }
    }

    if (trends.isEmpty()) return

    Column(
        modifier = Modifier.padding(
            horizontal = 16.dp,
            vertical = 8.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "This Week",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedButton(onClick = onProgressClick) {
                Text("View progress")
            }
        }

        Text(
            text = dateRange,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Arrange weekly trend cards into rows of two.
        trends.chunked(2).forEach { rowTrends ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowTrends.forEach { trend ->
                    WeeklyTrendCard(
                        trend = trend,
                        dayLabels = dayLabels,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (rowTrends.size == 1 && trends.size > 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        if (trends.any { it.goal > 0 }) {
            GoalLineLegend()
        }
    }
}

// Displays the weekly average and miniature chart.
@Composable
private fun WeeklyTrendCard(
    trend: WeeklyTrendData,
    dayLabels: List<String>,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]

    val formatter = NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = 1
    }

    // Missing measurements are excluded from the average.
    val average = trend.values
        .filterNotNull()
        .takeIf { it.isNotEmpty() }
        ?.average()

    val averageText = average?.let {
        formatter.format(it)
    } ?: "Not logged"

    val chartDescription = dayLabels.zip(trend.values)
        .joinToString(", ") { (day, value) ->
            "$day: ${value?.let { formatter.format(it) } ?: "No data"}"
        }

    OutlinedCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = trend.icon,
                    contentDescription = null,
                    tint = trend.color,
                    modifier = Modifier.size(22.dp)
                )

                Text(
                    text = trend.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = averageText,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = "Avg. ${trend.unit}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            MiniBarChart(
                values = trend.values,
                goal = trend.goal,
                color = trend.color,
                dayLabels = dayLabels,
                chartDescription = chartDescription
            )
        }
    }
}

// Draws one bar for each recorded daily measurement.
@Composable
private fun MiniBarChart(
    values: List<Double?>,
    goal: Double,
    color: Color,
    dayLabels: List<String>,
    chartDescription: String
) {
    if (values.isEmpty()) return

    val lineColor = MaterialTheme.colorScheme.outline

    // Include the goal in the scale so its reference line is visible.
    val maximum = maxOf(
        values.filterNotNull().maxOrNull() ?: 0.0,
        goal,
        1.0
    ) * 1.1

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .semantics {
                    contentDescription = chartDescription
                }
        ) {
            val slotWidth = size.width / values.size
            val barWidth = slotWidth * 0.65f
            val baseline = size.height - 3.dp.toPx()

            values.forEachIndexed { index, value ->
                // Leave missing and future measurements blank.
                if (value != null) {
                    val barHeight =
                        (value / maximum).toFloat()
                            .coerceIn(0f, 1f) * baseline

                    val centerX =
                        index * slotWidth + slotWidth / 2f

                    if (barHeight > 0f) {
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(
                                x = centerX - barWidth / 2f,
                                y = baseline - barHeight
                            ),
                            size = Size(
                                width = barWidth,
                                height = barHeight
                            ),
                            cornerRadius = CornerRadius(
                                minOf(
                                    3.dp.toPx(),
                                    barHeight / 2f
                                )
                            )
                        )
                    } else {
                        // A dot represents an actual recorded zero.
                        drawCircle(
                            color = color,
                            radius = 2.dp.toPx(),
                            center = Offset(centerX, baseline)
                        )
                    }
                }
            }

            // Draw the current daily goal as a dashed line.
            if (goal > 0.0) {
                val goalY = baseline -
                        (goal / maximum).toFloat() * baseline

                drawLine(
                    color = lineColor,
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(
                            4.dp.toPx(),
                            3.dp.toPx()
                        )
                    )
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth()
        ) {
            dayLabels.forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Explains the dashed reference line used in the charts.
@Composable
private fun GoalLineLegend() {
    val lineColor = MaterialTheme.colorScheme.outline

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(
            modifier = Modifier
                .size(width = 28.dp, height = 8.dp)
        ) {
            drawLine(
                color = lineColor,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(
                    floatArrayOf(
                        4.dp.toPx(),
                        3.dp.toPx()
                    )
                )
            )
        }

        Text(
            text = "Daily goal",
            modifier = Modifier.padding(start = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
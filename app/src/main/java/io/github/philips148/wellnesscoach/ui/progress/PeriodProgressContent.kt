package io.github.philips148.wellnesscoach.ui.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import io.github.philips148.wellnesscoach.data.model.TrackingCategories
import io.github.philips148.wellnesscoach.data.summary.CardioSummary
import io.github.philips148.wellnesscoach.data.summary.DailySummary
import io.github.philips148.wellnesscoach.data.summary.GoalStatistics
import io.github.philips148.wellnesscoach.data.summary.ProgressStatistics
import io.github.philips148.wellnesscoach.util.ProgressPeriod
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

// Shared content for weekly and monthly progress reports.
@Composable
fun PeriodProgressContent(
    days: List<DailySummary>,
    statistics: ProgressStatistics,
    period: ProgressPeriod,
    modifier: Modifier = Modifier
) {
    val categories = days.firstOrNull()
        ?.selectedCategories.orEmpty()

    val today = LocalDate.now()
    val locale = LocalConfiguration.current.locales[0]

    val dateFormat = DateTimeFormatter.ofPattern(
        if (period == ProgressPeriod.WEEKLY) "EEE" else "d",
        locale
    )

    // Keep every date in the chart, but exclude future measurements.
    fun chartPoints(
        measurement: (DailySummary) -> Double?
    ): List<ProgressChartPoint> {
        return days.map { day ->
            val date = LocalDate.parse(day.date)

            ProgressChartPoint(
                label = date.format(dateFormat),
                value = if (date.isAfter(today)) {
                    null
                } else {
                    measurement(day)
                }
            )
        }
    }

    val showMeals = TrackingCategories.MEALS in categories
    val showHydration = TrackingCategories.HYDRATION in categories
    val showSteps = TrackingCategories.STEPS in categories
    val showWorkouts = TrackingCategories.WORKOUTS in categories
    val showSleep = TrackingCategories.SLEEP in categories
    val showMood = TrackingCategories.MOOD in categories
    val showStress = TrackingCategories.STRESS in categories
    val showEnergy = TrackingCategories.ENERGY in categories

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showMeals || showHydration) {
            ProgressSectionTitle("Nutrition")

            if (showMeals) {
                PeriodGoalCard(
                    title = "Calories",
                    statistics = statistics.calories,
                    elapsedDays = statistics.elapsedDays,
                    unit = "kcal",
                    icon = Icons.Default.LocalFireDepartment,
                    color = ProgressCalorieColor,
                    goalLabel = "Days Within Goal",
                    points = chartPoints {
                        it.calories.toDouble()
                            .takeIf { _ -> it.hasMealRecords }
                    }
                )
            }

            if (showHydration) {
                PeriodGoalCard(
                    title = "Hydration",
                    statistics = statistics.hydration,
                    elapsedDays = statistics.elapsedDays,
                    unit = "fl oz",
                    icon = Icons.Default.WaterDrop,
                    color = ProgressWaterColor,
                    points = chartPoints {
                        it.waterOz.toDouble()
                            .takeIf { _ -> it.hasWaterRecords }
                    }
                )
            }
        }

        if (showSteps || showWorkouts) {
            ProgressSectionTitle("Physical Activity")

            if (showSteps) {
                PeriodGoalCard(
                    title = "Steps",
                    statistics = statistics.steps,
                    elapsedDays = statistics.elapsedDays,
                    unit = "steps",
                    icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                    color = ProgressActivityColor,
                    points = chartPoints {
                        it.steps?.toDouble()
                    }
                )
            }

            if (showWorkouts) {
                ProgressStatisticRow(
                    label = "Active Workout Days",
                    value = "${statistics.activeWorkoutDays} of " +
                            "${statistics.elapsedDays}"
                )

                PeriodStrengthCard(
                    statistics = statistics,
                    points = chartPoints {
                        it.strengthSetCount.toDouble()
                            .takeIf { _ ->
                                it.strengthExerciseCount > 0
                            }
                    }
                )

                PeriodCardioCard(
                    title = "Walking",
                    summary = statistics.walking,
                    icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                    distancePoints = chartPoints {
                        it.walking.distanceMiles
                    },
                    durationPoints = chartPoints {
                        it.walking.durationMinutes?.toDouble()
                    }
                )

                PeriodCardioCard(
                    title = "Running",
                    summary = statistics.running,
                    icon = Icons.AutoMirrored.Filled.DirectionsRun,
                    distancePoints = chartPoints {
                        it.running.distanceMiles
                    },
                    durationPoints = chartPoints {
                        it.running.durationMinutes?.toDouble()
                    }
                )
            }
        }

        if (showSleep || showMood || showStress || showEnergy) {
            ProgressSectionTitle("Recovery & Wellbeing")

            if (showSleep) {
                PeriodGoalCard(
                    title = "Sleep",
                    statistics = statistics.sleep,
                    elapsedDays = statistics.elapsedDays,
                    unit = "hours",
                    icon = Icons.Default.Bedtime,
                    color = ProgressRecoveryColor,
                    points = chartPoints {
                        it.sleepHours
                    }
                )
            }

            if (showMood || showStress || showEnergy) {
                val series = buildList {
                    if (showMood) {
                        add(
                            ProgressChartSeries(
                                label = "Mood",
                                color = ProgressMoodColor,
                                values = chartPoints {
                                    it.mood
                                }.map { it.value }
                            )
                        )
                    }

                    if (showStress) {
                        add(
                            ProgressChartSeries(
                                label = "Stress",
                                color = ProgressRecoveryColor,
                                values = chartPoints {
                                    it.stressLevel
                                }.map { it.value }
                            )
                        )
                    }

                    if (showEnergy) {
                        add(
                            ProgressChartSeries(
                                label = "Energy",
                                color = ProgressActivityColor,
                                values = chartPoints {
                                    it.energyLevel
                                }.map { it.value }
                            )
                        )
                    }
                }

                ProgressCheckInCard(
                    subtitle = "Period Averages",
                    showMood = showMood,
                    showStress = showStress,
                    showEnergy = showEnergy,
                    mood = statistics.averageMood,
                    stress = statistics.averageStress,
                    energy = statistics.averageEnergy
                ) {
                    if (series.any { item ->
                            item.values.any { it != null }
                        }
                    ) {
                        Text(
                            text = "Rating Trends",
                            style = MaterialTheme.typography.titleSmall
                        )

                        ProgressLineChart(
                            labels = chartPoints { null }
                                .map { it.label },
                            series = series
                        )

                        ProgressRatingLegend(series)
                    } else {
                        ProgressNoData(
                            "No ratings recorded for this period."
                        )
                    }
                }
            }
        }
    }
}

// Display averages, goal statistics and daily measurements.
@Composable
private fun PeriodGoalCard(
    title: String,
    statistics: GoalStatistics,
    elapsedDays: Int,
    unit: String,
    icon: ImageVector,
    color: Color,
    points: List<ProgressChartPoint>,
    goalLabel: String = "Days Meeting Goal"
) {
    ProgressDetailsCard(
        title = title,
        icon = icon,
        color = color
    ) {
        Text(
            text = "Daily Average",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = formatPeriodAmount(
                statistics.average,
                unit
            ),
            style = MaterialTheme.typography.headlineSmall
        )

        ProgressStatisticRow(
            label = "Daily Goal",
            value = formatPeriodAmount(
                statistics.goal,
                unit
            )
        )

        if (statistics.recordedDays > 0) {
            ProgressBarChart(
                points = points,
                barColor = color,
                goal = statistics.goal
            )

            if (statistics.goal != null) {
                ProgressGoalLegend()
            }
        } else {
            ProgressNoData(
                "No records for this period."
            )
        }

        HorizontalDivider()

        ProgressStatisticRow(
            label = "Days Recorded",
            value = "${statistics.recordedDays} of $elapsedDays"
        )

        ProgressStatisticRow(
            label = goalLabel,
            value = if (statistics.daysWithGoal > 0) {
                "${statistics.daysMeetingGoal} of " +
                        "${statistics.daysWithGoal}"
            } else {
                "—"
            }
        )
    }
}

// Display strength training volume for the reporting period.
@Composable
private fun PeriodStrengthCard(
    statistics: ProgressStatistics,
    points: List<ProgressChartPoint>
) {
    ProgressDetailsCard(
        title = "Strength Training",
        icon = Icons.Default.FitnessCenter,
        color = ProgressRecoveryColor
    ) {
        if (statistics.strengthExerciseCount > 0) {
            ProgressStatisticRow(
                label = "Total Exercises",
                value = statistics.strengthExerciseCount.toString()
            )

            ProgressStatisticRow(
                label = "Total Sets",
                value = statistics.strengthSetCount.toString()
            )

            Text(
                text = "Daily Sets",
                style = MaterialTheme.typography.titleSmall
            )

            ProgressBarChart(
                points = points,
                barColor = ProgressRecoveryColor
            )
        } else {
            ProgressNoData(
                "No strength exercises recorded."
            )
        }
    }
}

// Display separate walking or running statistics.
@Composable
private fun PeriodCardioCard(
    title: String,
    summary: CardioSummary,
    icon: ImageVector,
    distancePoints: List<ProgressChartPoint>,
    durationPoints: List<ProgressChartPoint>
) {
    var showDuration by rememberSaveable {
        mutableStateOf(false)
    }

    ProgressDetailsCard(
        title = title,
        icon = icon,
        color = ProgressActivityColor
    ) {
        if (summary.count > 0) {
            ProgressStatisticRow(
                label = "Total Distance",
                value = formatPeriodAmount(
                    summary.distanceMiles,
                    "mi"
                )
            )

            ProgressStatisticRow(
                label = "Total Duration",
                value = summary.durationMinutes?.let {
                    formatProgressDuration(it)
                } ?: "—"
            )

            ProgressStatisticRow(
                label = "Average Pace",
                value = formatProgressPace(
                    summary.averagePaceMinutesPerMile
                )
            )

            HorizontalDivider()

            // Allow switching between distance and duration charts.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!showDuration) {
                    Button(
                        onClick = { showDuration = false },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(8.dp)
                    ) {
                        Text("Distance")
                    }

                    OutlinedButton(
                        onClick = { showDuration = true },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(8.dp)
                    ) {
                        Text("Duration")
                    }
                } else {
                    OutlinedButton(
                        onClick = { showDuration = false },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(8.dp)
                    ) {
                        Text("Distance")
                    }

                    Button(
                        onClick = { showDuration = true },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(8.dp)
                    ) {
                        Text("Duration")
                    }
                }
            }

            Text(
                text = if (showDuration) {
                    "Daily Duration (min)"
                } else {
                    "Daily Distance (mi)"
                },
                style = MaterialTheme.typography.titleSmall
            )

            val points = if (showDuration) {
                durationPoints
            } else {
                distancePoints
            }

            if (points.any { it.value != null }) {
                ProgressBarChart(
                    points = points,
                    barColor = ProgressActivityColor
                )
            } else {
                ProgressNoData(
                    "No measurements recorded for this period."
                )
            }
        } else {
            ProgressNoData("No activities recorded.")
        }
    }
}

// Display the dashed goal line used by the bar charts.
@Composable
private fun ProgressGoalLegend() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(
            modifier = Modifier.size(
                width = 28.dp,
                height = 12.dp
            )
        ) {
            drawLine(
                color = Color(0xFF323E71),
                start = Offset(0f, size.height / 2),
                end = Offset(size.width, size.height / 2),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(
                    floatArrayOf(
                        5.dp.toPx(),
                        4.dp.toPx()
                    )
                )
            )
        }

        Text(
            text = " Daily Goal",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// Identify the enabled rating categories on the line chart.
@Composable
private fun ProgressRatingLegend(
    series: List<ProgressChartSeries>
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(
            12.dp,
            Alignment.CenterHorizontally
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        series.forEach { item ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            color = item.color,
                            shape = CircleShape
                        )
                )

                Text(
                    text = item.label,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

// Format reporting period measurements and durations.
@Composable
private fun formatPeriodAmount(
    value: Double?,
    unit: String
): String {
    if (value == null || !value.isFinite()) {
        return "—"
    }

    return if (unit == "hours") {
        formatProgressDuration(
            (value * 60).roundToInt()
        )
    } else {
        "${formatProgressNumber(value)} $unit"
    }
}

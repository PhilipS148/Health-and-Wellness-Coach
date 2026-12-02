
package io.github.philips148.wellnesscoach.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.philips148.wellnesscoach.data.model.TrackingCategories
import io.github.philips148.wellnesscoach.data.summary.CardioSummary
import io.github.philips148.wellnesscoach.data.summary.DailySummary
import io.github.philips148.wellnesscoach.ui.components.TrackerGoalCard
import java.text.NumberFormat
import kotlin.math.roundToInt

// Use the same category colors as the individual trackers.
internal val ProgressCalorieColor = Color(0xFFC97D42)
internal val ProgressWaterColor = Color(0xFF4E83C5)
internal val ProgressActivityColor = Color(0xFF527E70)
internal val ProgressRecoveryColor = Color(0xFF8070AD)
internal val ProgressMoodColor = Color(0xFFC39142)

// Display statistics for one selected date.
@Composable
fun DailyProgressContent(
    summary: DailySummary,
    modifier: Modifier = Modifier
) {
    val categories = summary.selectedCategories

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
                TrackerGoalCard(
                    title = "Calories",
                    total = summary.calories.toDouble()
                        .takeIf { summary.hasMealRecords },
                    goal = summary.calorieGoal.toDouble(),
                    unit = "kcal",
                    icon = Icons.Default.LocalFireDepartment,
                    color = ProgressCalorieColor
                )
            }

            if (showHydration) {
                TrackerGoalCard(
                    title = "Hydration",
                    total = summary.waterOz.toDouble()
                        .takeIf { summary.hasWaterRecords },
                    goal = summary.waterGoalOz.toDouble(),
                    unit = "fl oz",
                    icon = Icons.Default.WaterDrop,
                    color = ProgressWaterColor
                )
            }
        }

        if (showSteps || showWorkouts) {
            ProgressSectionTitle("Physical Activity")

            if (showSteps) {
                TrackerGoalCard(
                    title = "Steps",
                    total = summary.steps?.toDouble(),
                    goal = summary.stepGoal.toDouble(),
                    unit = "steps",
                    icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                    color = ProgressActivityColor
                )
            }

            if (showWorkouts) {
                ProgressDetailsCard(
                    title = "Strength Training",
                    icon = Icons.Default.FitnessCenter,
                    color = ProgressRecoveryColor
                ) {
                    if (summary.strengthExerciseCount == 0) {
                        ProgressNoData("No strength exercises recorded.")
                    } else {
                        ProgressStatisticRow(
                            label = "Exercises",
                            value = summary.strengthExerciseCount.toString()
                        )

                        ProgressStatisticRow(
                            label = "Sets",
                            value = summary.strengthSetCount.toString()
                        )
                    }
                }

                DailyCardioCard(
                    title = "Walking",
                    summary = summary.walking,
                    icon = Icons.AutoMirrored.Filled.DirectionsWalk
                )

                DailyCardioCard(
                    title = "Running",
                    summary = summary.running,
                    icon = Icons.AutoMirrored.Filled.DirectionsRun
                )
            }
        }

        if (showSleep || showMood || showStress || showEnergy) {
            ProgressSectionTitle("Recovery & Wellbeing")

            if (showSleep) {
                TrackerGoalCard(
                    title = "Sleep",
                    total = summary.sleepHours,
                    goal = summary.sleepGoalHours,
                    unit = "hours",
                    icon = Icons.Default.Bedtime,
                    color = ProgressRecoveryColor,
                    formatAmount = { hours ->
                        formatProgressDuration(
                            (hours * 60).roundToInt()
                        )
                    }
                )
            }

            if (showMood || showStress || showEnergy) {
                ProgressCheckInCard(
                    subtitle = "Daily Average",
                    showMood = showMood,
                    showStress = showStress,
                    showEnergy = showEnergy,
                    mood = summary.mood,
                    stress = summary.stressLevel,
                    energy = summary.energyLevel
                )
            }
        }
    }
}

// Display the distance, duration and pace for one cardio activity.
@Composable
private fun DailyCardioCard(
    title: String,
    summary: CardioSummary,
    icon: ImageVector
) {
    ProgressDetailsCard(
        title = title,
        icon = icon,
        color = ProgressActivityColor
    ) {
        if (summary.count == 0) {
            ProgressNoData("No activities recorded.")
        } else {
            ProgressStatisticRow(
                label = "Distance",
                value = summary.distanceMiles?.let {
                    "${formatProgressNumber(it)} mi"
                } ?: "—"
            )

            ProgressStatisticRow(
                label = "Duration",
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
        }
    }
}

// Shared heading for Progress sections.
@Composable
internal fun ProgressSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold
    )
}

// Shared card for statistics and charts.
@Composable
internal fun ProgressDetailsCard(
    title: String,
    icon: ImageVector,
    color: Color,
    content: @Composable () -> Unit
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            color = color.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            content()
        }
    }
}

// Display a statistic and its corresponding value.
@Composable
internal fun ProgressStatisticRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// Display a message when a category has no records.
@Composable
internal fun ProgressNoData(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

// Shared rating card for daily and period averages.
@Composable
internal fun ProgressCheckInCard(
    subtitle: String,
    showMood: Boolean,
    showStress: Boolean,
    showEnergy: Boolean,
    mood: Double?,
    stress: Double?,
    energy: Double?,
    chartContent: @Composable () -> Unit = {}
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Daily Check-In",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showMood) {
                    ProgressRatingTile(
                        label = "Mood",
                        value = mood,
                        icon = Icons.Default.Mood,
                        color = ProgressMoodColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (showStress) {
                    ProgressRatingTile(
                        label = "Stress",
                        value = stress,
                        icon = Icons.Default.Psychology,
                        color = ProgressRecoveryColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (showEnergy) {
                    ProgressRatingTile(
                        label = "Energy",
                        value = energy,
                        icon = Icons.Default.Bolt,
                        color = ProgressActivityColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            chartContent()
        }
    }
}

// Display an individual check-in rating.
@Composable
private fun ProgressRatingTile(
    label: String,
    value: Double?,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(
                color = color.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(24.dp)
        )

        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall
        )

        Text(
            text = value?.let {
                formatProgressNumber(it)
            } ?: "—",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )

        Text(
            text = "out of 10",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// Format measurements using the device's locale.
@Composable
internal fun formatProgressNumber(value: Double): String {
    val locale = LocalConfiguration.current.locales[0]

    return NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = 1
    }.format(value)
}

// Convert minutes into a readable duration.
internal fun formatProgressDuration(minutes: Int): String {
    val hours = minutes / 60
    val remainingMinutes = minutes % 60

    return when {
        hours == 0 -> "$remainingMinutes min"
        remainingMinutes == 0 -> "$hours h"
        else -> "$hours h $remainingMinutes min"
    }
}

// Convert decimal minutes per mile into minutes and seconds.
internal fun formatProgressPace(pace: Double?): String {
    if (pace == null || !pace.isFinite() || pace <= 0.0) {
        return "—"
    }

    val totalSeconds = (pace * 60).roundToInt()
    val minutes = totalSeconds / 60
    val seconds = (totalSeconds % 60)
        .toString()
        .padStart(2, '0')

    return "$minutes:$seconds /mi"
}
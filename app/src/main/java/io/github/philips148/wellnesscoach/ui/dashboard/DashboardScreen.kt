package io.github.philips148.wellnesscoach.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.philips148.wellnesscoach.data.summary.DailySummary

import io.github.philips148.wellnesscoach.data.model.TrackingCategories

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import androidx.compose.ui.platform.LocalConfiguration

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import java.text.NumberFormat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.ui.draw.clip

import androidx.compose.material.icons.filled.SentimentSatisfied
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Bolt

import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.ui.text.style.TextOverflow

import androidx.compose.material3.OutlinedButton

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onRefresh: () -> Unit,
    onMealsClick: () -> Unit,
    onHydrationClick: () -> Unit,
    onStepsClick: () -> Unit,
    onWorkoutsClick: () -> Unit,
    onSleepClick: () -> Unit,
    onCheckInClick: () -> Unit,
    onEditGoalsClick: () -> Unit,
    onProgressClick: () -> Unit,
    onProfileClick: () -> Unit
) {

    val lifecycleOwner = LocalLifecycleOwner.current

    // Refresh when returning from a tracker.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefresh()
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            DashboardHeader(
                displayName = uiState.displayName,
                onProfileClick = onProfileClick
            )
        }

        if (uiState.isLoading) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    CircularProgressIndicator()

                    Spacer(
                        modifier = Modifier.height(12.dp)
                    )

                    Text("Loading dashboard...")
                }
            }
        }

        uiState.errorMessage?.let { message ->
            item {
                ErrorCard(
                    message = message,
                    onRetry = onRefresh
                )
            }
        }

        uiState.dailySummary?.let { summary ->
            item {
                GoalSection(
                    summary = summary,
                    onMealsClick = onMealsClick,
                    onHydrationClick = onHydrationClick,
                    onStepsClick = onStepsClick,
                    onSleepClick = onSleepClick,
                    onEditGoalsClick = onEditGoalsClick
                )
            }

            item {
                QuickLogSection(
                    summary = summary,
                    onMealsClick = onMealsClick,
                    onHydrationClick = onHydrationClick,
                    onWorkoutsClick = onWorkoutsClick,
                    onSleepClick = onSleepClick
                )
            }

            item {
                TodayActivitySection(
                    summary = summary,
                    onWorkoutsClick = onWorkoutsClick
                )
            }

            item {
                DailyCheckInSection(
                    summary = summary,
                    onCheckInClick = onCheckInClick
                )
            }

            // Provide access to tracking settings if all categories are disabled.
            if (summary.selectedCategories.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No tracking categories selected.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        TextButton(onClick = onEditGoalsClick) {
                            Text("Choose tracking categories")
                        }
                    }
                }
            }
        }

        uiState.weeklySummary?.let { summary ->
            item {
                WeeklyTrendSection(
                    summary = summary,
                    onProgressClick = onProgressClick
                )
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    displayName: String,
    onProfileClick: () -> Unit
) {
    // Format the weekday and date separately.
    val locale = LocalConfiguration.current.locales[0]
    val today = LocalDate.now()

    val weekday = today.format(
        DateTimeFormatter.ofPattern("EEEE", locale)
    )

    val date = today.format(
        DateTimeFormatter.ofPattern("MMMM d", locale)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = weekday,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )

            Text(
                text = date,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }

        // Display the signed-in user's name and profile shortcut.
        Row(
            modifier = Modifier
                .widthIn(max = 160.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onProfileClick)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f, fill = false),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = displayName.ifBlank { "Account" },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "My profile",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        color = MaterialTheme.colorScheme
                            .onPrimary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(50)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PersonOutline,
                    contentDescription = "Open profile",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

// Information needed to display an individual daily goal.
private data class GoalCardData(
    val title: String,
    val value: String?,
    val goal: String,
    val progress: Double?,
    val icon: ImageVector,
    val color: Color,
    val onClick: () -> Unit
)

@Composable
private fun GoalSection(
    summary: DailySummary,
    onMealsClick: () -> Unit,
    onHydrationClick: () -> Unit,
    onStepsClick: () -> Unit,
    onSleepClick: () -> Unit,
    onEditGoalsClick: () -> Unit
) {
    val categories = summary.selectedCategories

    // Format numbers using the device's language settings.
    val locale = LocalConfiguration.current.locales[0]
    val formatter = NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = 1
    }

    // Only create cards for the user's enabled tracking categories.
    val goals = buildList {
        if (TrackingCategories.MEALS in categories) {
            add(
                GoalCardData(
                    title = "Calories",
                    value = if (summary.hasMealRecords) {
                        formatter.format(summary.calories)
                    } else null,
                    goal = "${formatter.format(summary.calorieGoal)} kcal",
                    progress = summary.calorieProgress,
                    icon = Icons.Default.LocalFireDepartment,
                    color = Color(0xFFC97D42),
                    onClick = onMealsClick
                )
            )
        }

        if (TrackingCategories.HYDRATION in categories) {
            add(
                GoalCardData(
                    title = "Hydration",
                    value = if (summary.hasWaterRecords) {
                        formatter.format(summary.waterOz)
                    } else null,
                    goal = "${summary.waterGoalOz} fl oz",
                    progress = summary.waterProgress,
                    icon = Icons.Default.WaterDrop,
                    color = Color(0xFF4E83C5),
                    onClick = onHydrationClick
                )
            )
        }

        if (TrackingCategories.STEPS in categories) {
            add(
                GoalCardData(
                    title = "Steps",
                    value = summary.steps?.let {
                        formatter.format(it)
                    },
                    goal = "${formatter.format(summary.stepGoal)} steps",
                    progress = summary.stepProgress,
                    icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                    color = Color(0xFF527E70),
                    onClick = onStepsClick
                )
            )
        }

        if (TrackingCategories.SLEEP in categories) {
            add(
                GoalCardData(
                    title = "Sleep",
                    value = summary.sleepHours?.let {
                        formatter.format(it)
                    },
                    goal = "${formatter.format(summary.sleepGoalHours)} hrs",
                    progress = summary.sleepProgress,
                    icon = Icons.Default.Bedtime,
                    color = Color(0xFF8070AD),
                    onClick = onSleepClick
                )
            )
        }
    }

    if (goals.isEmpty()) return

    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daily Goals",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedButton(onClick = onEditGoalsClick) {
                Text("Edit goals")
            }
        }

        // Arrange the enabled goal cards into rows of two.
        goals.chunked(2).forEach { rowGoals ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowGoals.forEach { goal ->
                    GoalCard(
                        goal = goal,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Keep the card width consistent if a row has one card.
                if (rowGoals.size == 1 && goals.size > 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

// Displays a goal's recorded value, target, and progress ring.
@Composable
private fun GoalCard(
    goal: GoalCardData,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        onClick = goal.onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = goal.icon,
                    contentDescription = null,
                    tint = goal.color,
                    modifier = Modifier.size(22.dp)
                )

                Text(
                    text = goal.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Keep the ring between empty and fully completed.
                CircularProgressIndicator(
                    progress = {
                        (goal.progress ?: 0.0)
                            .toFloat()
                            .coerceIn(0f, 1f)
                    },
                    modifier = Modifier.size(40.dp),
                    color = goal.color,
                    trackColor = goal.color.copy(alpha = 0.15f),
                    strokeWidth = 5.dp
                )

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = goal.value ?: "Not logged",
                        style = if (goal.value == null) {
                            MaterialTheme.typography.bodySmall
                        } else {
                            MaterialTheme.typography.titleLarge
                        },
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = "/ ${goal.goal}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// Information needed for a quick logging shortcut.
private data class QuickLogAction(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
private fun QuickLogSection(
    summary: DailySummary,
    onMealsClick: () -> Unit,
    onHydrationClick: () -> Unit,
    onWorkoutsClick: () -> Unit,
    onSleepClick: () -> Unit
) {
    val categories = summary.selectedCategories

    // Only display shortcuts for enabled tracking categories.
    val actions = buildList {
        if (TrackingCategories.MEALS in categories) {
            add(
                QuickLogAction(
                    "Meal",
                    Icons.Default.Restaurant,
                    onMealsClick
                )
            )
        }

        if (TrackingCategories.HYDRATION in categories) {
            add(
                QuickLogAction(
                    "Water",
                    Icons.Default.WaterDrop,
                    onHydrationClick
                )
            )
        }

        if (TrackingCategories.WORKOUTS in categories) {
            add(
                QuickLogAction(
                    "Workout",
                    Icons.Default.FitnessCenter,
                    onWorkoutsClick
                )
            )
        }

        if (TrackingCategories.SLEEP in categories) {
            add(
                QuickLogAction(
                    "Sleep",
                    Icons.Default.Bedtime,
                    onSleepClick
                )
            )
        }
    }

    if (actions.isEmpty()) return

    Column(
        modifier = Modifier.padding(
            horizontal = 16.dp,
            vertical = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Quick Log",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            actions.forEach { action ->
                QuickLogButton(
                    action = action,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// Reusable shortcut with an icon and label.
@Composable
private fun QuickLogButton(
    action: QuickLogAction,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = action.onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .wrapContentWidth()
                .widthIn(max = 80.dp)
                .fillMaxWidth()
                .height(56.dp)
                .background(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = action.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
        }

        Text(
            text = action.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun TodayActivitySection(
    summary: DailySummary,
    onWorkoutsClick: () -> Unit
) {
    // Hide activity statistics if workout tracking is disabled.
    if (TrackingCategories.WORKOUTS !in summary.selectedCategories) {
        return
    }

    val locale = LocalConfiguration.current.locales[0]
    val formatter = NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = 2
    }

    val hasStrength = summary.strengthExerciseCount > 0
    val hasWalkingRunning = summary.walkingRunningCount > 0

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
                text = "Today's Activity",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedButton(onClick = onWorkoutsClick) {
                Text("View workouts")
            }
        }

        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Display a compact empty state when no activity is recorded.
                if (!hasStrength && !hasWalkingRunning) {
                    ActivitySectionHeader(
                        title = "No activity logged",
                        icon = Icons.Default.FitnessCenter,
                        color = Color(0xFF8070AD)
                    )

                    Button(
                        onClick = onWorkoutsClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Log activity")
                    }
                }

                // Show strength statistics only when exercises exist.
                if (hasStrength) {
                    ActivitySectionHeader(
                        title = "Strength Training",
                        icon = Icons.Default.FitnessCenter,
                        color = Color(0xFF8070AD)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ActivityMetric(
                            value = summary.strengthExerciseCount.toString(),
                            label = "Exercises logged",
                            modifier = Modifier.weight(1f)
                        )

                        ActivityMetric(
                            value = summary.strengthSetCount.toString(),
                            label = "Total sets",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Separate the two activity types when both are recorded.
                if (hasStrength && hasWalkingRunning) {
                    androidx.compose.material3.HorizontalDivider()
                }

                // Show combined walking and running statistics.
                if (hasWalkingRunning) {
                    ActivitySectionHeader(
                        title = "Walking & Running",
                        icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                        color = Color(0xFF4E83C5)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ActivityMetric(
                            value = summary.walkingRunningMinutes?.let {
                                "$it min"
                            } ?: "Not logged",
                            label = "Duration",
                            modifier = Modifier.weight(1f)
                        )

                        ActivityMetric(
                            value = summary.walkingRunningDistanceMiles?.let {
                                "${formatter.format(it)} mi"
                            } ?: "Not logged",
                            label = "Distance",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

// Shared icon and heading for each activity type.
@Composable
private fun ActivitySectionHeader(
    title: String,
    icon: ImageVector,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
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
                modifier = Modifier.size(24.dp)
            )
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium
        )
    }
}

// Reusable component for displaying an activity measurement.
@Composable
private fun ActivityMetric(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )

        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// Information needed to display a daily check-in rating.
private data class CheckInMetricData(
    val label: String,
    val value: Double?,
    val icon: ImageVector,
    val color: Color
)

@Composable
private fun DailyCheckInSection(
    summary: DailySummary,
    onCheckInClick: () -> Unit
) {
    val categories = summary.selectedCategories

    // Only display ratings for enabled tracking categories.
    val metrics = buildList {
        if (TrackingCategories.MOOD in categories) {
            add(
                CheckInMetricData(
                    label = "Mood",
                    value = summary.mood,
                    icon = Icons.Default.SentimentSatisfied,
                    color = Color(0xFFC39142)
                )
            )
        }

        if (TrackingCategories.STRESS in categories) {
            add(
                CheckInMetricData(
                    label = "Stress",
                    value = summary.stressLevel,
                    icon = Icons.Default.Psychology,
                    color = Color(0xFF8070AD)
                )
            )
        }

        if (TrackingCategories.ENERGY in categories) {
            add(
                CheckInMetricData(
                    label = "Energy",
                    value = summary.energyLevel,
                    icon = Icons.Default.Bolt,
                    color = Color(0xFF527E70)
                )
            )
        }
    }

    // Hide the section if all check-in categories are disabled.
    if (metrics.isEmpty()) return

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
                text = "Daily Check-In",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedButton(onClick = onCheckInClick) {
                Text("Log check-in")
            }
        }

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
                    text = "Daily Average",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    metrics.forEach { metric ->
                        CheckInMetric(
                            metric = metric,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Show a single empty state when no ratings exist.
                if (metrics.all { it.value == null }) {
                    Text(
                        text = "No ratings recorded for selected categories",
                        modifier = Modifier.align(
                            Alignment.CenterHorizontally
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// Displays an individual check-in rating and its icon.
@Composable
private fun CheckInMetric(
    metric: CheckInMetricData,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]

    val formatter = NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = 1
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(
                    color = metric.color.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(50)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = metric.icon,
                contentDescription = null,
                tint = metric.color,
                modifier = Modifier.size(26.dp)
            )
        }

        Row(
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = metric.value?.let { formatter.format(it) } ?: "—",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )

            // Only display the rating scale when a value exists.
            if (metric.value != null) {
                Text(
                    text = "/10",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = metric.label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ErrorCard(
    message: String,
    onRetry: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Couldn't load your dashboard.",
                style = MaterialTheme.typography.titleMedium
            )

            Text(message)

            Spacer(
                modifier = Modifier.height(8.dp)
            )

            Button(
                onClick = onRetry
            ) {
                Text("Retry")
            }
        }
    }
}
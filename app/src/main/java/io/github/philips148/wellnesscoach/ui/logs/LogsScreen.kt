package io.github.philips148.wellnesscoach.ui.logs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.SentimentSatisfied
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// Information needed to display a tracker shortcut.
private data class LogItemData(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val color: Color,
    val onClick: () -> Unit
)

@Composable
fun LogsScreen(
    onMealsClick: () -> Unit,
    onHydrationClick: () -> Unit,
    onWorkoutsClick: () -> Unit,
    onSleepClick: () -> Unit,
    onCheckInClick: () -> Unit,
    onStepsClick: () -> Unit
) {
    // Group related trackers into sections.
    val nutrition = listOf(
        LogItemData(
            title = "Meals",
            description = "Food and calorie records",
            icon = Icons.Default.Restaurant,
            color = Color(0xFFC97D42),
            onClick = onMealsClick
        ),
        LogItemData(
            title = "Hydration",
            description = "Water intake records",
            icon = Icons.Default.WaterDrop,
            color = Color(0xFF4E83C5),
            onClick = onHydrationClick
        )
    )

    val physicalActivity = listOf(
        LogItemData(
            title = "Workouts",
            description = "Strength, walking and running",
            icon = Icons.Default.FitnessCenter,
            color = Color(0xFF8070AD),
            onClick = onWorkoutsClick
        ),
        LogItemData(
            title = "Steps",
            description = "Daily step tracking",
            icon = Icons.AutoMirrored.Filled.DirectionsWalk,
            color = Color(0xFF527E70),
            onClick = onStepsClick
        )
    )

    val recovery = listOf(
        LogItemData(
            title = "Sleep",
            description = "Sleep duration and records",
            icon = Icons.Default.Bedtime,
            color = Color(0xFF8070AD),
            onClick = onSleepClick
        ),
        LogItemData(
            title = "Daily Check-In",
            description = "Mood, stress and energy",
            icon = Icons.Default.SentimentSatisfied,
            color = Color(0xFFC39142),
            onClick = onCheckInClick
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            LogsHeader()
        }

        item {
            LogSection(
                title = "Nutrition",
                trackers = nutrition
            )
        }

        item {
            LogSection(
                title = "Physical Activity",
                trackers = physicalActivity
            )
        }

        item {
            LogSection(
                title = "Recovery & Wellbeing",
                trackers = recovery
            )
        }
    }
}

// Matches the navy header used on the dashboard.
@Composable
private fun LogsHeader() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        Text(
            text = "Logs",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimary
        )
    }
}

// Displays a group of related trackers inside an outlined card.
@Composable
private fun LogSection(
    title: String,
    trackers: List<LogItemData>
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )

        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            trackers.forEachIndexed { index, tracker ->
                LogRow(tracker = tracker)

                // Separate rows without adding a divider at the bottom.
                if (index < trackers.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }
}

// Opens the corresponding tracker when the row is selected.
@Composable
private fun LogRow(
    tracker: LogItemData
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = tracker.onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(
                    color = tracker.color.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = tracker.icon,
                contentDescription = null,
                tint = tracker.color,
                modifier = Modifier.size(26.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = tracker.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = tracker.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
    }
}
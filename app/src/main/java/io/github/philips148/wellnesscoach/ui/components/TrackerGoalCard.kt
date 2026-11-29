package io.github.philips148.wellnesscoach.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import java.text.NumberFormat

// Shared daily summary for trackers with a numerical goal.
@Composable
fun TrackerGoalCard(
    title: String,
    total: Double?,
    goal: Double?,
    unit: String,
    icon: ImageVector,
    color: Color,
    recordLabel: String? = null,
    isLoading: Boolean = false,
    formatAmount: ((Double) -> String)? = null
) {
    val locale = LocalConfiguration.current.locales[0]

    val formatter = NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = 1
    }

    val percentFormatter = NumberFormat.getPercentInstance(locale)

    // Allow trackers to provide their own measurement format.
    fun amountWithUnit(value: Double): String {
        return formatAmount?.invoke(value)
            ?: "${formatter.format(value)} $unit"
    }

    // Calculate progress only when both values are available.
    val validGoal = goal?.takeIf { it > 0 }

    val ratio = if (validGoal != null && total != null) {
        total / validGoal
    } else {
        null
    }

    // Indicators stop at 100%, but the percentage can exceed it.
    val progress = (ratio ?: 0.0)
        .toFloat()
        .coerceIn(0f, 1f)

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
                modifier = Modifier.fillMaxWidth(),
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

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = if (isLoading || total == null) {
                            "—"
                        } else {
                            formatAmount?.invoke(total)
                                ?: formatter.format(total)
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (validGoal != null || formatAmount == null) {
                        Text(
                            text = if (validGoal != null) {
                                "/ ${amountWithUnit(validGoal)}"
                            } else {
                                unit
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(32.dp),
                        strokeWidth = 3.dp,
                        color = color
                    )
                } else if (ratio != null) {
                    GoalProgressRing(
                        progress = progress,
                        percentage = percentFormatter.format(ratio),
                        color = color
                    )
                }
            }

            if (ratio != null && !isLoading) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = color,
                    trackColor = color.copy(alpha = 0.12f)
                )
            }

            if (!isLoading) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            total == null ->
                                "Count unavailable"

                            validGoal == null ->
                                "Goal unavailable"

                            total < validGoal ->
                                "${amountWithUnit(validGoal - total)} remaining"

                            total > validGoal ->
                                "${amountWithUnit(total - validGoal)} above goal"

                            else ->
                                "Daily goal reached"
                        },
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    recordLabel?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// Displays the progress ring and actual completion percentage.
@Composable
private fun GoalProgressRing(
    progress: Float,
    percentage: String,
    color: Color
) {
    Box(
        modifier = Modifier.size(68.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            progress = { progress },
            modifier = Modifier.size(68.dp),
            color = color,
            trackColor = color.copy(alpha = 0.12f),
            strokeWidth = 5.dp
        )

        Text(
            text = percentage,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}
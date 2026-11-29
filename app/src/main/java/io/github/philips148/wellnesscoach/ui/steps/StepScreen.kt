package io.github.philips148.wellnesscoach.ui.steps

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.google.android.gms.common.GoogleApiAvailability
import io.github.philips148.wellnesscoach.data.model.StepTotal
import io.github.philips148.wellnesscoach.ui.components.TrackerGoalCard
import io.github.philips148.wellnesscoach.ui.components.TrackerHeader
import io.github.philips148.wellnesscoach.ui.components.trackerHistorySection
import io.github.philips148.wellnesscoach.ui.theme.HealthAndWellnessCoachTheme
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date
import java.util.Locale

private val StepColor = Color(0xFF527E70)

@Composable
fun StepScreen(
    uiState: StepUiState,
    onRefreshClick: () -> Unit,
    onRetrySaveClick: () -> Unit,
    onEnableStepsClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onFixPlayServicesClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val busy = uiState.isLoading || uiState.isRefreshing

    // Collapse the history when the current date changes.
    var historyExpanded by remember(uiState.date) {
        mutableStateOf(false)
    }

    // Offer Google's repair action only for resolvable problems.
    val canFixServices = uiState.playServicesErrorCode?.let { code ->
        GoogleApiAvailability.getInstance()
            .isUserResolvableError(code)
    } == true

    // Do not display an unavailable phone reading as zero.
    val count = if (uiState.access == StepAccess.READY) {
        uiState.steps
    } else {
        null
    }

    // Today's count is shown in the summary card.
    val earlierTotals = uiState.recentTotals
        .filterNot { it.date == uiState.date }
        .sortedByDescending { it.date }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TrackerHeader(
            title = "Steps",
            onBackClick = onBackClick
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                StepDateCard(
                    date = uiState.date
                )
            }

            item {
                TrackerGoalCard(
                    title = "Daily Steps",
                    total = count?.toDouble(),
                    goal = uiState.dailyStepGoal?.toDouble(),
                    unit = "steps",
                    icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                    color = StepColor,
                    isLoading = uiState.access == StepAccess.CHECKING ||
                            (busy && count == null)
                )
            }

            item {
                StepTrackingSection(
                    uiState = uiState,
                    canFixServices = canFixServices,
                    onRefreshClick = onRefreshClick,
                    onEnableStepsClick = onEnableStepsClick,
                    onOpenSettingsClick = onOpenSettingsClick,
                    onFixPlayServicesClick = onFixPlayServicesClick
                )
            }

            // Keep failed or unconfirmed saves visible.
            if (uiState.hasPendingSave) {
                item {
                    PendingStepSaveCard(
                        uiState = uiState,
                        onRetrySaveClick = onRetrySaveClick
                    )
                }
            }

            // Display recent saved daily totals.
            trackerHistorySection(
                title = "Step History",
                records = earlierTotals,
                expanded = historyExpanded,
                onExpandedChange = {
                    historyExpanded = it
                },
                onRefresh = onRefreshClick,
                recordKey = { it.id },
                isLoading = busy,
                refreshEnabled = !busy,
                emptyContent = {
                    StepEmptyState()
                },
                recordContent = { total ->
                    StepHistoryCard(
                        total = total
                    )
                }
            )
        }
    }
}

// Steps always use the phone's current calendar date.
@Composable
private fun StepDateCard(
    date: String
) {
    val locale = LocalConfiguration.current.locales[0]

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (date == LocalDate.now().toString()) {
                    "Today"
                } else {
                    "Date"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )

                Text(
                    text = formatStepDate(date, locale),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

// Displays tracking controls based on the phone's availability.
@Composable
private fun StepTrackingSection(
    uiState: StepUiState,
    canFixServices: Boolean,
    onRefreshClick: () -> Unit,
    onEnableStepsClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onFixPlayServicesClick: () -> Unit
) {
    val context = LocalContext.current
    val busy = uiState.isLoading || uiState.isRefreshing

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Step Tracking",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )

        StepCard {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            color = StepColor.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PhoneAndroid,
                        contentDescription = null,
                        tint = StepColor,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Phone-Based Tracking",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium
                    )

                    Text(
                        text = when (uiState.access) {
                            StepAccess.CHECKING -> "Checking availability"
                            StepAccess.READY -> "Enabled"
                            StepAccess.PERMISSION_REQUIRED -> "Permission required"
                            StepAccess.PERMISSION_DENIED -> "Permission denied"
                            StepAccess.UNAVAILABLE -> "Unavailable"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (uiState.access == StepAccess.READY) {
                            StepColor
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            when (uiState.access) {
                StepAccess.CHECKING -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 3.dp,
                            color = StepColor
                        )

                        Text(
                            text = "Checking step tracking...",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                StepAccess.PERMISSION_REQUIRED -> {
                    Text(
                        text = "Allow physical activity access to record " +
                                "steps on this phone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = onEnableStepsClick,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Enable steps")
                    }
                }

                StepAccess.PERMISSION_DENIED -> {
                    Text(
                        text = "Step tracking is off. Allow physical " +
                                "activity access in this app's settings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = onOpenSettingsClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open settings")
                    }
                }

                StepAccess.UNAVAILABLE -> {
                    Text(
                        text = uiState.errorMessage
                            ?: "Phone-based step tracking is unavailable.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "Other wellness logs are still available.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (canFixServices) {
                        Button(
                            onClick = onFixPlayServicesClick,
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Fix Google Play services")
                        }
                    }
                }

                StepAccess.READY -> {
                    Text(
                        text = "Steps are collected from your phone. " +
                                "Earlier steps may not be included when " +
                                "activity access is first enabled.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Use the phone's preferred time format.
                    uiState.lastUpdatedAt?.let { timestamp ->
                        val time = DateFormat.getTimeFormat(context)
                            .format(Date(timestamp))

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Last refreshed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Text(
                                text = time,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    Button(
                        onClick = onRefreshClick,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(20.dp)
                        )

                        Text(
                            text = if (busy) {
                                "Refreshing..."
                            } else {
                                "Refresh steps"
                            }
                        )
                    }
                }
            }

            // Unavailability errors are already displayed above.
            if (uiState.access != StepAccess.UNAVAILABLE) {
                uiState.errorMessage?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            // Allow saved totals and availability to be checked again.
            if (uiState.access != StepAccess.READY) {
                OutlinedButton(
                    onClick = onRefreshClick,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (busy) {
                            "Loading..."
                        } else {
                            "Refresh / Retry"
                        }
                    )
                }
            }
        }
    }
}

// Allows the existing phone reading to be saved again after a failure.
@Composable
private fun PendingStepSaveCard(
    uiState: StepUiState,
    onRetrySaveClick: () -> Unit
) {
    val busy = uiState.isLoading || uiState.isRefreshing

    StepCard {
        Text(
            text = "Pending Save",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        Text(
            text = uiState.saveErrorMessage
                ?: "Waiting for the step total to be saved.",
            style = MaterialTheme.typography.bodyMedium,
            color = if (uiState.saveErrorMessage != null) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )

        OutlinedButton(
            onClick = onRetrySaveClick,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (busy) {
                    "Saving..."
                } else {
                    "Retry save"
                }
            )
        }
    }
}

// Displays the saved step total for an earlier day.
@Composable
private fun StepHistoryCard(
    total: StepTotal
) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = NumberFormat.getIntegerInstance(locale)

    StepCard {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepIcon(
                modifier = Modifier.size(44.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (
                        total.date == LocalDate.now()
                            .minusDays(1).toString()
                    ) {
                        "Yesterday"
                    } else {
                        formatStepDate(total.date, locale)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )

                Text(
                    text = "${formatter.format(total.steps)} steps",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Displays an empty state when no earlier totals have been saved.
@Composable
private fun StepEmptyState() {
    StepCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StepIcon(
                modifier = Modifier.size(44.dp)
            )

            Text(
                text = "No earlier step totals saved",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Uses the same outlined card style as the other trackers.
@Composable
private fun StepCard(
    content: @Composable ColumnScope.() -> Unit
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

// Uses the activity accent color established by the dashboard.
@Composable
private fun StepIcon(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.background(
            color = StepColor.copy(alpha = 0.12f),
            shape = RoundedCornerShape(12.dp)
        ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
            contentDescription = null,
            tint = StepColor,
            modifier = Modifier.size(26.dp)
        )
    }
}

// Display dates using the device's language conventions.
private fun formatStepDate(
    value: String,
    locale: Locale
): String {
    return LocalDate.parse(value).format(
        DateTimeFormatter
            .ofLocalizedDate(FormatStyle.MEDIUM)
            .withLocale(locale)
    )
}

// Sample values for Android Studio's preview.
@Preview(showBackground = true, widthDp = 360, heightDp = 1000)
@Composable
private fun StepScreenPreview() {
    val today = LocalDate.now()

    HealthAndWellnessCoachTheme {
        StepScreen(
            uiState = StepUiState(
                date = today.toString(),
                steps = 6200,
                dailyStepGoal = 10000,
                access = StepAccess.READY,
                lastUpdatedAt = System.currentTimeMillis(),
                recentTotals = listOf(
                    StepTotal(
                        id = today.minusDays(1).toString(),
                        date = today.minusDays(1).toString(),
                        steps = 5980
                    )
                )
            ),
            onRefreshClick = {},
            onRetrySaveClick = {},
            onEnableStepsClick = {},
            onOpenSettingsClick = {},
            onFixPlayServicesClick = {},
            onBackClick = {}
        )
    }
}
package io.github.philips148.wellnesscoach.ui.checkins

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.philips148.wellnesscoach.data.model.CheckInEntry
import io.github.philips148.wellnesscoach.data.model.TrackingCategories
import io.github.philips148.wellnesscoach.ui.components.TrackerDateSelector
import io.github.philips148.wellnesscoach.ui.components.TrackerHeader
import io.github.philips148.wellnesscoach.ui.components.TrackerRecordActions
import io.github.philips148.wellnesscoach.ui.components.trackerHistorySection
import io.github.philips148.wellnesscoach.ui.theme.HealthAndWellnessCoachTheme
import java.text.DateFormat
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Date

private val MoodColor = Color(0xFFC39142)
private val StressColor = Color(0xFF8070AD)
private val EnergyColor = Color(0xFF527E70)

@Composable
fun CheckInScreen(
    uiState: CheckInUiState,
    onDateChange: (String) -> Unit,
    onStressChange: (String) -> Unit,
    onMoodChange: (String) -> Unit,
    onEnergyChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onSave: () -> Unit,
    onEdit: (CheckInEntry) -> Unit,
    onCancelEdit: () -> Unit,
    onDelete: (CheckInEntry) -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val isEditing = uiState.editing != null

    // Show daily averages only for enabled tracking categories.
    val showDailyAverage = uiState.preferencesLoaded &&
            uiState.selectedCategories.isNotEmpty()

    val formIndex = if (showDailyAverage) 2 else 1

    // Reset expanded history when switching dates.
    var historyExpanded by remember(uiState.selectedDate) {
        mutableStateOf(false)
    }

    BackHandler(enabled = uiState.isSaving) { }

    // Return to the form when editing or displaying an error.
    LaunchedEffect(uiState.editing?.id) {
        if (isEditing) {
            listState.animateScrollToItem(formIndex)
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        if (uiState.errorMessage != null) {
            listState.animateScrollToItem(formIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TrackerHeader(
            title = "Daily Check-In",
            onBackClick = onBack,
            enabled = !uiState.isSaving
        )

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                TrackerDateSelector(
                    selectedDate = uiState.selectedDate,
                    onDateChange = onDateChange,
                    enabled = !uiState.busy && !isEditing
                )
            }

            if (showDailyAverage) {
                item {
                    CheckInSummaryCard(uiState)
                }
            }

            item {
                CheckInEntryForm(
                    uiState = uiState,
                    onMoodChange = onMoodChange,
                    onStressChange = onStressChange,
                    onEnergyChange = onEnergyChange,
                    onSave = onSave,
                    onCancelEdit = onCancelEdit,
                    onRefresh = onRefresh
                )
            }

            if (uiState.historyError != null) {
                item {
                    Text(
                        text = "Check-In History",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                item {
                    CheckInRetryCard(
                        message = uiState.historyError,
                        enabled = !uiState.busy,
                        onRetry = onRefresh
                    )
                }
            } else {
                trackerHistorySection(
                    title = "Check-In History",
                    records = if (uiState.historyAvailable) {
                        uiState.entries
                    } else {
                        emptyList()
                    },
                    expanded = historyExpanded,
                    onExpandedChange = {
                        historyExpanded = it
                    },
                    onRefresh = onRefresh,
                    recordKey = { it.id },
                    isLoading = uiState.busy,
                    refreshEnabled = !uiState.busy && !isEditing,
                    emptyContent = {
                        CheckInEmptyState()
                    },
                    recordContent = { entry ->
                        CheckInHistoryCard(
                            entry = entry,
                            enabled = !uiState.busy && !isEditing,
                            canEdit = uiState.preferencesLoaded,
                            onEditClick = {
                                onEdit(entry)
                            },
                            onDeleteClick = {
                                onDelete(entry)
                            }
                        )
                    }
                )
            }
        }
    }

    // Confirm before permanently deleting a check-in.
    uiState.pendingDelete?.let {
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = {
                Text("Delete Check-In")
            },
            text = {
                Text(
                    "Remove this check-in from your history? " +
                            "This action cannot be undone."
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmDelete,
                    enabled = !uiState.busy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissDelete
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

// Displays the average of each recorded category.
@Composable
private fun CheckInSummaryCard(
    uiState: CheckInUiState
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily Average",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                if (uiState.historyAvailable) {
                    Text(
                        text = if (uiState.entries.size == 1) {
                            "1 check-in"
                        } else {
                            "${uiState.entries.size} check-ins"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(32.dp),
                        strokeWidth = 3.dp
                    )
                }
            } else if (!uiState.historyAvailable) {
                Text(
                    text = "Daily averages unavailable.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (TrackingCategories.MOOD in uiState.selectedCategories) {
                        CheckInAverageTile(
                            title = "Mood",
                            average = uiState.averageMood,
                            icon = Icons.Default.Mood,
                            color = MoodColor,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (TrackingCategories.STRESS in uiState.selectedCategories) {
                        CheckInAverageTile(
                            title = "Stress",
                            average = uiState.averageStress,
                            icon = Icons.Default.Psychology,
                            color = StressColor,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (TrackingCategories.ENERGY in uiState.selectedCategories) {
                        CheckInAverageTile(
                            title = "Energy",
                            average = uiState.averageEnergy,
                            icon = Icons.Default.Bolt,
                            color = EnergyColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

// Individual rating tile within the daily summary.
@Composable
private fun CheckInAverageTile(
    title: String,
    average: Double?,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]

    val formatter = NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = 1
    }

    Column(
        modifier = modifier
            .background(
                color = color.copy(alpha = 0.10f),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(
                horizontal = 4.dp,
                vertical = 12.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(28.dp)
        )

        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = average?.let {
                    formatter.format(it)
                } ?: "—",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )

            if (average != null) {
                Text(
                    text = "/ 10",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }
    }
}

// Form containing the user's enabled check-in categories.
@Composable
private fun CheckInEntryForm(
    uiState: CheckInUiState,
    onMoodChange: (String) -> Unit,
    onStressChange: (String) -> Unit,
    onEnergyChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancelEdit: () -> Unit,
    onRefresh: () -> Unit
) {
    val isEditing = uiState.editing != null
    val enabled = !uiState.busy && uiState.preferencesLoaded

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isEditing) {
                "Edit Check-In"
            } else {
                "Log Check-In"
            },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )

        if (uiState.preferenceError != null) {
            CheckInRetryCard(
                message = uiState.preferenceError,
                enabled = !uiState.busy,
                onRetry = onRefresh
            )
        } else if (!uiState.preferencesLoaded) {
            Text(
                text = "Loading tracking preferences...",
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            if (uiState.selectedCategories.isEmpty()) {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = "Enable Mood, Stress, or Energy in your " +
                                "tracking preferences to record new check-ins.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                Text(
                    text = "Choose at least one rating.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            CheckInRatingCategory(
                title = "Mood",
                lowLabel = "Very low",
                highLabel = "Very good",
                icon = Icons.Default.Mood,
                color = MoodColor,
                value = uiState.form.mood,
                onChange = onMoodChange,
                enabled = enabled,
                categoryEnabled =
                    TrackingCategories.MOOD in uiState.selectedCategories,
                previous = uiState.editing?.mood
            )

            CheckInRatingCategory(
                title = "Stress",
                lowLabel = "Very low",
                highLabel = "Very high",
                icon = Icons.Default.Psychology,
                color = StressColor,
                value = uiState.form.stress,
                onChange = onStressChange,
                enabled = enabled,
                categoryEnabled =
                    TrackingCategories.STRESS in uiState.selectedCategories,
                previous = uiState.editing?.stressLevel
            )

            CheckInRatingCategory(
                title = "Energy",
                lowLabel = "Very low",
                highLabel = "Very high",
                icon = Icons.Default.Bolt,
                color = EnergyColor,
                value = uiState.form.energy,
                onChange = onEnergyChange,
                enabled = enabled,
                categoryEnabled =
                    TrackingCategories.ENERGY in uiState.selectedCategories,
                previous = uiState.editing?.energyLevel
            )
        }

        uiState.errorMessage?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        uiState.successMessage?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (uiState.isSaving) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 3.dp
                )

                Text(
                    text = "Saving changes. If offline, reconnect to finish.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (uiState.preferencesLoaded) {
            Button(
                onClick = onSave,
                enabled = enabled &&
                        (uiState.selectedCategories.isNotEmpty() || isEditing),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = if (isEditing) {
                        Icons.Default.Edit
                    } else {
                        Icons.Default.Add
                    },
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(20.dp)
                )

                Text(
                    text = when {
                        uiState.isSaving -> "Saving..."
                        isEditing -> "Save changes"
                        else -> "Add check-in"
                    }
                )
            }
        }

        if (isEditing) {
            OutlinedButton(
                onClick = onCancelEdit,
                enabled = !uiState.busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cancel edit")
            }
        }
    }
}

// Keep existing ratings when their category has been disabled.
@Composable
private fun CheckInRatingCategory(
    title: String,
    lowLabel: String,
    highLabel: String,
    icon: ImageVector,
    color: Color,
    value: String,
    onChange: (String) -> Unit,
    enabled: Boolean,
    categoryEnabled: Boolean,
    previous: Int?
) {
    if (categoryEnabled) {
        CheckInRatingCard(
            title = title,
            lowLabel = lowLabel,
            highLabel = highLabel,
            icon = icon,
            color = color,
            value = value,
            onChange = onChange,
            enabled = enabled
        )
    } else if (previous != null) {
        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CheckInRatingRow(
                    title = title,
                    icon = icon,
                    color = color,
                    rating = previous
                )

                Text(
                    text = "Category disabled. Existing rating is kept.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Select a rating without opening the keyboard.
@Composable
private fun CheckInRatingCard(
    title: String,
    lowLabel: String,
    highLabel: String,
    icon: ImageVector,
    color: Color,
    value: String,
    onChange: (String) -> Unit,
    enabled: Boolean
) {
    val selectedRating = value.toIntOrNull()

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CheckInIcon(
                    icon = icon,
                    color = color,
                    modifier = Modifier.size(44.dp)
                )

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = selectedRating?.let {
                        "$it / 10"
                    } ?: "Not selected",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Two rows keep all ten rating buttons easy to tap.
            for (start in listOf(1, 6)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (rating in start until start + 5) {
                        CheckInRatingButton(
                            rating = rating,
                            isSelected = rating == selectedRating,
                            enabled = enabled,
                            onClick = {
                                onChange(rating.toString())
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "1 — $lowLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "10 — $highLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            TextButton(
                onClick = {
                    onChange("")
                },
                enabled = enabled && selectedRating != null,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Clear rating")
            }
        }
    }
}

@Composable
private fun CheckInRatingButton(
    rating: Int,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(48.dp)
            .semantics {
                selected = isSelected
            },
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(0.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) {
                colors.primary
            } else {
                colors.outlineVariant
            }
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (isSelected) {
                colors.primary
            } else {
                colors.surface
            },
            contentColor = if (isSelected) {
                colors.onPrimary
            } else {
                colors.onSurface
            },
            disabledContainerColor = if (isSelected) {
                colors.primary.copy(alpha = 0.38f)
            } else {
                colors.surface
            }
        )
    ) {
        Text(
            text = rating.toString(),
            fontWeight = if (isSelected) {
                FontWeight.SemiBold
            } else {
                FontWeight.Normal
            }
        )
    }
}

// Displays an individual saved check-in.
@Composable
private fun CheckInHistoryCard(
    entry: CheckInEntry,
    enabled: Boolean,
    canEdit: Boolean,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]

    val savedTime = if (entry.createdAt > 0L) {
        DateFormat.getDateTimeInstance(
            DateFormat.SHORT,
            DateFormat.SHORT,
            locale
        ).format(Date(entry.createdAt))
    } else {
        null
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
            savedTime?.let {
                Text(
                    text = "Saved $it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            CheckInRatingRow(
                title = "Mood",
                icon = Icons.Default.Mood,
                color = MoodColor,
                rating = entry.mood
            )

            CheckInRatingRow(
                title = "Stress",
                icon = Icons.Default.Psychology,
                color = StressColor,
                rating = entry.stressLevel
            )

            CheckInRatingRow(
                title = "Energy",
                icon = Icons.Default.Bolt,
                color = EnergyColor,
                rating = entry.energyLevel
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant
            )

            if (canEdit) {
                TrackerRecordActions(
                    onEditClick = onEditClick,
                    onDeleteClick = onDeleteClick,
                    enabled = enabled
                )
            } else {
                // Deletion remains available if preferences fail to load.
                OutlinedButton(
                    onClick = onDeleteClick,
                    enabled = enabled,
                    modifier = Modifier.align(Alignment.End),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(18.dp)
                    )

                    Text("Delete")
                }
            }
        }
    }
}

// Display a saved rating or indicate that it was not recorded.
@Composable
private fun CheckInRatingRow(
    title: String,
    icon: ImageVector,
    color: Color,
    rating: Int?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CheckInIcon(
            icon = icon,
            color = color,
            modifier = Modifier.size(36.dp)
        )

        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )

        Text(
            text = rating?.let {
                "$it / 10"
            } ?: "Not recorded",
            style = MaterialTheme.typography.bodyMedium,
            color = if (rating == null) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            fontWeight = if (rating != null) {
                FontWeight.Medium
            } else {
                FontWeight.Normal
            }
        )
    }
}

@Composable
private fun CheckInIcon(
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.background(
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
}

@Composable
private fun CheckInEmptyState() {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CheckInIcon(
                icon = Icons.Default.Mood,
                color = MoodColor,
                modifier = Modifier.size(44.dp)
            )

            Text(
                text = "No check-ins recorded",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Reusable retry card for preference and history loading errors.
@Composable
private fun CheckInRetryCard(
    message: String,
    enabled: Boolean,
    onRetry: () -> Unit
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )

            OutlinedButton(
                onClick = onRetry,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Retry")
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 1200)
@Composable
private fun CheckInScreenPreview() {
    val today = LocalDate.now().toString()

    HealthAndWellnessCoachTheme {
        CheckInScreen(
            uiState = CheckInUiState(
                form = CheckInForm(
                    date = today,
                    mood = "8",
                    stress = "3",
                    energy = "7"
                ),
                preferencesLoaded = true,
                selectedCategories = setOf(
                    TrackingCategories.MOOD,
                    TrackingCategories.STRESS,
                    TrackingCategories.ENERGY
                ),
                historyAvailable = true,
                entries = listOf(
                    CheckInEntry(
                        id = "1",
                        date = today,
                        mood = 8,
                        stressLevel = 3,
                        energyLevel = 7,
                        createdAt = System.currentTimeMillis()
                    )
                )
            ),
            onDateChange = {},
            onMoodChange = {},
            onStressChange = {},
            onEnergyChange = {},
            onRefresh = {},
            onSave = {},
            onEdit = {},
            onCancelEdit = {},
            onDelete = {},
            onDismissDelete = {},
            onConfirmDelete = {},
            onBack = {}
        )
    }
}
package io.github.philips148.wellnesscoach.ui.sleep

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.philips148.wellnesscoach.data.model.SleepEntry
import io.github.philips148.wellnesscoach.ui.components.TrackerDateSelector
import io.github.philips148.wellnesscoach.ui.components.TrackerGoalCard
import io.github.philips148.wellnesscoach.ui.components.TrackerHeader
import io.github.philips148.wellnesscoach.ui.components.TrackerRecordActions
import io.github.philips148.wellnesscoach.ui.components.trackerHistorySection
import io.github.philips148.wellnesscoach.ui.theme.HealthAndWellnessCoachTheme
import io.github.philips148.wellnesscoach.util.SleepValidator
import java.time.LocalDate
import kotlin.math.roundToLong

private val SleepColor = Color(0xFF8070AD)

@Composable
fun SleepScreen(
    uiState: SleepUiState,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onDateChange: (String) -> Unit = {},
    onHoursChange: (String) -> Unit = {},
    onMinutesChange: (String) -> Unit = {},
    onSave: () -> Unit = {},
    onCancelEdit: () -> Unit = {},
    onEdit: (SleepEntry) -> Unit = {},
    onDelete: (SleepEntry) -> Unit = {},
    onRetry: () -> Unit = {}
) {
    val listState = rememberLazyListState()
    val isEditing = uiState.editingEntry != null

    // Collapse the history when the selected date changes.
    var historyExpanded by remember(uiState.dateText) {
        mutableStateOf(false)
    }

    // Store the entry awaiting delete confirmation.
    var pendingDelete by remember(uiState.dateText) {
        mutableStateOf<SleepEntry?>(null)
    }

    // Prevent navigation while saving changes.
    BackHandler(enabled = uiState.isSaving) { }

    // Return to the form when editing an entry.
    LaunchedEffect(uiState.editingEntry?.id) {
        if (isEditing) {
            listState.animateScrollToItem(2)
        }
    }

    // Bring validation and operation errors into view.
    LaunchedEffect(uiState.formError) {
        if (uiState.formError != null) {
            listState.animateScrollToItem(2)
        }
    }

    // Round accumulated sleep to whole minutes.
    val totalHours = (uiState.totalHours * 60)
        .roundToLong() / 60.0

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        TrackerHeader(
            title = "Sleep",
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
                    selectedDate = uiState.dateText,
                    onDateChange = onDateChange,
                    enabled = !uiState.busy && !isEditing
                )
            }

            item {
                TrackerGoalCard(
                    title = "Daily Sleep",
                    total = if (uiState.loadError == null) {
                        totalHours
                    } else {
                        null
                    },
                    goal = uiState.sleepGoalHours,
                    unit = "h",
                    icon = Icons.Default.Bedtime,
                    color = SleepColor,
                    recordLabel = if (uiState.loadError != null) {
                        null
                    } else if (uiState.entries.size == 1) {
                        "1 entry"
                    } else {
                        "${uiState.entries.size} entries"
                    },
                    isLoading = uiState.isLoading,
                    formatAmount = ::formatDuration
                )
            }

            item {
                SleepEntryForm(
                    uiState = uiState,
                    onHoursChange = onHoursChange,
                    onMinutesChange = onMinutesChange,
                    onSave = onSave,
                    onCancelEdit = onCancelEdit
                )
            }

            if (uiState.loadError != null) {
                item {
                    SleepLoadErrorCard(
                        message = uiState.loadError,
                        onRetry = onRetry,
                        enabled = !uiState.busy
                    )
                }
            } else {
                trackerHistorySection(
                    title = "Sleep History",
                    records = if (uiState.isLoading) {
                        emptyList()
                    } else {
                        uiState.entries
                    },
                    expanded = historyExpanded,
                    onExpandedChange = {
                        historyExpanded = it
                    },
                    onRefresh = onRetry,
                    recordKey = { it.id },
                    isLoading = uiState.busy,
                    refreshEnabled = !isEditing,
                    emptyContent = {
                        SleepEmptyState()
                    },
                    recordContent = { entry ->
                        SleepHistoryCard(
                            entry = entry,
                            enabled = !uiState.busy && !isEditing,
                            onEditClick = {
                                onEdit(entry)
                            },
                            onDeleteClick = {
                                pendingDelete = entry
                            }
                        )
                    }
                )
            }
        }
    }

    // Confirm deletion before removing a sleep entry.
    pendingDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = {
                pendingDelete = null
            },
            title = {
                Text("Delete Sleep Entry")
            },
            text = {
                Text(
                    "Remove ${formatDuration(entry.hoursSlept)} " +
                            "from your sleep history? " +
                            "This action cannot be undone."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDelete = null
                        onDelete(entry)
                    },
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
                    onClick = {
                        pendingDelete = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

// Form for adding and editing sleep duration.
@Composable
private fun SleepEntryForm(
    uiState: SleepUiState,
    onHoursChange: (String) -> Unit,
    onMinutesChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancelEdit: () -> Unit
) {
    val isEditing = uiState.editingEntry != null

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isEditing) {
                "Edit Sleep Entry"
            } else {
                "Log Sleep"
            },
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
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Sleep Duration",
                    style = MaterialTheme.typography.titleSmall
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SleepField(
                        label = "Hours",
                        unit = "h",
                        value = uiState.hoursText,
                        onValueChange = onHoursChange,
                        enabled = !uiState.busy,
                        modifier = Modifier.weight(1f)
                    )

                    SleepField(
                        label = "Minutes",
                        unit = "min",
                        value = uiState.minutesText,
                        onValueChange = onMinutesChange,
                        enabled = !uiState.busy,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Log sleep on the day you woke up.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                uiState.formError?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (uiState.isSaving) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 3.dp,
                            color = SleepColor
                        )

                        Text(
                            text = "Saving changes. If offline, reconnect to finish.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Button(
                    onClick = onSave,
                    enabled = !uiState.busy,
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
                            else -> "Add sleep"
                        }
                    )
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
    }
}

// Outlined input field for hours or minutes.
@Composable
private fun SleepField(
    label: String,
    unit: String,
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = {
            Text(label)
        },
        suffix = {
            Text(unit)
        },
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    )
}

// Displays an individual sleep entry.
@Composable
private fun SleepHistoryCard(
    entry: SleepEntry,
    enabled: Boolean,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SleepIcon(
                    modifier = Modifier.size(44.dp)
                )

                Text(
                    text = formatDuration(entry.hoursSlept),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
            }

            TrackerRecordActions(
                onEditClick = onEditClick,
                onDeleteClick = onDeleteClick,
                enabled = enabled
            )
        }
    }
}

// Displays an empty history for the selected day.
@Composable
private fun SleepEmptyState() {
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
            SleepIcon(
                modifier = Modifier.size(44.dp)
            )

            Text(
                text = "No sleep logged",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Display a retry option when sleep history cannot be loaded.
@Composable
private fun SleepLoadErrorCard(
    message: String,
    onRetry: () -> Unit,
    enabled: Boolean
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Sleep History",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )

        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SleepIcon(
                    modifier = Modifier.size(44.dp)
                )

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
}

// Uses the sleep accent color established by the dashboard.
@Composable
private fun SleepIcon(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.background(
            color = SleepColor.copy(alpha = 0.12f),
            shape = RoundedCornerShape(12.dp)
        ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Bedtime,
            contentDescription = null,
            tint = SleepColor,
            modifier = Modifier.size(26.dp)
        )
    }
}

// Convert decimal hours into readable hours and minutes.
private fun formatDuration(hoursSlept: Double): String {
    val (hours, minutes) = SleepValidator.splitHours(hoursSlept)

    return when {
        hours == 0 && minutes == 0 && hoursSlept > 0 ->
            "less than 1 min"

        hours == 0 -> "$minutes min"

        minutes == 0 -> "$hours h"

        else -> "$hours h $minutes min"
    }
}

// Sample values for Android Studio's preview.
@Preview(showBackground = true, widthDp = 360, heightDp = 1000)
@Composable
private fun SleepScreenPreview() {
    val today = LocalDate.now().toString()

    HealthAndWellnessCoachTheme {
        SleepScreen(
            uiState = SleepUiState(
                isLoading = false,
                dateText = today,
                sleepGoalHours = 8.0,
                entries = listOf(
                    SleepEntry(
                        id = "1",
                        date = today,
                        hoursSlept = 7.0
                    ),
                    SleepEntry(
                        id = "2",
                        date = today,
                        hoursSlept = 0.5
                    )
                )
            )
        )
    }
}
package io.github.philips148.wellnesscoach.ui.workouts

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
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.philips148.wellnesscoach.data.model.WorkoutEntry
import io.github.philips148.wellnesscoach.data.model.WorkoutSet
import io.github.philips148.wellnesscoach.ui.components.TrackerDateSelector
import io.github.philips148.wellnesscoach.ui.components.TrackerHeader
import io.github.philips148.wellnesscoach.ui.components.TrackerRecordActions
import io.github.philips148.wellnesscoach.ui.components.trackerHistorySection
import io.github.philips148.wellnesscoach.ui.theme.HealthAndWellnessCoachTheme
import java.text.NumberFormat
import java.time.LocalDate

private val StrengthColor = Color(0xFF8070AD)
private val ActivityColor = Color(0xFF527E70)

@Composable
fun WorkoutScreen(
    uiState: WorkoutUiState,
    onDateChange: (String) -> Unit,
    onTypeChange: (String) -> Unit,
    onNameChange: (String) -> Unit,
    onDistanceChange: (String) -> Unit,
    onDurationChange: (String) -> Unit,
    onAddSet: () -> Unit,
    onRemoveSet: (Int) -> Unit,
    onRepsChange: (Int, String) -> Unit,
    onWeightChange: (Int, String) -> Unit,
    onRefresh: () -> Unit,
    onSave: () -> Unit,
    onEdit: (WorkoutEntry) -> Unit,
    onCancelEdit: () -> Unit,
    onDelete: (WorkoutEntry) -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onBack: () -> Unit
) {
    val listState = rememberLazyListState()
    val isEditing = uiState.editing != null

    // Collapse the history when switching dates.
    var historyExpanded by remember(uiState.selectedDate) {
        mutableStateOf(false)
    }

    // Return to the form when editing a workout.
    LaunchedEffect(uiState.editing?.id) {
        if (uiState.editing != null) {
            listState.animateScrollToItem(2)
        }
    }

    // Prevent navigation while a save is still pending.
    BackHandler(enabled = uiState.isSaving) { }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        TrackerHeader(
            title = "Workouts",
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

            item {
                if (uiState.historyAvailable) {
                    WorkoutSummaryCard(
                        entries = uiState.entries
                    )
                } else {
                    WorkoutLoadingCard(
                        uiState = uiState,
                        onRefresh = onRefresh
                    )
                }
            }

            item {
                WorkoutEntryForm(
                    uiState = uiState,
                    onTypeChange = onTypeChange,
                    onNameChange = onNameChange,
                    onDistanceChange = onDistanceChange,
                    onDurationChange = onDurationChange,
                    onAddSet = onAddSet,
                    onRemoveSet = onRemoveSet,
                    onRepsChange = onRepsChange,
                    onWeightChange = onWeightChange,
                    onSave = onSave,
                    onCancelEdit = onCancelEdit
                )
            }

            if (uiState.historyAvailable) {
                trackerHistorySection(
                    title = "Workout History",
                    records = uiState.entries,
                    expanded = historyExpanded,
                    onExpandedChange = {
                        historyExpanded = it
                    },
                    onRefresh = onRefresh,
                    recordKey = { it.id },
                    isLoading = uiState.busy,
                    refreshEnabled = !isEditing,
                    emptyContent = {
                        WorkoutEmptyState()
                    },
                    recordContent = { entry ->
                        WorkoutHistoryCard(
                            entry = entry,
                            enabled = !uiState.busy && !isEditing,
                            onEdit = {
                                onEdit(entry)
                            },
                            onDelete = {
                                onDelete(entry)
                            }
                        )
                    }
                )
            }
        }
    }

    // Confirm deletion before removing a workout.
    uiState.pendingDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = {
                Text("Delete Workout")
            },
            text = {
                Text(
                    "Delete \"${workoutTitle(entry)}\"? " +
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
                    onClick = onDismissDelete,
                    enabled = !uiState.busy
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

// Calculates separate daily statistics for each workout type.
@Composable
private fun WorkoutSummaryCard(
    entries: List<WorkoutEntry>
) {
    val strength = entries.filter {
        it.workoutType == "strength"
    }

    val walking = entries.filter {
        it.workoutType == "walk"
    }

    val running = entries.filter {
        it.workoutType == "run"
    }

    val totalSets = strength.sumOf {
        it.sets.size
    }

    val walkingDistance = walking.sumOf {
        it.distanceMiles ?: 0.0
    }

    val walkingDuration = walking.sumOf {
        it.durationMinutes?.toLong() ?: 0L
    }

    val runningDistance = running.sumOf {
        it.distanceMiles ?: 0.0
    }

    val runningDuration = running.sumOf {
        it.durationMinutes?.toLong() ?: 0L
    }

    val locale = LocalConfiguration.current.locales[0]

    val formatter = NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = 2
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
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WorkoutIcon(
                    type = "strength",
                    modifier = Modifier.size(48.dp)
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Daily Workouts",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = if (entries.size == 1) {
                            "1 workout"
                        } else {
                            "${entries.size} workouts"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            HorizontalDivider()

            WorkoutSummaryRow(
                type = "strength",
                title = "Strength",
                details = "${strength.size} " +
                        (if (strength.size == 1) "exercise" else "exercises") +
                        " · $totalSets " +
                        (if (totalSets == 1) "set" else "sets")
            )

            HorizontalDivider()

            WorkoutSummaryRow(
                type = "walk",
                title = "Walking",
                details = "${formatter.format(walkingDistance)} mi · " +
                        "${formatter.format(walkingDuration)} min"
            )

            HorizontalDivider()

            WorkoutSummaryRow(
                type = "run",
                title = "Running",
                details = "${formatter.format(runningDistance)} mi · " +
                        "${formatter.format(runningDuration)} min"
            )
        }
    }
}

// Displays the statistics for one workout category.
@Composable
private fun WorkoutSummaryRow(
    type: String,
    title: String,
    details: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WorkoutIcon(
            type = type,
            modifier = Modifier.size(40.dp)
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = details,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Displays the appropriate form for the selected workout type.
@Composable
private fun WorkoutEntryForm(
    uiState: WorkoutUiState,
    onTypeChange: (String) -> Unit,
    onNameChange: (String) -> Unit,
    onDistanceChange: (String) -> Unit,
    onDurationChange: (String) -> Unit,
    onAddSet: () -> Unit,
    onRemoveSet: (Int) -> Unit,
    onRepsChange: (Int, String) -> Unit,
    onWeightChange: (Int, String) -> Unit,
    onSave: () -> Unit,
    onCancelEdit: () -> Unit
) {
    val form = uiState.form
    val enabled = !uiState.busy
    val isEditing = uiState.editing != null

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isEditing) {
                "Edit Workout"
            } else {
                "Log Workout"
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
                    text = "Workout Type",
                    style = MaterialTheme.typography.titleSmall
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "strength" to "Strength",
                        "walk" to "Walk",
                        "run" to "Run"
                    ).forEach { (type, label) ->
                        WorkoutTypeButton(
                            type = type,
                            label = label,
                            selected = form.type == type,
                            enabled = enabled,
                            onClick = {
                                onTypeChange(type)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                WorkoutField(
                    label = if (form.type == "strength") {
                        "Exercise name"
                    } else {
                        "Activity name (optional)"
                    },
                    value = form.name,
                    onValueChange = onNameChange,
                    enabled = enabled
                )

                if (form.type == "strength") {
                    StrengthSetFields(
                        sets = form.sets,
                        enabled = enabled,
                        onAddSet = onAddSet,
                        onRemoveSet = onRemoveSet,
                        onRepsChange = onRepsChange,
                        onWeightChange = onWeightChange
                    )
                } else {
                    WorkoutField(
                        label = "Distance (mi)",
                        value = form.distanceMiles,
                        onValueChange = onDistanceChange,
                        enabled = enabled,
                        keyboardType = KeyboardType.Decimal
                    )

                    WorkoutField(
                        label = "Duration (whole minutes)",
                        value = form.durationMinutes,
                        onValueChange = onDurationChange,
                        enabled = enabled,
                        keyboardType = KeyboardType.Number
                    )
                }

                uiState.errorMessage?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                uiState.successMessage?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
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

                Button(
                    onClick = onSave,
                    enabled = enabled,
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
                            else -> "Add workout"
                        }
                    )
                }

                if (isEditing) {
                    OutlinedButton(
                        onClick = onCancelEdit,
                        enabled = enabled,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cancel edit")
                    }
                }
            }
        }
    }
}

// Selects the workout type and highlights the current selection.
@Composable
private fun WorkoutTypeButton(
    type: String,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(
            horizontal = 4.dp,
            vertical = 12.dp
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surface
            },
            contentColor = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.primary
            }
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = workoutTypeIcon(type),
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )

            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

// Displays editable repetitions and optional weight for each set.
@Composable
private fun StrengthSetFields(
    sets: List<WorkoutSetInput>,
    enabled: Boolean,
    onAddSet: () -> Unit,
    onRemoveSet: (Int) -> Unit,
    onRepsChange: (Int, String) -> Unit,
    onWeightChange: (Int, String) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Sets",
                style = MaterialTheme.typography.titleSmall
            )

            Text(
                text = if (sets.size == 1) {
                    "1 set"
                } else {
                    "${sets.size} sets"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Text(
            text = "Enter reps for each set. Weight is optional.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        sets.forEachIndexed { index, set ->
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Set ${index + 1}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )

                        IconButton(
                            onClick = {
                                onRemoveSet(index)
                            },
                            enabled = enabled
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Remove set ${index + 1}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WorkoutField(
                            label = "Reps",
                            value = set.reps,
                            onValueChange = {
                                onRepsChange(index, it)
                            },
                            enabled = enabled,
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f)
                        )

                        WorkoutField(
                            label = "Weight (lb)",
                            value = set.weightLbs,
                            onValueChange = {
                                onWeightChange(index, it)
                            },
                            enabled = enabled,
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onAddSet,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(20.dp)
            )

            Text("Add set")
        }
    }
}

// Displays a saved strength, walking, or running workout.
@Composable
private fun WorkoutHistoryCard(
    entry: WorkoutEntry,
    enabled: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]

    val formatter = NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = 2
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WorkoutIcon(
                    type = entry.workoutType,
                    modifier = Modifier.size(44.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = workoutTitle(entry),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium
                    )

                    Text(
                        text = when (entry.workoutType) {
                            "strength" -> {
                                val count = entry.sets.size
                                "Strength · $count " +
                                        if (count == 1) "set" else "sets"
                            }

                            "walk" -> "Walking"
                            "run" -> "Running"
                            else -> "Workout"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (entry.workoutType == "strength") {
                entry.sets.forEachIndexed { index, set ->
                    val weight = set.weightLbs?.let {
                        "${formatter.format(it)} lb"
                    } ?: "weight not recorded"

                    Text(
                        text = "Set ${index + 1}: " +
                                "${set.repetitions} reps · $weight",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val distance = entry.distanceMiles?.let {
                    formatter.format(it)
                } ?: "—"

                val duration = entry.durationMinutes?.let {
                    formatter.format(it)
                } ?: "—"

                Text(
                    text = "$distance mi · $duration min",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            TrackerRecordActions(
                onEditClick = onEdit,
                onDeleteClick = onDelete,
                enabled = enabled
            )
        }
    }
}

// Handles loading and failed history requests.
@Composable
private fun WorkoutLoadingCard(
    uiState: WorkoutUiState,
    onRefresh: () -> Unit
) {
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
            if (uiState.busy) {
                CircularProgressIndicator()

                Text(
                    text = if (uiState.isSaving) {
                        "Saving changes..."
                    } else {
                        "Loading workout history..."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                WorkoutIcon(
                    type = "strength",
                    modifier = Modifier.size(44.dp)
                )

                Text(
                    text = "Workout history unavailable",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )

                OutlinedButton(
                    onClick = onRefresh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Retry")
                }
            }
        }
    }
}

// Displays an empty history for the selected date.
@Composable
private fun WorkoutEmptyState() {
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
            WorkoutIcon(
                type = "strength",
                modifier = Modifier.size(44.dp)
            )

            Text(
                text = "No workouts logged",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Uses the activity colors established by the dashboard.
@Composable
private fun WorkoutIcon(
    type: String,
    modifier: Modifier = Modifier
) {
    val color = if (type == "strength") {
        StrengthColor
    } else {
        ActivityColor
    }

    Box(
        modifier = modifier.background(
            color = color.copy(alpha = 0.12f),
            shape = RoundedCornerShape(12.dp)
        ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = workoutTypeIcon(type),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(26.dp)
        )
    }
}

private fun workoutTypeIcon(type: String): ImageVector {
    return when (type) {
        "walk" -> Icons.AutoMirrored.Filled.DirectionsWalk
        "run" -> Icons.AutoMirrored.Filled.DirectionsRun
        else -> Icons.Default.FitnessCenter
    }
}

private fun workoutTitle(entry: WorkoutEntry): String =
    entry.exerciseName.ifBlank {
        when (entry.workoutType) {
            "run" -> "Run"
            "walk" -> "Walk"
            else -> "Strength"
        }
    }

// Uses consistent outlined input fields throughout the form.
@Composable
private fun WorkoutField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        label = {
            Text(label)
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType
        ),
        shape = RoundedCornerShape(12.dp)
    )
}

@Preview(showBackground = true, widthDp = 400, heightDp = 1200)
@Composable
private fun WorkoutScreenPreview() {
    val date = LocalDate.now().toString()

    HealthAndWellnessCoachTheme {
        WorkoutScreen(
            uiState = WorkoutUiState(
                historyAvailable = true,
                form = WorkoutForm(
                    date = date,
                    name = "Bench press",
                    sets = listOf(
                        WorkoutSetInput("12", "95"),
                        WorkoutSetInput("10", "115")
                    )
                ),
                entries = listOf(
                    WorkoutEntry(
                        exerciseName = "Bench press",
                        workoutType = "strength",
                        date = date,
                        sets = listOf(
                            WorkoutSet(12, 95.0),
                            WorkoutSet(10, 115.0)
                        )
                    )
                )
            ),
            onDateChange = {},
            onTypeChange = {},
            onNameChange = {},
            onDistanceChange = {},
            onDurationChange = {},
            onAddSet = {},
            onRemoveSet = {},
            onRepsChange = { _, _ -> },
            onWeightChange = { _, _ -> },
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
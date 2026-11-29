package io.github.philips148.wellnesscoach.ui.meals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.philips148.wellnesscoach.data.model.MealEntry
import io.github.philips148.wellnesscoach.ui.components.TrackerDateSelector
import io.github.philips148.wellnesscoach.ui.components.TrackerGoalCard
import io.github.philips148.wellnesscoach.ui.components.TrackerHeader
import io.github.philips148.wellnesscoach.ui.components.TrackerRecordActions
import io.github.philips148.wellnesscoach.ui.components.trackerHistorySection
import kotlinx.coroutines.launch
import java.text.NumberFormat

@Composable
fun MealTrackingScreen(
    uiState: MealTrackingUiState,
    onDateChange: (String) -> Unit,
    onMealNameChange: (String) -> Unit,
    onCaloriesChange: (String) -> Unit,
    onLoadDateClick: () -> Unit,
    onSaveClick: () -> Unit,
    onEditClick: (MealEntry) -> Unit,
    onDeleteClick: (String) -> Unit,
    onCancelEditClick: () -> Unit,
    onBackClick: () -> Unit
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val isEditing = uiState.editingMealId != null

    // Collapse the history when the selected date changes.
    var historyExpanded by remember(uiState.selectedDate) {
        mutableStateOf(false)
    }

    // Store the meal awaiting delete confirmation.
    var pendingDelete by remember {
        mutableStateOf<MealEntry?>(null)
    }

    // Bring validation and operation errors into view.
    LaunchedEffect(uiState.errorMessage) {
        if (uiState.errorMessage != null) {
            listState.animateScrollToItem(2)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        TrackerHeader(
            title = "Meals",
            onBackClick = onBackClick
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
                    enabled = !uiState.isLoading && !isEditing
                )
            }

            item {
                TrackerGoalCard(
                    title = "Daily Calories",
                    total = uiState.dailyCalories.toDouble(),
                    goal = uiState.calorieGoal?.toDouble(),
                    unit = "kcal",
                    icon = Icons.Default.LocalFireDepartment,
                    color = Color(0xFFC97D42),
                    recordLabel = if (uiState.meals.size == 1) {
                        "1 meal"
                    } else {
                        "${uiState.meals.size} meals"
                    },
                    isLoading = uiState.isLoading
                )
            }

            item {
                MealEntryForm(
                    uiState = uiState,
                    onMealNameChange = onMealNameChange,
                    onCaloriesChange = onCaloriesChange,
                    onSaveClick = onSaveClick,
                    onCancelEditClick = onCancelEditClick
                )
            }

            // Display the most recent meals with expandable history.
            trackerHistorySection(
                title = "Meal History",
                records = uiState.meals.sortedByDescending {
                    it.createdAt
                },
                expanded = historyExpanded,
                onExpandedChange = {
                    historyExpanded = it
                },
                onRefresh = onLoadDateClick,
                recordKey = { it.id },
                isLoading = uiState.isLoading,
                refreshEnabled = !isEditing,
                emptyContent = {
                    MealEmptyState()
                },
                recordContent = { meal ->
                    MealHistoryCard(
                        meal = meal,
                        enabled = !uiState.isLoading && !isEditing,
                        onEditClick = {
                            onEditClick(meal)

                            // Return to the form when editing a meal.
                            coroutineScope.launch {
                                listState.animateScrollToItem(2)
                            }
                        },
                        onDeleteClick = {
                            pendingDelete = meal
                        }
                    )
                }
            )
        }
    }

    // Confirm deletion before removing a saved meal.
    pendingDelete?.let { meal ->
        AlertDialog(
            onDismissRequest = {
                pendingDelete = null
            },
            title = {
                Text("Delete Meal")
            },
            text = {
                Text(
                    "Are you sure you want to delete " +
                            "\"${meal.mealName}\"? " +
                            "This action cannot be undone."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDelete = null
                        onDeleteClick(meal.id)
                    },
                    enabled = !uiState.isLoading,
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

// Shared form for adding and editing meals.
@Composable
private fun MealEntryForm(
    uiState: MealTrackingUiState,
    onMealNameChange: (String) -> Unit,
    onCaloriesChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onCancelEditClick: () -> Unit
) {
    val isEditing = uiState.editingMealId != null

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isEditing) "Edit Meal" else "Log a Meal",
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
                OutlinedTextField(
                    value = uiState.mealName,
                    onValueChange = onMealNameChange,
                    label = {
                        Text("Meal name or description")
                    },
                    singleLine = true,
                    enabled = !uiState.isLoading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = uiState.calories,
                    onValueChange = onCaloriesChange,
                    label = {
                        Text("Estimated calories")
                    },
                    suffix = {
                        Text("kcal")
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    singleLine = true,
                    enabled = !uiState.isLoading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                uiState.errorMessage?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = onSaveClick,
                    enabled = !uiState.isLoading,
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
                        text = if (isEditing) {
                            "Save changes"
                        } else {
                            "Add meal"
                        }
                    )
                }

                if (isEditing) {
                    OutlinedButton(
                        onClick = onCancelEditClick,
                        enabled = !uiState.isLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cancel edit")
                    }
                }
            }
        }
    }
}

// Displays a saved meal and its available actions.
@Composable
private fun MealHistoryCard(
    meal: MealEntry,
    enabled: Boolean,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = NumberFormat.getIntegerInstance(locale)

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
                MealIcon(
                    modifier = Modifier.size(44.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = meal.mealName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium
                    )

                    Text(
                        text = "${formatter.format(meal.calories)} kcal",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            TrackerRecordActions(
                onEditClick = onEditClick,
                onDeleteClick = onDeleteClick,
                enabled = enabled
            )
        }
    }
}

// Displays an empty state for dates without meal records.
@Composable
private fun MealEmptyState() {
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
            MealIcon(
                modifier = Modifier.size(44.dp)
            )

            Text(
                text = "No meals logged",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Uses the same nutrition accent color as the dashboard.
@Composable
private fun MealIcon(
    modifier: Modifier = Modifier
) {
    val color = Color(0xFFC97D42)

    Box(
        modifier = modifier.background(
            color = color.copy(alpha = 0.12f),
            shape = RoundedCornerShape(12.dp)
        ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Restaurant,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(26.dp)
        )
    }
}
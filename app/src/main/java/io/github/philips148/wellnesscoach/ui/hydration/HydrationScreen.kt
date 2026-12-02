package io.github.philips148.wellnesscoach.ui.hydration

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.WaterDrop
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.philips148.wellnesscoach.data.model.WaterEntry
import io.github.philips148.wellnesscoach.ui.components.TrackerDateSelector
import io.github.philips148.wellnesscoach.ui.components.TrackerGoalCard
import io.github.philips148.wellnesscoach.ui.components.TrackerHeader
import io.github.philips148.wellnesscoach.ui.components.TrackerRecordActions
import io.github.philips148.wellnesscoach.ui.components.trackerHistorySection
import io.github.philips148.wellnesscoach.ui.theme.HealthAndWellnessCoachTheme
import kotlinx.coroutines.launch
import java.text.NumberFormat

private val HydrationColor = Color(0xFF4E83C5)

@Composable
fun HydrationScreen(
    uiState: HydrationUiState,
    onDateInputChange: (String) -> Unit,
    onEntryDateChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onSave: () -> Unit,
    onEdit: (WaterEntry) -> Unit,
    onCancelEdit: () -> Unit,
    onDelete: (WaterEntry) -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onBack: () -> Unit
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val isEditing = uiState.editing != null

    // Collapse the history when the selected date changes.
    var historyExpanded by remember(uiState.selectedDate) {
        mutableStateOf(false)
    }

    // Keep an in-flight save visible until Firebase confirms it.
    BackHandler(enabled = uiState.isSaving) { }

    // Bring form errors into view.
    LaunchedEffect(uiState.errorMessage, uiState.dataAvailable) {
        if (
            uiState.errorMessage != null &&
            uiState.dataAvailable
        ) {
            listState.animateScrollToItem(2)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        TrackerHeader(
            title = "Hydration",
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
                    onDateChange = { date ->
                        // Load records immediately after selecting a date.
                        if (date != uiState.selectedDate) {
                            onDateInputChange(date)
                            onRefresh()
                        }
                    },
                    enabled = !uiState.busy && !isEditing
                )
            }

            if (uiState.dataAvailable) {
                item {
                    TrackerGoalCard(
                        title = "Daily Hydration",
                        total = uiState.totalOz.toDouble(),
                        goal = uiState.goalOz?.toDouble(),
                        unit = "fl oz",
                        icon = Icons.Default.WaterDrop,
                        color = HydrationColor,
                        recordLabel = if (
                            uiState.entries.size == 1
                        ) {
                            "1 entry"
                        } else {
                            "${uiState.entries.size} entries"
                        },
                        isLoading = uiState.isLoading
                    )
                }

                item {
                    WaterEntryForm(
                        uiState = uiState,
                        onAmountChange = onAmountChange,
                        onSave = onSave,
                        onCancelEdit = onCancelEdit
                    )
                }

                trackerHistorySection(
                    title = "Water History",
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
                        WaterEmptyState()
                    },
                    recordContent = { entry ->
                        WaterHistoryCard(
                            entry = entry,
                            enabled = !uiState.busy && !isEditing,
                            onEditClick = {
                                onEdit(entry)

                                // Return to the form when editing.
                                coroutineScope.launch {
                                    listState.animateScrollToItem(2)
                                }
                            },
                            onDeleteClick = {
                                onDelete(entry)
                            }
                        )
                    }
                )
            } else {
                item {
                    HydrationLoadingCard(
                        uiState = uiState,
                        onRefresh = onRefresh
                    )
                }
            }
        }
    }

    // Preserve the existing delete confirmation behavior.
    uiState.pendingDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = {
                Text("Delete Water Entry")
            },
            text = {
                Text(
                    "Remove ${entry.amountOz} fl oz " +
                            "recorded on ${entry.date}? " +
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

// Form for adding and editing water entries.
@Composable
private fun WaterEntryForm(
    uiState: HydrationUiState,
    onAmountChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancelEdit: () -> Unit
) {
    val isEditing = uiState.editing != null

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isEditing) {
                "Edit Water Entry"
            } else {
                "Log Water"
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
                    text = "Quick Amount",
                    style = MaterialTheme.typography.titleSmall
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(8, 16, 24).forEach { amount ->
                        QuickWaterAmount(
                            amount = amount,
                            selected = uiState.amount
                                .trim()
                                .toIntOrNull() == amount,
                            enabled = !uiState.busy,
                            onClick = {
                                onAmountChange(amount.toString())
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = uiState.amount,
                    onValueChange = onAmountChange,
                    label = {
                        Text("Amount")
                    },
                    suffix = {
                        Text("fl oz")
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    singleLine = true,
                    enabled = !uiState.busy,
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

                uiState.successMessage?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }

                // Explain pending saves, including offline saves.
                if (uiState.isSaving) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 3.dp,
                            color = HydrationColor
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
                            else -> "Add water"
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

// Selects a preset amount without immediately saving an entry.
@Composable
private fun QuickWaterAmount(
    amount: Int,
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
        border = BorderStroke(
            width = 1.dp,
            color = if (selected && enabled) {
                HydrationColor
            } else {
                MaterialTheme.colorScheme.outline
            }
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (selected) {
                HydrationColor.copy(alpha = 0.12f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.WaterDrop,
                contentDescription = null,
                tint = HydrationColor.copy(
                    alpha = if (enabled) 1f else 0.38f
                ),
                modifier = Modifier.size(24.dp)
            )

            Text(
                text = "$amount fl oz",
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

// Displays an individual saved water entry.
@Composable
private fun WaterHistoryCard(
    entry: WaterEntry,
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
                WaterIcon(
                    modifier = Modifier.size(44.dp)
                )

                Text(
                    text = "${formatter.format(entry.amountOz)} fl oz",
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

// Displays an empty history when no water has been logged.
@Composable
private fun WaterEmptyState() {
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
            WaterIcon(
                modifier = Modifier.size(44.dp)
            )

            Text(
                text = "No water logged",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Handles loading failures without displaying incorrect totals.
@Composable
private fun HydrationLoadingCard(
    uiState: HydrationUiState,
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
            if (uiState.isLoading || uiState.isSaving) {
                CircularProgressIndicator(
                    color = HydrationColor
                )

                Text(
                    text = if (uiState.isSaving) {
                        "Saving changes. If offline, reconnect to finish."
                    } else {
                        "Loading water records..."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                WaterIcon(
                    modifier = Modifier.size(44.dp)
                )

                Text(
                    text = uiState.errorMessage
                        ?: "Water records are unavailable.",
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

// Uses the hydration accent color throughout the screen.
@Composable
private fun WaterIcon(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.background(
            color = HydrationColor.copy(alpha = 0.12f),
            shape = RoundedCornerShape(12.dp)
        ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.WaterDrop,
            contentDescription = null,
            tint = HydrationColor,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 1000)
@Composable
private fun HydrationScreenPreview() {
    HealthAndWellnessCoachTheme {
        HydrationScreen(
            uiState = HydrationUiState(
                selectedDate = "2026-10-27",
                dataAvailable = true,
                goalOz = 64,
                amount = "16",
                entries = listOf(
                    WaterEntry(
                        id = "sample",
                        date = "2026-10-27",
                        amountOz = 16
                    )
                )
            ),
            onDateInputChange = {},
            onEntryDateChange = {},
            onAmountChange = {},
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
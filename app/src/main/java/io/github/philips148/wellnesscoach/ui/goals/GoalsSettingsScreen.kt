package io.github.philips148.wellnesscoach.ui.goals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.philips148.wellnesscoach.data.model.TrackingCategories
import io.github.philips148.wellnesscoach.ui.components.TrackerHeader
import io.github.philips148.wellnesscoach.ui.theme.HealthAndWellnessCoachTheme

// Displays the user's daily goals and tracking preferences.
@Composable
fun GoalSettingsScreen(
    modifier: Modifier = Modifier,
    uiState: GoalSettingsUiState = GoalSettingsUiState(),
    onCalorieGoalChange: (String) -> Unit = {},
    onWaterGoalChange: (String) -> Unit = {},
    onStepGoalChange: (String) -> Unit = {},
    onSleepGoalChange: (String) -> Unit = {},
    onCategoryToggle: (String) -> Unit = {},
    onSaveClick: () -> Unit = {},
    onRetryClick: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        TrackerHeader(
            title = "Goals & Tracking",
            onBackClick = onBackClick,
            enabled = !uiState.isSaving
        )

        when {
            uiState.isLoading -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator()

                    Text(
                        text = "Loading your goals...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            uiState.loadError != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    GoalSettingsCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement =
                                Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = uiState.loadError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )

                            Button(
                                onClick = onRetryClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Daily Goals",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    // Daily targets remain editable even when tracking
                    // for a category is turned off.
                    GoalSettingsCard {
                        DailyGoalField(
                            label = "Calories",
                            unit = "kcal",
                            categoryId = TrackingCategories.MEALS,
                            value = uiState.calorieGoal,
                            onValueChange = onCalorieGoalChange,
                            keyboardType = KeyboardType.Number,
                            enabled = !uiState.isSaving
                        )

                        GoalSettingsDivider()

                        DailyGoalField(
                            label = "Hydration",
                            unit = "oz",
                            categoryId = TrackingCategories.HYDRATION,
                            value = uiState.waterGoal,
                            onValueChange = onWaterGoalChange,
                            keyboardType = KeyboardType.Number,
                            enabled = !uiState.isSaving
                        )

                        GoalSettingsDivider()

                        DailyGoalField(
                            label = "Steps",
                            unit = "steps",
                            categoryId = TrackingCategories.STEPS,
                            value = uiState.stepGoal,
                            onValueChange = onStepGoalChange,
                            keyboardType = KeyboardType.Number,
                            enabled = !uiState.isSaving
                        )

                        GoalSettingsDivider()

                        DailyGoalField(
                            label = "Sleep",
                            unit = "hours",
                            categoryId = TrackingCategories.SLEEP,
                            value = uiState.sleepGoal,
                            onValueChange = onSleepGoalChange,
                            keyboardType = KeyboardType.Decimal,
                            enabled = !uiState.isSaving
                        )
                    }

                    Text(
                        text = "Tracking Preferences",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    // Use the existing category identifiers and selections.
                    GoalSettingsCard {
                        TrackingCategories.ALL.forEachIndexed {
                                index, categoryId ->

                            if (index > 0) {
                                GoalSettingsDivider()
                            }

                            CategoryRow(
                                categoryId = categoryId,
                                label = categoryLabel(categoryId),
                                checked =
                                    categoryId in uiState.selectedCategories,
                                enabled = !uiState.isSaving,
                                onToggle = {
                                    onCategoryToggle(categoryId)
                                }
                            )
                        }
                    }

                    // Turning off tracking does not remove saved records.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement =
                            Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint =
                                MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )

                        Text(
                            text = "Turning off a category hides it without " +
                                    "deleting your past entries.",
                            style = MaterialTheme.typography.bodySmall,
                            color =
                                MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    uiState.errorMessage?.let { message ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color =
                                MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = message,
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color =
                                    MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }

                    if (uiState.saveSuccessful) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color =
                                MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Your goals were saved.",
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color =
                                    MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Button(
                        onClick = onSaveClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        enabled = !uiState.isSaving,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color =
                                    MaterialTheme.colorScheme.onPrimary
                            )

                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Text(
                            if (uiState.isSaving) {
                                "Saving..."
                            } else {
                                "Save changes"
                            }
                        )
                    }
                }
            }
        }
    }
}

// Shared card layout for goals and tracking preferences.
@Composable
private fun GoalSettingsCard(
    content: @Composable ColumnScope.() -> Unit
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(vertical = 4.dp),
            content = content
        )
    }
}

// Displays an editable daily goal with its category icon and unit.
@Composable
private fun DailyGoalField(
    label: String,
    unit: String,
    categoryId: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType,
    enabled: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        GoalCategoryIcon(
            categoryId = categoryId,
            size = 42
        )

        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium
        )

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.width(132.dp),
            enabled = enabled,
            label = { Text(label) },
            suffix = {
                Text(
                    text = unit,
                    style = MaterialTheme.typography.bodySmall
                )
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium,
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType
            ),
            shape = RoundedCornerShape(12.dp)
        )
    }
}

// The entire row can be tapped to toggle a tracking category.
@Composable
private fun CategoryRow(
    categoryId: String,
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { onToggle() }
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GoalCategoryIcon(
            categoryId = categoryId,
            size = 40
        )

        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium
        )

        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled
        )
    }
}

// Match category icons and colors used throughout the app.
@Composable
private fun GoalCategoryIcon(
    categoryId: String,
    size: Int
) {
    val icon: ImageVector = when (categoryId) {
        TrackingCategories.MEALS ->
            Icons.Default.Restaurant

        TrackingCategories.HYDRATION ->
            Icons.Default.WaterDrop

        TrackingCategories.WORKOUTS ->
            Icons.Default.FitnessCenter

        TrackingCategories.SLEEP ->
            Icons.Default.Bedtime

        TrackingCategories.STRESS ->
            Icons.Default.Psychology

        TrackingCategories.MOOD ->
            Icons.Default.Mood

        TrackingCategories.ENERGY ->
            Icons.Default.Bolt

        TrackingCategories.STEPS ->
            Icons.AutoMirrored.Filled.DirectionsWalk

        else -> Icons.Default.Info
    }

    val color = when (categoryId) {
        TrackingCategories.MEALS ->
            Color(0xFFC97D42)

        TrackingCategories.HYDRATION ->
            Color(0xFF4E83C5)

        TrackingCategories.WORKOUTS,
        TrackingCategories.SLEEP,
        TrackingCategories.STRESS ->
            Color(0xFF8070AD)

        TrackingCategories.MOOD ->
            Color(0xFFC39142)

        TrackingCategories.ENERGY,
        TrackingCategories.STEPS ->
            Color(0xFF527E70)

        else -> MaterialTheme.colorScheme.primary
    }

    Box(
        modifier = Modifier
            .size(size.dp)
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
}

@Composable
private fun GoalSettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Preview(
    name = "Goals & Tracking",
    showBackground = true,
    widthDp = 360,
    heightDp = 1200
)
@Composable
private fun GoalSettingsFormPreview() {
    HealthAndWellnessCoachTheme {
        GoalSettingsScreen(
            uiState = GoalSettingsUiState(
                isLoading = false,
                calorieGoal = "2000",
                waterGoal = "80",
                stepGoal = "10000",
                sleepGoal = "8",
                selectedCategories = TrackingCategories.ALL.toSet()
            )
        )
    }
}

package io.github.philips148.wellnesscoach.ui.reminders

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.philips148.wellnesscoach.data.reminders.*
import io.github.philips148.wellnesscoach.reminders.ReminderPermissionControls
import io.github.philips148.wellnesscoach.ui.components.TrackerHeader
import io.github.philips148.wellnesscoach.ui.theme.HealthAndWellnessCoachTheme
import java.time.LocalTime
import java.time.format.DateTimeFormatter

// Displays reminder preferences and Android notification permissions.
@Composable
fun ReminderPreferencesScreen(
    state: ReminderPreferencesUiState,
    onChange: (ReminderPreferences) -> Unit,
    onSave: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Allow navigation back even while changes are syncing.
        TrackerHeader(
            title = "Reminders",
            onBackClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.loading) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator()

                    Text(
                        text = "Loading reminders...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            if (state.loaded) {
                val preferences = state.preferences

                Text(
                    text = "Daily Reminders",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )

                // Update only the reminder that the user changes.
                ReminderRow(
                    label = "Hydration",
                    value = preferences.hydration,
                    icon = Icons.Default.WaterDrop,
                    color = Color(0xFF4E83C5),
                    editable = !state.saving,
                    onChange = {
                        onChange(preferences.copy(hydration = it))
                    }
                )

                ReminderRow(
                    label = "Daily Check-In",
                    value = preferences.checkIn,
                    icon = Icons.AutoMirrored.Filled.FactCheck,
                    color = Color(0xFFC39142),
                    editable = !state.saving,
                    onChange = {
                        onChange(preferences.copy(checkIn = it))
                    }
                )

                ReminderRow(
                    label = "Workout",
                    value = preferences.workout,
                    icon = Icons.Default.FitnessCenter,
                    color = Color(0xFF8070AD),
                    editable = !state.saving,
                    onChange = {
                        onChange(preferences.copy(workout = it))
                    }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )

                    Text(
                        text = "Reminders use this phone's local time, " +
                                "including after travel or daylight saving changes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "Notification Permissions",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )

                // Keep the existing Android permission controls.
                ReminderCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ReminderPermissionControls()
                    }
                }

                Button(
                    onClick = onSave,
                    enabled = !state.saving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (state.saving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )

                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    Text(
                        if (state.saving) {
                            "Saving..."
                        } else {
                            "Save reminders"
                        }
                    )
                }

                // Explain when changes are still waiting to sync.
                if (state.saving) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "Saving your choices. You can leave this " +
                                    "screen, but changes may remain pending " +
                                    "until you reconnect.",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                if (state.saved) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "Your reminders are saved.",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Display loading or saving errors.
            state.error?.let { message ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )

                        if (!state.loaded) {
                            OutlinedButton(
                                onClick = onRetry,
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !state.loading
                            ) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }
        }
    }
}

// Shared outlined card for reminder settings.
@Composable
private fun ReminderCard(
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
        ),
        content = content
    )
}

// Displays a reminder switch and its selected notification time.
@Composable
private fun ReminderRow(
    label: String,
    value: ReminderPreference,
    icon: ImageVector,
    color: Color,
    editable: Boolean,
    onChange: (ReminderPreference) -> Unit
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]

    val is24HourFormat =
        android.text.format.DateFormat.is24HourFormat(context)

    // Match the time format selected in Android settings.
    val timeFormatter = DateTimeFormatter.ofPattern(
        if (is24HourFormat) "HH:mm" else "h:mm a",
        locale
    )

    val formattedTime = LocalTime.of(
        value.hour,
        value.minute
    ).format(timeFormatter)

    val timeEnabled = editable && value.enabled

    ReminderCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Allow tapping the entire row to toggle the reminder.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = value.enabled,
                        enabled = editable,
                        role = Role.Switch,
                        onValueChange = {
                            onChange(value.copy(enabled = it))
                        }
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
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
                    text = label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Switch(
                    checked = value.enabled,
                    enabled = editable,
                    onCheckedChange = null
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // Retain the existing Android time picker.
            OutlinedButton(
                onClick = {
                    TimePickerDialog(
                        context,
                        { _, hour, minute ->
                            onChange(
                                value.copy(
                                    hour = hour,
                                    minute = minute
                                )
                            )
                        },
                        value.hour,
                        value.minute,
                        is24HourFormat
                    ).show()
                },
                enabled = timeEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(
                    horizontal = 12.dp,
                    vertical = 12.dp
                )
            ) {
                Icon(
                    imageVector = Icons.Default.AccessTime,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "Reminder time",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall
                )

                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.width(4.dp))

                Icon(
                    imageVector =
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Preview(
    name = "Reminders",
    showBackground = true,
    widthDp = 360,
    heightDp = 1000
)
@Composable
private fun ReminderPreferencesPreview() {
    HealthAndWellnessCoachTheme {
        ReminderPreferencesScreen(
            state = ReminderPreferencesUiState(
                loading = false,
                loaded = true
            ),
            onChange = {},
            onSave = {},
            onRetry = {},
            onBack = {}
        )
    }
}

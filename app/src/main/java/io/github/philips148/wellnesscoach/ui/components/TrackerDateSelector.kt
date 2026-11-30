package io.github.philips148.wellnesscoach.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

// Optional navigation settings for reporting periods.
data class TrackerDateNavigation(
    val formattedDate: String,
    val dayLabel: String,
    val unit: String,
    val canGoNext: Boolean,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit
)

// Shared date selector for tracker screens.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerDateSelector(
    selectedDate: String,
    onDateChange: (String) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    navigation: TrackerDateNavigation? = null
) {
    val today = LocalDate.now()
    val date = LocalDate.parse(selectedDate)
    val locale = LocalConfiguration.current.locales[0]

    var showCalendar by remember {
        mutableStateOf(false)
    }

    val formattedDate = navigation?.formattedDate ?: date.format(
        DateTimeFormatter.ofPattern("MMM d, yyyy", locale)
    )

    // Display a friendly label above the selected date.
    val dayLabel = navigation?.dayLabel ?: when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(
            DateTimeFormatter.ofPattern("EEEE", locale)
        )
    }

    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Navigate to the previous day.
            IconButton(
                onClick = navigation?.onPrevious ?: {
                    onDateChange(date.minusDays(1).toString())
                },
                enabled = enabled
            ) {
                Icon(
                    imageVector =
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous ${navigation?.unit ?: "day"}"
                )
            }

            // Open the calendar when the date is selected.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        enabled = enabled,
                        role = Role.Button,
                        onClick = {
                            showCalendar = true
                        }
                    )
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = dayLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Prevent navigation beyond today's date.
            IconButton(
                onClick = navigation?.onNext ?: {
                    onDateChange(date.plusDays(1).toString())
                },
                enabled = enabled &&
                        (navigation?.canGoNext ?: date.isBefore(today))
            ) {
                Icon(
                    imageVector =
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next ${navigation?.unit ?: "day"}"
                )
            }
        }
    }

    if (showCalendar) {
        // Material date pickers represent dates using UTC milliseconds.
        val selectedMillis = date
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()

        val todayMillis = today
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()

        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(
                    utcTimeMillis: Long
                ): Boolean {
                    return utcTimeMillis <= todayMillis
                }

                override fun isSelectableYear(year: Int): Boolean {
                    return year <= today.year
                }
            }
        )

        DatePickerDialog(
            onDismissRequest = {
                showCalendar = false
            },
            confirmButton = {
                Button(
                    enabled = enabled &&
                            pickerState.selectedDateMillis != null,
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val newDate = Instant
                                .ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()

                            onDateChange(newDate.toString())
                        }

                        showCalendar = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCalendar = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(
                state = pickerState,
                showModeToggle = false
            )
        }
    }
}
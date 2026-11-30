package io.github.philips148.wellnesscoach.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import io.github.philips148.wellnesscoach.ui.components.TrackerDateNavigation
import io.github.philips148.wellnesscoach.ui.components.TrackerDateSelector
import io.github.philips148.wellnesscoach.util.ProgressPeriod
import io.github.philips148.wellnesscoach.util.ProgressPeriods
import java.time.LocalDate

// Select the reporting period and navigate between dates.
@Composable
fun ProgressPeriodSelector(
    period: ProgressPeriod,
    selectedDate: LocalDate,
    canGoNext: Boolean,
    onPeriodChange: (ProgressPeriod) -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val locale = LocalConfiguration.current.locales[0]

    val isCurrentPeriod =
        ProgressPeriods.periodStart(selectedDate, period) ==
                ProgressPeriods.periodStart(today, period)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Switch between daily, weekly and monthly reports.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProgressPeriod.entries.forEach { option ->

                val label = when (option) {
                    ProgressPeriod.DAILY -> "Daily"
                    ProgressPeriod.WEEKLY -> "Weekly"
                    ProgressPeriod.MONTHLY -> "Monthly"
                }

                if (period == option) {
                    Button(
                        onClick = { onPeriodChange(option) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(
                            horizontal = 8.dp,
                            vertical = 12.dp
                        )
                    ) {
                        Text(label)
                    }
                } else {
                    OutlinedButton(
                        onClick = { onPeriodChange(option) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(
                            horizontal = 8.dp,
                            vertical = 12.dp
                        )
                    ) {
                        Text(label)
                    }
                }
            }
        }

        // Daily navigation uses the original tracker date selector.
        // Weekly and monthly navigation use custom reporting periods.
        val navigation = when (period) {
            ProgressPeriod.DAILY -> null

            ProgressPeriod.WEEKLY -> TrackerDateNavigation(
                formattedDate = ProgressPeriods.periodLabel(
                    selectedDate,
                    period,
                    locale
                ),
                dayLabel = if (isCurrentPeriod) {
                    "This Week"
                } else {
                    "Selected Week"
                },
                unit = "week",
                canGoNext = canGoNext,
                onPrevious = onPrevious,
                onNext = onNext
            )

            ProgressPeriod.MONTHLY -> TrackerDateNavigation(
                formattedDate = ProgressPeriods.periodLabel(
                    selectedDate,
                    period,
                    locale
                ),
                dayLabel = if (isCurrentPeriod) {
                    "This Month"
                } else {
                    "Selected Month"
                },
                unit = "month",
                canGoNext = canGoNext,
                onPrevious = onPrevious,
                onNext = onNext
            )
        }

        TrackerDateSelector(
            selectedDate = selectedDate.toString(),
            onDateChange = {
                onDateChange(LocalDate.parse(it))
            },
            navigation = navigation
        )
    }
}

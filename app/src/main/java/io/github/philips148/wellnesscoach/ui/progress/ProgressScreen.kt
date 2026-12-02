package io.github.philips148.wellnesscoach.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.philips148.wellnesscoach.util.ProgressPeriod
import java.time.LocalDate

// Display daily, weekly and monthly wellness progress.
@Composable
fun ProgressScreen(
    uiState: ProgressUiState,
    onPeriodChange: (ProgressPeriod) -> Unit = {},
    onDateChange: (LocalDate) -> Unit = {},
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ProgressHeader(
            onRefresh = onRefresh,
            isLoading = uiState.isLoading
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ProgressPeriodSelector(
                period = uiState.period,
                selectedDate = uiState.selectedDate,
                canGoNext = uiState.canGoNext,
                onPeriodChange = onPeriodChange,
                onDateChange = onDateChange,
                onPrevious = onPrevious,
                onNext = onNext
            )

            val errorMessage = uiState.errorMessage

            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                errorMessage != null -> {
                    ProgressErrorCard(
                        message = errorMessage,
                        onRetry = onRefresh
                    )
                }

                uiState.periodDays.isEmpty() -> {
                    ProgressNoData(
                        "No records for this period."
                    )
                }

                uiState.periodDays.first()
                    .selectedCategories.isEmpty() -> {
                    ProgressNoData(
                        "No tracking categories enabled."
                    )
                }

                uiState.period == ProgressPeriod.DAILY -> {
                    uiState.dailySummary?.let { summary ->
                        DailyProgressContent(
                            summary = summary
                        )
                    }
                }

                else -> {
                    uiState.statistics?.let { statistics ->
                        PeriodProgressContent(
                            days = uiState.periodDays,
                            statistics = statistics,
                            period = uiState.period
                        )
                    }
                }
            }
        }
    }
}

// Fixed header matching the other main screens.
@Composable
private fun ProgressHeader(
    onRefresh: () -> Unit,
    isLoading: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary)
            .padding(
                horizontal = 16.dp,
                vertical = 12.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Progress",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimary
        )

        IconButton(
            onClick = onRefresh,
            enabled = !isLoading
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "Refresh progress",
                tint = MaterialTheme.colorScheme.onPrimary.copy(
                    alpha = if (isLoading) 0.38f else 1f
                )
            )
        }
    }
}

// Allow the user to retry a failed summary request.
@Composable
private fun ProgressErrorCard(
    message: String,
    onRetry: () -> Unit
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
            Text(
                text = "Unable to Load Progress",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Retry")
            }
        }
    }
}

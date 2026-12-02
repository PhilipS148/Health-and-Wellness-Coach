package io.github.philips148.wellnesscoach.ui.progress

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.philips148.wellnesscoach.data.summary.DailySummary
import io.github.philips148.wellnesscoach.data.summary.PeriodSummary
import io.github.philips148.wellnesscoach.data.summary.ProgressStatistics
import io.github.philips148.wellnesscoach.data.summary.ProgressStatisticsCalculator
import io.github.philips148.wellnesscoach.data.summary.SummaryRepository
import io.github.philips148.wellnesscoach.data.summary.WeeklySummary
import io.github.philips148.wellnesscoach.util.ProgressPeriod
import io.github.philips148.wellnesscoach.util.ProgressPeriods
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import java.time.LocalDate

// Holds the selected reporting period and its loaded statistics.
data class ProgressUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val dailySummary: DailySummary? = null,
    val weeklySummary: WeeklySummary? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val canGoNext: Boolean = false,
    val isEmpty: Boolean = false,

    val period: ProgressPeriod = ProgressPeriod.DAILY,

    val monthlySummary: PeriodSummary? = null,
    val statistics: ProgressStatistics? = null
) {
    // Weekly and monthly charts use the same daily summary format.
    val periodDays: List<DailySummary>
        get() = when (period) {
            ProgressPeriod.DAILY ->
                listOfNotNull(dailySummary)

            ProgressPeriod.WEEKLY ->
                weeklySummary?.days.orEmpty()

            ProgressPeriod.MONTHLY ->
                monthlySummary?.days.orEmpty()
        }
}

class ProgressViewModel(
    private val summaryRepository: SummaryRepository
) : ViewModel() {

    var uiState by mutableStateOf(ProgressUiState())
        private set

    private var refreshJob: Job? = null

    init {
        refresh()
    }

    // Load statistics for the currently selected reporting period.
    fun refresh() {
        refreshJob?.cancel()

        val today = LocalDate.now()
        val period = uiState.period
        val date = minOf(uiState.selectedDate, today)

        // Clear previous results so outdated data is not displayed.
        uiState = uiState.copy(
            selectedDate = date,
            dailySummary = null,
            weeklySummary = null,
            monthlySummary = null,
            statistics = null,
            isLoading = true,
            isEmpty = false,
            errorMessage = null,
            canGoNext = ProgressPeriods.canGoNext(
                date,
                period,
                today
            )
        )

        refreshJob = viewModelScope.launch {
            try {
                when (period) {
                    ProgressPeriod.DAILY -> {
                        val summary = summaryRepository
                            .getDailySummary(date.toString())
                            .getOrThrow()

                        currentCoroutineContext().ensureActive()

                        uiState = uiState.copy(
                            dailySummary = summary,
                            isEmpty = !ProgressPeriods.hasData(summary),
                            isLoading = false
                        )
                    }

                    ProgressPeriod.WEEKLY -> {
                        val start = ProgressPeriods.weekStart(date)

                        val summary = summaryRepository
                            .getWeeklySummary(start.toString())
                            .getOrThrow()

                        val statistics =
                            ProgressStatisticsCalculator.calculate(
                                summary.days,
                                today
                            )

                        currentCoroutineContext().ensureActive()

                        uiState = uiState.copy(
                            weeklySummary = summary,
                            statistics = statistics,
                            isEmpty = !hasPeriodData(
                                summary.days,
                                today
                            ),
                            isLoading = false
                        )
                    }

                    ProgressPeriod.MONTHLY -> {
                        val summary = summaryRepository
                            .getMonthlySummary(date.toString())
                            .getOrThrow()

                        val statistics =
                            ProgressStatisticsCalculator.calculate(
                                summary.days,
                                today
                            )

                        currentCoroutineContext().ensureActive()

                        uiState = uiState.copy(
                            monthlySummary = summary,
                            statistics = statistics,
                            isEmpty = !hasPeriodData(
                                summary.days,
                                today
                            ),
                            isLoading = false
                        )
                    }
                }
            } catch (exception: CancellationException) {
                // Cancelled requests should not display an error.
                throw exception
            } catch (exception: Exception) {
                currentCoroutineContext().ensureActive()

                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = "Couldn't load your progress. Check your connection and try again."
                )
            }
        }
    }

    // Change reporting periods without resetting the selected date.
    fun onPeriodChange(period: ProgressPeriod) {
        if (period == uiState.period) {
            return
        }

        uiState = uiState.copy(
            period = period
        )

        refresh()
    }

    // Select a date using the calendar.
    fun onDateChange(date: LocalDate) {
        if (date.isAfter(LocalDate.now())) {
            return
        }

        if (date == uiState.selectedDate) {
            return
        }

        uiState = uiState.copy(
            selectedDate = date
        )

        refresh()
    }

    // Move to the previous day, week, or month.
    fun previous() {
        onDateChange(
            ProgressPeriods.shift(
                uiState.selectedDate,
                uiState.period,
                -1
            )
        )
    }

    // Move forward without navigating into future periods.
    fun next() {
        if (!ProgressPeriods.canGoNext(
                uiState.selectedDate,
                uiState.period,
                LocalDate.now()
            )
        ) {
            return
        }

        onDateChange(
            ProgressPeriods.shift(
                uiState.selectedDate,
                uiState.period,
                1
            )
        )
    }

    // Ignore future dates when checking for recorded data.
    private fun hasPeriodData(
        days: List<DailySummary>,
        today: LocalDate
    ): Boolean {
        return days.any {
            !LocalDate.parse(it.date).isAfter(today) &&
                    ProgressPeriods.hasData(it)
        }
    }
}

package io.github.philips148.wellnesscoach.ui.sleep

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.philips148.wellnesscoach.data.model.SleepEntry
import io.github.philips148.wellnesscoach.data.user.UserRepository
import io.github.philips148.wellnesscoach.data.wellness.WellnessRepository
import io.github.philips148.wellnesscoach.util.SleepValidator
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.LocalDate

data class SleepUiState(
    val entries: List<SleepEntry> = emptyList(),
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val dateText: String = LocalDate.now().toString(),
    val hoursText: String = "",
    val minutesText: String = "",
    val editingEntry: SleepEntry? = null,
    val formError: String? = null,
    val isSaving: Boolean = false,
    val sleepGoalHours: Double? = null
) {
    val busy: Boolean get() = isLoading || isSaving

    // Total sleep recorded for the selected date.
    val totalHours: Double get() = entries.sumOf {
        it.hoursSlept
    }
}

class SleepViewModel(
    private val wellnessRepository: WellnessRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    var uiState by mutableStateOf(SleepUiState())
        private set

    private var sleepGoalJob: Job? = null

    init {
        loadEntriesForDate()
        loadSleepGoal()
    }

    // Load the saved goal independently of the sleep records.
    private fun loadSleepGoal() {
        if (sleepGoalJob?.isActive == true) return

        sleepGoalJob = viewModelScope.launch {
            val goal = userRepository
                .getProfile()
                .getOrNull()
                ?.sleepGoalHours
                ?.takeIf { it > 0 && it <= 24 }

            uiState = uiState.copy(
                sleepGoalHours = goal
            )
        }
    }

    // Refresh the selected day's records and saved goal.
    fun loadEntries() {
        if (uiState.busy) return

        loadEntriesForDate()
        loadSleepGoal()
    }

    private fun loadEntriesForDate() {
        val date = uiState.dateText

        uiState = uiState.copy(
            isLoading = true,
            loadError = null
        )

        viewModelScope.launch {
            val result = wellnessRepository.getSleepEntries(
                date,
                date
            )

            result.onSuccess { list ->
                uiState = uiState.copy(
                    entries = list,
                    isLoading = false,
                    loadError = null
                )
            }

            result.onFailure {
                uiState = uiState.copy(
                    loadError = "Couldn't load sleep history. Please retry.",
                    isLoading = false
                )
            }
        }
    }

    // Use the selected wake-up date for logging and history.
    fun onDateChange(text: String) {
        if (uiState.busy || uiState.editingEntry != null) return

        val error = SleepValidator.dateError(
            text,
            LocalDate.now()
        )

        if (error != null) {
            uiState = uiState.copy(formError = error)
            return
        }

        if (text == uiState.dateText) return

        uiState = uiState.copy(
            dateText = text,
            entries = emptyList(),
            formError = null,
            loadError = null
        )

        loadEntriesForDate()
    }

    fun onHoursChange(text: String) {
        if (uiState.busy) return

        uiState = uiState.copy(
            hoursText = text,
            formError = null
        )
    }

    fun onMinutesChange(text: String) {
        if (uiState.busy) return

        uiState = uiState.copy(
            minutesText = text,
            formError = null
        )
    }

    fun startEditing(entry: SleepEntry) {
        if (uiState.busy) return
        if (entry.date != uiState.dateText) return

        val (hours, minutes) =
            SleepValidator.splitHours(entry.hoursSlept)

        uiState = uiState.copy(
            editingEntry = entry,
            hoursText = hours.toString(),
            minutesText = minutes.toString(),
            formError = null
        )
    }

    fun cancelEditing() {
        if (uiState.busy) return

        clearForm()
    }

    // Clear the inputs without resetting the date or saved goal.
    private fun clearForm() {
        uiState = uiState.copy(
            hoursText = "",
            minutesText = "",
            editingEntry = null,
            formError = null
        )
    }

    fun save() {
        if (uiState.busy) return

        val dateError = SleepValidator.dateError(
            uiState.dateText,
            LocalDate.now()
        )

        if (dateError != null) {
            uiState = uiState.copy(formError = dateError)
            return
        }

        val durationError = SleepValidator.durationError(
            uiState.hoursText,
            uiState.minutesText
        )

        if (durationError != null) {
            uiState = uiState.copy(formError = durationError)
            return
        }

        val hours = SleepValidator.toHours(
            uiState.hoursText,
            uiState.minutesText
        )

        val date = uiState.dateText
        val editing = uiState.editingEntry

        val proposedEntry = SleepEntry(
            id = editing?.id.orEmpty(),
            date = date,
            hoursSlept = hours
        )

// Validate against the currently displayed daily records.
        if (uiState.loadError == null) {
            val totalError = SleepValidator.dailyTotalError(
                uiState.entries,
                proposedEntry
            )

            if (totalError != null) {
                uiState = uiState.copy(formError = totalError)
                return
            }
        }

        uiState = uiState.copy(
            isSaving = true,
            formError = null
        )

        viewModelScope.launch {
            val result: Result<Unit>

            if (editing == null) {
                result = wellnessRepository.createSleepEntry(
                    SleepEntry(
                        date = date,
                        hoursSlept = hours
                    )
                ).map {}
            } else {
                result = wellnessRepository.updateSleepEntry(
                    editing.copy(
                        date = date,
                        hoursSlept = hours
                    )
                )
            }

            result.onSuccess {
                clearForm()

                uiState = uiState.copy(
                    isSaving = false
                )

                loadEntriesForDate()
            }

            result.onFailure { error ->
                uiState = uiState.copy(
                    formError = if (
                        error.message == SleepValidator.DAILY_LIMIT_ERROR
                    ) {
                        SleepValidator.DAILY_LIMIT_ERROR
                    } else {
                        "Couldn't save sleep. Please try again."
                    },
                    isSaving = false
                )
            }
        }
    }

    fun delete(entry: SleepEntry) {
        if (uiState.busy) return

        uiState = uiState.copy(
            isSaving = true,
            formError = null
        )

        viewModelScope.launch {
            val result = wellnessRepository.deleteSleepEntry(
                entry.id
            )

            result.onSuccess {
                if (uiState.editingEntry?.id == entry.id) {
                    clearForm()
                }

                uiState = uiState.copy(
                    isSaving = false
                )

                loadEntriesForDate()
            }

            result.onFailure {
                uiState = uiState.copy(
                    formError = "Couldn't delete sleep entry. Please try again.",
                    isSaving = false
                )
            }
        }
    }
}

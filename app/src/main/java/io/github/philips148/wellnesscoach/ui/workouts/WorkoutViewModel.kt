package io.github.philips148.wellnesscoach.ui.workouts

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.philips148.wellnesscoach.data.model.WorkoutEntry
import io.github.philips148.wellnesscoach.data.wellness.WellnessRepository
import kotlinx.coroutines.launch
import java.time.LocalDate

data class WorkoutUiState(
    val form: WorkoutForm = WorkoutForm(),
    val entries: List<WorkoutEntry> = emptyList(),
    val editing: WorkoutEntry? = null,
    val pendingDelete: WorkoutEntry? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val historyAvailable: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
) {
    val busy: Boolean get() = isLoading || isSaving

    // Logging and history use the same selected date.
    val selectedDate: String get() = form.date
}

class WorkoutViewModel(
    private val repository: WellnessRepository
) : ViewModel() {

    var uiState by mutableStateOf(WorkoutUiState())
        private set

    init {
        refresh()
    }

    private fun changeForm(update: (WorkoutForm) -> WorkoutForm) {
        if (!uiState.busy) {
            uiState = uiState.copy(
                form = update(uiState.form),
                errorMessage = null,
                successMessage = null
            )
        }
    }

    // Change the logging date and reload its workout history.
    fun onDateChange(value: String) {
        if (uiState.busy || uiState.editing != null) return

        val date = runCatching {
            LocalDate.parse(value)
        }.getOrNull() ?: return

        if (date.isAfter(LocalDate.now())) return
        if (value == uiState.selectedDate) return

        uiState = uiState.copy(
            form = uiState.form.copy(date = value),
            entries = emptyList(),
            historyAvailable = false,
            pendingDelete = null,
            errorMessage = null,
            successMessage = null
        )

        refresh()
    }

    fun onTypeChange(value: String) =
        changeForm { it.copy(type = value) }

    fun onNameChange(value: String) =
        changeForm { it.copy(name = value) }

    fun onDistanceChange(value: String) =
        changeForm { it.copy(distanceMiles = value) }

    fun onDurationChange(value: String) =
        changeForm { it.copy(durationMinutes = value) }

    fun addSet() =
        changeForm {
            it.copy(sets = it.sets + WorkoutSetInput())
        }

    fun removeSet(index: Int) = changeForm { form ->
        form.copy(
            sets = form.sets.filterIndexed { i, _ ->
                i != index
            }
        )
    }

    fun onRepsChange(index: Int, value: String) = changeForm { form ->
        form.copy(
            sets = form.sets.mapIndexed { i, set ->
                if (i == index) {
                    set.copy(reps = value)
                } else {
                    set
                }
            }
        )
    }

    fun onWeightChange(index: Int, value: String) = changeForm { form ->
        form.copy(
            sets = form.sets.mapIndexed { i, set ->
                if (i == index) {
                    set.copy(weightLbs = value)
                } else {
                    set
                }
            }
        )
    }

    // Refresh workouts for the selected day.
    fun refresh() {
        if (uiState.busy) return

        val date = uiState.selectedDate

        uiState = uiState.copy(
            isLoading = true,
            historyAvailable = false,
            pendingDelete = null,
            errorMessage = null,
            successMessage = null
        )

        viewModelScope.launch {
            load(date)
        }
    }

    private suspend fun load(date: String) {
        val result = repository.getWorkouts(date, date)

        if (result.isFailure) {
            uiState = uiState.copy(
                isLoading = false,
                historyAvailable = false,
                errorMessage = "Couldn't load workout history. " +
                        "Check your connection and tap Retry."
            )
            return
        }

        uiState = uiState.copy(
            entries = result.getOrThrow(),
            historyAvailable = true,
            isLoading = false,
            errorMessage = null
        )
    }

    fun edit(entry: WorkoutEntry) {
        if (!uiState.busy) {
            uiState = uiState.copy(
                editing = entry,
                form = WorkoutForm.from(entry),
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun cancelEdit() {
        if (!uiState.busy) {
            uiState = uiState.copy(
                editing = null,
                form = WorkoutForm(date = uiState.selectedDate),
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun save() {
        if (uiState.busy) return

        val parsed = uiState.form.toEntry(uiState.editing)

        if (parsed.isFailure) {
            uiState = uiState.copy(
                errorMessage = parsed.exceptionOrNull()?.message,
                successMessage = null
            )
            return
        }

        val entry = parsed.getOrThrow()
        val editing = uiState.editing != null
        val date = entry.date

        uiState = uiState.copy(
            isSaving = true,
            errorMessage = null,
            successMessage = null
        )

        viewModelScope.launch {
            val result = if (editing) {
                repository.updateWorkout(entry)
            } else {
                repository.createWorkout(entry).map { Unit }
            }

            if (result.isFailure) {
                uiState = uiState.copy(
                    isSaving = false,
                    errorMessage = "Couldn't save the workout. " +
                            "Your input is kept; please try again."
                )
                return@launch
            }

            // Clear the form without returning to today's date.
            uiState = uiState.copy(
                isSaving = false,
                isLoading = true,
                historyAvailable = false,
                editing = null,
                form = WorkoutForm(date = date),
                successMessage = "Workout saved."
            )

            load(date)
        }
    }

    fun requestDelete(entry: WorkoutEntry) {
        if (!uiState.busy) {
            uiState = uiState.copy(pendingDelete = entry)
        }
    }

    fun dismissDelete() {
        if (!uiState.busy) {
            uiState = uiState.copy(pendingDelete = null)
        }
    }

    fun confirmDelete() {
        if (uiState.busy) return

        val entry = uiState.pendingDelete ?: return
        val date = uiState.selectedDate

        uiState = uiState.copy(
            pendingDelete = null,
            isSaving = true,
            errorMessage = null,
            successMessage = null
        )

        viewModelScope.launch {
            val result = repository.deleteWorkout(entry.id)

            if (result.isFailure) {
                uiState = uiState.copy(
                    isSaving = false,
                    errorMessage = "Couldn't delete this workout. " +
                            "Please refresh and try again."
                )
                return@launch
            }

            val wasEditingDeletedEntry =
                uiState.editing?.id == entry.id

            uiState = uiState.copy(
                isSaving = false,
                isLoading = true,
                historyAvailable = false,
                editing = if (wasEditingDeletedEntry) {
                    null
                } else {
                    uiState.editing
                },
                form = if (wasEditingDeletedEntry) {
                    WorkoutForm(date = date)
                } else {
                    uiState.form
                },
                successMessage = "Workout deleted."
            )

            load(date)
        }
    }
}
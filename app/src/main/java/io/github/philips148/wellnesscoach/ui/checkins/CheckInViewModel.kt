package io.github.philips148.wellnesscoach.ui.checkins

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.philips148.wellnesscoach.data.model.CheckInEntry
import io.github.philips148.wellnesscoach.data.model.TrackingCategories
import io.github.philips148.wellnesscoach.data.user.UserRepository
import io.github.philips148.wellnesscoach.data.wellness.WellnessRepository
import io.github.philips148.wellnesscoach.data.wellness.CheckInValidation
import kotlinx.coroutines.launch
import java.time.LocalDate

data class CheckInUiState(
    val form: CheckInForm = CheckInForm(),
    val selectedCategories: Set<String> = emptySet(),
    val preferencesLoaded: Boolean = false,
    val preferenceError: String? = null,
    val historyError: String? = null,
    val historyAvailable: Boolean = false,
    val entries: List<CheckInEntry> = emptyList(),
    val editing: CheckInEntry? = null,
    val pendingDelete: CheckInEntry? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
) {
    val busy: Boolean get() = isLoading || isSaving

    val selectedDate: String get() = form.date

    // Calculate each average using only recorded ratings.
    val averageMood: Double?
        get() = entries.mapNotNull { it.mood }
            .takeIf { it.isNotEmpty() }
            ?.average()

    val averageStress: Double?
        get() = entries.mapNotNull { it.stressLevel }
            .takeIf { it.isNotEmpty() }
            ?.average()

    val averageEnergy: Double?
        get() = entries.mapNotNull { it.energyLevel }
            .takeIf { it.isNotEmpty() }
            ?.average()
}

class CheckInViewModel(
    private val repository: WellnessRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    var uiState by mutableStateOf(CheckInUiState())
        private set

    init {
        refresh()
    }

    // Update a form field and clear previous messages.
    private fun changeForm(
        update: (CheckInForm) -> CheckInForm
    ) {
        if (uiState.busy) return

        uiState = uiState.copy(
            form = update(uiState.form),
            errorMessage = null,
            successMessage = null
        )
    }

    // Use one date for both logging and viewing check-ins.
    fun onDateChange(value: String) {
        if (uiState.busy || uiState.editing != null) return

        if (!CheckInValidation.validDate(value)) return
        if (LocalDate.parse(value).isAfter(LocalDate.now())) return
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

    fun onStressChange(value: String) =
        changeForm { it.copy(stress = value) }

    fun onMoodChange(value: String) =
        changeForm { it.copy(mood = value) }

    fun onEnergyChange(value: String) =
        changeForm { it.copy(energy = value) }

    // Reload tracking preferences and the selected day's records.
    fun refresh() {
        if (uiState.busy) return

        val date = uiState.selectedDate

        uiState = uiState.copy(
            isLoading = true,
            preferencesLoaded = false,
            historyAvailable = false,
            pendingDelete = null,
            preferenceError = null,
            historyError = null,
            errorMessage = null,
            successMessage = null
        )

        viewModelScope.launch {
            val result = userRepository.getProfile()
            val profile = result.getOrNull()

            uiState = when {
                result.isFailure -> {
                    uiState.copy(
                        preferenceError =
                            "Couldn't load tracking preferences. Check your connection and retry."
                    )
                }

                profile == null -> {
                    uiState.copy(
                        preferenceError =
                            "Complete your profile before recording check-ins."
                    )
                }

                else -> {
                    uiState.copy(
                        preferencesLoaded = true,
                        selectedCategories = profile.selectedCategories
                            .filter {
                                it in setOf(
                                    TrackingCategories.STRESS,
                                    TrackingCategories.MOOD,
                                    TrackingCategories.ENERGY
                                )
                            }
                            .toSet()
                    )
                }
            }

            // History remains accessible if preferences fail to load.
            loadHistory(date)
        }
    }

    // Retrieve all check-ins for the selected date.
    private suspend fun loadHistory(date: String) {
        val result = repository.getCheckIns(
            date,
            date
        )

        uiState = if (result.isSuccess) {
            uiState.copy(
                entries = result.getOrThrow()
                    .sortedByDescending { it.createdAt },
                historyAvailable = true,
                historyError = null,
                isLoading = false
            )
        } else {
            uiState.copy(
                entries = emptyList(),
                historyAvailable = false,
                isLoading = false,
                historyError =
                    "Couldn't load check-in history. Check your connection and retry."
            )
        }
    }

    // Populate the form with an existing check-in.
    fun edit(entry: CheckInEntry) {
        if (uiState.busy || !uiState.preferencesLoaded) return
        if (entry.date != uiState.selectedDate) return

        uiState = uiState.copy(
            editing = entry,
            form = CheckInForm.from(entry),
            errorMessage = null,
            successMessage = null
        )
    }

    fun cancelEdit() {
        if (uiState.busy) return

        uiState = uiState.copy(
            editing = null,
            form = CheckInForm(
                date = uiState.selectedDate
            ),
            errorMessage = null,
            successMessage = null
        )
    }

    // Validate and save the current check-in.
    fun save() {
        if (uiState.busy || !uiState.preferencesLoaded) return

        val parsed = uiState.form.toEntry(
            uiState.selectedCategories,
            uiState.editing
        )

        if (parsed.isFailure) {
            uiState = uiState.copy(
                errorMessage = parsed.exceptionOrNull()?.message,
                successMessage = null
            )
            return
        }

        val entry = parsed.getOrThrow()
        val editing = uiState.editing != null
        val date = uiState.selectedDate

        uiState = uiState.copy(
            isSaving = true,
            errorMessage = null,
            successMessage = null
        )

        viewModelScope.launch {
            val result = if (editing) {
                repository.updateCheckIn(entry)
            } else {
                repository.createCheckIn(entry).map { Unit }
            }

            if (result.isFailure) {
                uiState = uiState.copy(
                    isSaving = false,
                    errorMessage =
                        "Couldn't save this check-in. Your input is kept; please try again."
                )
                return@launch
            }

            // Reset the form without changing the selected date.
            uiState = uiState.copy(
                isSaving = false,
                isLoading = true,
                historyAvailable = false,
                form = CheckInForm(date = date),
                editing = null,
                successMessage = "Check-in saved."
            )

            loadHistory(date)
        }
    }

    fun requestDelete(entry: CheckInEntry) {
        if (uiState.busy || !uiState.historyAvailable) return

        uiState = uiState.copy(
            pendingDelete = entry
        )
    }

    fun dismissDelete() {
        if (uiState.busy) return

        uiState = uiState.copy(
            pendingDelete = null
        )
    }

    // Delete the confirmed entry and reload the same date.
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
            val result = repository.deleteCheckIn(entry.id)

            if (result.isFailure) {
                uiState = uiState.copy(
                    isSaving = false,
                    errorMessage =
                        "Couldn't delete this check-in. Please refresh and try again."
                )
                return@launch
            }

            val deletingEdited =
                uiState.editing?.id == entry.id

            uiState = uiState.copy(
                isSaving = false,
                isLoading = true,
                historyAvailable = false,
                editing = if (deletingEdited) {
                    null
                } else {
                    uiState.editing
                },
                form = if (deletingEdited) {
                    CheckInForm(date = date)
                } else {
                    uiState.form
                },
                successMessage = "Check-in deleted."
            )

            loadHistory(date)
        }
    }
}
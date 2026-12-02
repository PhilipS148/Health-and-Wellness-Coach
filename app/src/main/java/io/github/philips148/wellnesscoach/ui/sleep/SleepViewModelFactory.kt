package io.github.philips148.wellnesscoach.ui.sleep

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import io.github.philips148.wellnesscoach.data.user.UserRepository
import io.github.philips148.wellnesscoach.data.wellness.WellnessRepository

class SleepViewModelFactory(
    private val wellnessRepository: WellnessRepository,
    private val userRepository: UserRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {
        if (modelClass.isAssignableFrom(SleepViewModel::class.java)) {
            return SleepViewModel(
                wellnessRepository,
                userRepository
            ) as T
        }

        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

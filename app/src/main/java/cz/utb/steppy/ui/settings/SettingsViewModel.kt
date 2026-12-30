package cz.utb.steppy.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cz.utb.steppy.SteppyApplication
import cz.utb.steppy.data.Settings
import cz.utb.steppy.data.SettingsRepository
import cz.utb.steppy.data.StepsRepository
import cz.utb.steppy.reminders.Reminder
import cz.utb.steppy.reminders.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val stepsRepository: StepsRepository,
    private val reminderScheduler: ReminderScheduler,
) : ViewModel() {

    /** Null until the settings are loaded. */
    val settings: StateFlow<Settings?> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setDailyGoal(goal: Int) {
        viewModelScope.launch { settingsRepository.setDailyGoal(goal) }
    }

    fun changeDailyGoal(difference: Int) {
        viewModelScope.launch { settingsRepository.changeDailyGoal(difference) }
    }

    fun setReminder(reminder: Reminder, isOn: Boolean) {
        viewModelScope.launch {
            settingsRepository.setReminder(reminder, isOn)
            if (isOn) reminderScheduler.turnOn(reminder) else reminderScheduler.turnOff(reminder)
        }
    }

    fun setTrackingEnabled(isEnabled: Boolean) {
        viewModelScope.launch {
            // The running service notices the change by itself and stops
            if (isEnabled) stepsRepository.resumeTracking() else stepsRepository.stopTracking()
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SteppyApplication
                SettingsViewModel(
                    app.settingsRepository,
                    app.stepsRepository,
                    app.reminderScheduler,
                )
            }
        }
    }
}

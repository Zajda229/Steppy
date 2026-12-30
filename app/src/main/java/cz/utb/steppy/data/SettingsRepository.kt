package cz.utb.steppy.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cz.utb.steppy.reminders.Reminder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

data class Settings(
    val dailyGoal: Int,
    val reminders: Set<Reminder>,
    val isTrackingEnabled: Boolean,
)

class SettingsRepository(private val context: Context) {
    val settings: Flow<Settings> = context.settingsDataStore.data
        .map { preferences ->
            val reminderNames = preferences[REMINDERS].orEmpty()
            Settings(
                dailyGoal = preferences[DAILY_GOAL] ?: DEFAULT_DAILY_GOAL,
                reminders = Reminder.entries.filter { it.name in reminderNames }.toSet(),
                isTrackingEnabled = preferences[TRACKING_ENABLED] ?: true,
            )
        }
        .distinctUntilChanged()

    val dailyGoal: Flow<Int> = settings.map { it.dailyGoal }.distinctUntilChanged()

    suspend fun setDailyGoal(goal: Int) {
        context.settingsDataStore.edit { it[DAILY_GOAL] = goal.coerceIn(GOAL_RANGE) }
    }

    /** Reads and writes at once, so quick taps on the button do not get lost. */
    suspend fun changeDailyGoal(difference: Int) {
        context.settingsDataStore.edit {
            val goal = it[DAILY_GOAL] ?: DEFAULT_DAILY_GOAL
            it[DAILY_GOAL] = (goal + difference).coerceIn(GOAL_RANGE)
        }
    }

    suspend fun setReminder(reminder: Reminder, isOn: Boolean) {
        context.settingsDataStore.edit {
            val names = it[REMINDERS].orEmpty()
            it[REMINDERS] = if (isOn) names + reminder.name else names - reminder.name
        }
    }

    suspend fun setTrackingEnabled(isEnabled: Boolean) {
        context.settingsDataStore.edit { it[TRACKING_ENABLED] = isEnabled }
    }

    companion object {
        val GOAL_RANGE = 1_000..50_000
        private const val DEFAULT_DAILY_GOAL = 10_000
        private val DAILY_GOAL = intPreferencesKey("daily_goal")
        private val REMINDERS = stringSetPreferencesKey("reminders")
        private val TRACKING_ENABLED = booleanPreferencesKey("tracking_enabled")
    }
}

package cz.utb.steppy.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {
    val dailyGoal: Flow<Int> =
        context.settingsDataStore.data.map { it[DAILY_GOAL] ?: DEFAULT_DAILY_GOAL }

    suspend fun setDailyGoal(goal: Int) {
        context.settingsDataStore.edit { it[DAILY_GOAL] = goal }
    }

    private companion object {
        const val DEFAULT_DAILY_GOAL = 10_000
        val DAILY_GOAL = intPreferencesKey("daily_goal")
    }
}

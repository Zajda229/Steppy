package cz.utb.steppy.data

import cz.utb.steppy.data.local.StepsDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.time.LocalDate

data class DaySummary(val date: LocalDate, val steps: Int, val goal: Int) {
    val isGoalMet: Boolean get() = steps >= goal
}

class StepsRepository(
    private val stepsDao: StepsDao,
    private val stepSensor: StepSensor,
    private val settingsRepository: SettingsRepository,
) {
    val isSensorAvailable: Boolean get() = stepSensor.isAvailable

    /** Number of days with the goal met since the app was installed. */
    val goalMetCount: Flow<Int> = stepsDao.observeGoalMetCount()

    /** Always seven days, the last one is [today]. Days without a record have zero steps. */
    fun observeLastWeek(today: LocalDate): Flow<List<DaySummary>> = combine(
        stepsDao.observeDays(from = today.minusDays(6).toString(), to = today.toString()),
        settingsRepository.dailyGoal,
    ) { records, currentGoal ->
        val recordsByDate = records.associateBy { it.date }
        (6L downTo 0L).map { daysAgo ->
            val date = today.minusDays(daysAgo)
            val record = recordsByDate[date.toString()]
            DaySummary(
                date = date,
                steps = record?.steps ?: 0,
                // Past days keep the goal they had, today follows the current setting
                goal = if (record == null || date == today) currentGoal else record.goal,
            )
        }
    }

    /** Saves sensor readings until the calling coroutine is cancelled. */
    suspend fun trackSteps() {
        stepSensor.readings().collect { reading ->
            stepsDao.recordReading(
                date = LocalDate.now().toString(),
                reading = reading,
                goal = settingsRepository.dailyGoal.first(),
            )
        }
    }
}

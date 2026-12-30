package cz.utb.steppy.data

import cz.utb.steppy.data.local.DailySteps
import cz.utb.steppy.data.local.StepsDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class StepsRepository(
    private val stepsDao: StepsDao,
    private val stepSensor: StepSensor,
    private val settingsRepository: SettingsRepository,
) {
    val isSensorAvailable: Boolean get() = stepSensor.isAvailable

    /** Days without any record are missing from the list. */
    fun observeDays(from: LocalDate, to: LocalDate): Flow<List<DailySteps>> =
        stepsDao.observeDays(from.toString(), to.toString())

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

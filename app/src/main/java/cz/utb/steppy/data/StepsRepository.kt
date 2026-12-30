package cz.utb.steppy.data

import cz.utb.steppy.data.local.DailySteps
import cz.utb.steppy.data.local.HourlyActivity
import cz.utb.steppy.data.local.StepsDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

data class DaySummary(val date: LocalDate, val steps: Int, val goal: Int) {
    val isGoalMet: Boolean get() = steps >= goal
}

class StepsRepository(
    private val stepsDao: StepsDao,
    stepSensor: StepSensor,
    altitudeSensor: AltitudeSensor,
    private val settingsRepository: SettingsRepository,
) {
    val isSensorAvailable: Boolean = stepSensor.isAvailable
    val hasBarometer: Boolean = altitudeSensor.isAvailable

    /** Always seven days, the last one is [today]. Days without a record have zero steps. */
    fun observeLastWeek(today: LocalDate): Flow<List<DaySummary>> {
        val from = today.minusDays(6)
        return combine(
            stepsDao.observeDays(from = from.toString(), to = today.toString()),
            settingsRepository.dailyGoal,
        ) { records, currentGoal -> fillGaps(records, from, today, currentGoal) }
    }

    /** Every day since the first record until [today]. Contains only today when there is no record. */
    fun observeAllDays(today: LocalDate): Flow<List<DaySummary>> = combine(
        stepsDao.observeDaysUntil(today.toString()),
        settingsRepository.dailyGoal,
    ) { records, currentGoal ->
        val from = records.firstOrNull()?.let { LocalDate.parse(it.date) } ?: today
        fillGaps(records, from, today, currentGoal)
    }

    private fun fillGaps(
        records: List<DailySteps>,
        from: LocalDate,
        today: LocalDate,
        currentGoal: Int,
    ): List<DaySummary> {
        val recordsByDate = records.associateBy { it.date }
        return generateSequence(from) { it.plusDays(1) }
            .takeWhile { it <= today }
            .map { date ->
                val record = recordsByDate[date.toString()]
                DaySummary(
                    date = date,
                    steps = record?.steps ?: 0,
                    // Past days keep the goal they had, today follows the current setting
                    goal = if (record == null || date == today) currentGoal else record.goal,
                )
            }
            .toList()
    }

    /** Hours without any activity are missing from the list. */
    fun observeHours(from: LocalDate, to: LocalDate): Flow<List<HourlyActivity>> =
        stepsDao.observeHours(from.toString(), to.toString())

    /** Steps made while the counting was off are not added, the next reading only sets the start. */
    suspend fun resumeTracking() {
        stepsDao.deleteSensorState()
        settingsRepository.setTrackingEnabled(true)
    }

    suspend fun stopTracking() = settingsRepository.setTrackingEnabled(false)

    suspend fun recordReading(reading: StepReading, isFirst: Boolean) {
        val time = Instant.ofEpochMilli(reading.timeMillis).atZone(ZoneId.systemDefault())
        stepsDao.recordReading(
            date = time.toLocalDate().toString(),
            hour = time.hour,
            reading = reading.total,
            readAt = reading.timeMillis,
            goal = settingsRepository.dailyGoal.first(),
            isFirst = isFirst,
        )
    }

    suspend fun recordClimb(ascentMeters: Float, descentMeters: Float) {
        val now = LocalDateTime.now()
        stepsDao.recordClimb(now.toLocalDate().toString(), now.hour, ascentMeters, descentMeters)
    }
}

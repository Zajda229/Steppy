package cz.utb.steppy.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** A longer pause between two readings is not counted as walking. */
private const val MAX_WALKING_GAP_MS = 10_000L

/** After a longer break it is not known in which hour the missed steps were made. */
private const val MAX_KNOWN_HOUR_GAP_MS = 10 * 60_000L

@Dao
interface StepsDao {
    @Query("SELECT * FROM daily_steps WHERE date BETWEEN :from AND :to ORDER BY date")
    fun observeDays(from: String, to: String): Flow<List<DailySteps>>

    @Query("SELECT * FROM daily_steps WHERE date <= :to ORDER BY date")
    fun observeDaysUntil(to: String): Flow<List<DailySteps>>

    @Query("SELECT * FROM hourly_activity WHERE date BETWEEN :from AND :to ORDER BY date, hour")
    fun observeHours(from: String, to: String): Flow<List<HourlyActivity>>

    @Query("SELECT * FROM daily_steps WHERE date = :date")
    suspend fun getDay(date: String): DailySteps?

    @Query("SELECT * FROM hourly_activity WHERE date = :date AND hour = :hour")
    suspend fun getHour(date: String, hour: Int): HourlyActivity?

    @Query("SELECT * FROM sensor_state WHERE id = 0")
    suspend fun getSensorState(): SensorState?

    @Query("DELETE FROM sensor_state")
    suspend fun deleteSensorState()

    @Upsert
    suspend fun saveDay(day: DailySteps)

    @Upsert
    suspend fun saveHour(hour: HourlyActivity)

    @Upsert
    suspend fun saveSensorState(state: SensorState)

    /**
     * Converts the sensor value (total since the last reboot) to an increment and saves it.
     * Runs in one transaction, so no steps are lost or counted twice if the app is killed.
     *
     * @param isFirst true for the first reading after the tracking started. It contains steps made
     * while the tracking was off. They belong to the day, but not to any hour.
     */
    @Transaction
    suspend fun recordReading(
        date: String,
        hour: Int,
        reading: Long,
        readAt: Long,
        goal: Int,
        isFirst: Boolean,
    ) {
        val last = getSensorState()
        val increment = when {
            last == null -> 0 // First reading ever, older steps do not belong to the app
            reading < last.lastReading -> reading // The phone was rebooted, the counter started from zero
            else -> reading - last.lastReading
        }.toInt()
        val gap = readAt - (last?.lastReadAt ?: 0)

        saveDay(DailySteps(date, (getDay(date)?.steps ?: 0) + increment, goal))
        if (increment > 0 && (!isFirst || gap <= MAX_KNOWN_HOUR_GAP_MS)) {
            val activity = getHour(date, hour) ?: HourlyActivity(date, hour)
            val walkingTime = if (gap in 0..MAX_WALKING_GAP_MS) gap else 0
            saveHour(
                activity.copy(
                    steps = activity.steps + increment,
                    activeMillis = activity.activeMillis + walkingTime,
                ),
            )
        }
        saveSensorState(SensorState(lastReading = reading, lastReadAt = readAt))
    }

    @Transaction
    suspend fun recordClimb(date: String, hour: Int, ascentMeters: Float, descentMeters: Float) {
        val activity = getHour(date, hour) ?: HourlyActivity(date, hour)
        saveHour(
            activity.copy(
                ascentMeters = activity.ascentMeters + ascentMeters,
                descentMeters = activity.descentMeters + descentMeters,
            ),
        )
    }
}

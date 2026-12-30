package cz.utb.steppy.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface StepsDao {
    @Query("SELECT * FROM daily_steps WHERE date BETWEEN :from AND :to ORDER BY date")
    fun observeDays(from: String, to: String): Flow<List<DailySteps>>

    @Query("SELECT COUNT(*) FROM daily_steps WHERE steps >= goal")
    fun observeGoalMetCount(): Flow<Int>

    @Query("SELECT * FROM daily_steps WHERE date = :date")
    suspend fun getDay(date: String): DailySteps?

    @Query("SELECT * FROM sensor_state WHERE id = 0")
    suspend fun getSensorState(): SensorState?

    @Upsert
    suspend fun saveDay(day: DailySteps)

    @Upsert
    suspend fun saveSensorState(state: SensorState)

    /**
     * Converts the sensor value (total since the last reboot) to an increment and adds it to [date].
     * Runs in one transaction, so no steps are lost or counted twice if the app is killed.
     */
    @Transaction
    suspend fun recordReading(date: String, reading: Long, goal: Int) {
        val last = getSensorState()?.lastReading
        val increment = when {
            last == null -> 0 // First reading ever, older steps do not belong to the app
            reading < last -> reading // The phone was rebooted and the counter started from zero
            else -> reading - last
        }
        val steps = (getDay(date)?.steps ?: 0) + increment.toInt()
        saveDay(DailySteps(date, steps, goal))
        saveSensorState(SensorState(lastReading = reading))
    }
}

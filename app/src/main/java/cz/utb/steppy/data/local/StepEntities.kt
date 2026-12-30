package cz.utb.steppy.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Steps walked in one day. The goal is stored too, so changing it later does not rewrite history. */
@Entity(tableName = "daily_steps")
data class DailySteps(
    /** ISO date, for example 2026-12-30. Sorting by text equals sorting by date. */
    @PrimaryKey val date: String,
    val steps: Int,
    val goal: Int,
)

/** Activity in one hour. Its steps may add up to less than the whole day, see StepsDao. */
@Entity(tableName = "hourly_activity", primaryKeys = ["date", "hour"])
data class HourlyActivity(
    val date: String,
    /** 0 to 23 */
    val hour: Int,
    val steps: Int = 0,
    val activeMillis: Long = 0,
    val ascentMeters: Float = 0f,
    val descentMeters: Float = 0f,
)

/** Last raw value of the step counter. The table always has at most one row. */
@Entity(tableName = "sensor_state")
data class SensorState(
    @PrimaryKey val id: Int = 0,
    val lastReading: Long,
    /** Time of the last reading in milliseconds since 1970. */
    @ColumnInfo(defaultValue = "0") val lastReadAt: Long,
)

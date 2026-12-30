package cz.utb.steppy.data.local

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

/** Last raw value of the step counter. The table always has at most one row. */
@Entity(tableName = "sensor_state")
data class SensorState(
    @PrimaryKey val id: Int = 0,
    val lastReading: Long,
)

package cz.utb.steppy.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorManager
import android.os.SystemClock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** @property total number of steps since the last reboot of the phone */
data class StepReading(val total: Long, val timeMillis: Long)

/** Wraps the hardware step counter. */
class StepSensor(context: Context) {
    private val sensorManager = context.getSystemService(SensorManager::class.java)

    // The wake-up variant reports steps even when the phone sleeps, but not every phone has it
    private val sensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER, true)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    val isAvailable: Boolean = sensor != null

    /** Listens only while collected. */
    fun readings(): Flow<StepReading> =
        sensorManager.events(sensor, SensorManager.SENSOR_DELAY_NORMAL)
            .map { StepReading(it.values[0].toLong(), it.wallClockTime()) }

    /** A sleeping phone delivers events late, their own timestamp says when the steps were made. */
    private fun SensorEvent.wallClockTime(): Long {
        val now = System.currentTimeMillis()
        val ageMillis = (SystemClock.elapsedRealtimeNanos() - timestamp) / 1_000_000
        // Some phones report wrong timestamps, these are ignored
        return if (ageMillis in 0..MAX_EVENT_AGE_MS) now - ageMillis else now
    }

    private companion object {
        const val MAX_EVENT_AGE_MS = 3_600_000L
    }
}

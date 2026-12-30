package cz.utb.steppy.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Wraps the barometer. */
class AltitudeSensor(context: Context) {
    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val sensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE)

    val isAvailable: Boolean = sensor != null

    /**
     * Emits altitude in meters about once per second. The absolute value is wrong, because it
     * depends on weather, but its changes are accurate enough to recognize one floor.
     */
    fun altitudes(): Flow<Float> = sensorManager.events(sensor, SAMPLING_PERIOD_US).map {
        SensorManager.getAltitude(SensorManager.PRESSURE_STANDARD_ATMOSPHERE, it.values[0])
    }

    private companion object {
        const val SAMPLING_PERIOD_US = 1_000_000
    }
}

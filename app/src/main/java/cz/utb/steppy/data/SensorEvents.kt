package cz.utb.steppy.data

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Turns the listener API to a flow. Emits nothing when the phone does not have the [sensor]. */
internal fun SensorManager.events(sensor: Sensor?, samplingPeriodUs: Int): Flow<SensorEvent> =
    callbackFlow {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                trySend(event)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensor != null) registerListener(listener, sensor, samplingPeriodUs)
        awaitClose { unregisterListener(listener) }
    }

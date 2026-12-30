package cz.utb.steppy.tracking

import android.content.Context
import android.os.PowerManager
import android.os.SystemClock
import cz.utb.steppy.data.AltitudeSensor
import cz.utb.steppy.data.StepReading
import cz.utb.steppy.data.StepSensor
import cz.utb.steppy.data.StepsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max

/** Reads the sensors and saves steps and climbs. */
class ActivityTracker(
    context: Context,
    private val stepSensor: StepSensor,
    private val altitudeSensor: AltitudeSensor,
    private val stepsRepository: StepsRepository,
) {
    private val wakeLock = context.getSystemService(PowerManager::class.java)
        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "steppy:climb")
        .apply { setReferenceCounted(false) }

    /** Runs until the calling coroutine is cancelled. */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun track() = coroutineScope {
        // Keeps only the latest reading. The counter is cumulative, so no steps get lost.
        val latest = MutableStateFlow<StepReading?>(null)

        launch { stepSensor.readings().collect { latest.value = it } }

        launch {
            var isFirst = true
            latest.filterNotNull().collect { reading ->
                stepsRepository.recordReading(reading, isFirst)
                isFirst = false
                delay(SAVE_INTERVAL_MS) // Every single step does not have to be written separately
            }
        }

        if (altitudeSensor.isAvailable) {
            launch {
                // The barometer is on only while walking, otherwise it would drain the battery
                latest.filterNotNull()
                    .transformLatest {
                        emit(true)
                        delay(WALK_END_MS)
                        emit(false)
                    }
                    .distinctUntilChanged()
                    .collectLatest { isWalking -> if (isWalking) measureClimbs(latest) }
            }
        }
    }

    private suspend fun measureClimbs(latest: MutableStateFlow<StepReading?>) {
        val counter = ClimbCounter()
        fun steps() = latest.value?.total ?: 0

        // Without the lock a phone in a pocket would fall asleep and the barometer would stop
        wakeLock.acquire(MAX_WALK_MS)
        try {
            altitudeSensor.altitudes().collect { altitude ->
                saveClimb(counter.add(SystemClock.elapsedRealtime(), altitude, steps()))
            }
        } finally {
            withContext(NonCancellable) { saveClimb(counter.finish(steps())) }
            if (wakeLock.isHeld) wakeLock.release()
        }
    }

    private suspend fun saveClimb(climb: ClimbMeters) {
        if (climb == 0f) return
        stepsRepository.recordClimb(ascentMeters = max(climb, 0f), descentMeters = max(-climb, 0f))
    }

    private companion object {
        const val SAVE_INTERVAL_MS = 2_000L
        const val WALK_END_MS = 30_000L
        const val MAX_WALK_MS = 3 * 60 * 60_000L
    }
}

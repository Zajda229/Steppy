package cz.utb.steppy.tracking

import kotlin.math.abs
import kotlin.math.sign

/** Positive values are meters up, negative values are meters down. */
typealias ClimbMeters = Float

/**
 * Finds climbs on foot in a noisy sequence of altitudes.
 *
 * - The first two meters in a new direction must be reached before anything is counted. This
 *   filters out sensor noise.
 * - A climb needs enough steps and must not be too fast. This filters out elevators and cars.
 * - A level that has not changed for two minutes becomes the new starting point. This filters out
 *   slow changes of pressure caused by weather.
 */
class ClimbCounter {
    private class Sample(val time: Long, val altitude: Float, val steps: Long)

    /** The step counter is late by several seconds, so altitudes wait here for their steps. */
    private val waiting = ArrayDeque<Sample>()
    private var smoothed: Float? = null
    private var lastTime = Long.MIN_VALUE

    private var anchor: Float? = null
    private var anchorTime = 0L

    /** Time and steps when the altitude was last seen close to the anchor. */
    private var levelTime = 0L
    private var levelSteps = 0L
    private var blockedSince: Long? = null

    /** 1 when going up, -1 when going down, 0 when not known. */
    private var direction = 0f

    /**
     * @param time milliseconds from any fixed point
     * @param steps current value of the step counter
     * @return newly confirmed climb, 0 when there is none
     */
    fun add(time: Long, altitude: Float, steps: Long): ClimbMeters {
        if (lastTime != Long.MIN_VALUE && time - lastTime < MIN_SAMPLE_INTERVAL_MS) return 0f
        lastTime = time
        val previous = smoothed ?: altitude
        val current = previous + SMOOTHING * (altitude - previous)
        smoothed = current
        waiting.addLast(Sample(time, current, steps))

        var climb = 0f
        while (waiting.first().time <= time - STEP_DELAY_MS) {
            climb += process(waiting.removeFirst(), steps)
        }
        return climb
    }

    /** Processes the last samples when walking ends. */
    fun finish(steps: Long): ClimbMeters {
        var climb = 0f
        while (waiting.isNotEmpty()) climb += process(waiting.removeFirst(), steps)
        return climb
    }

    /** @param steps newer value than the one in the [sample], it contains the late steps too */
    private fun process(sample: Sample, steps: Long): ClimbMeters {
        val difference = sample.altitude - (anchor ?: sample.altitude.also { reset(sample) })
        val continues = difference * direction > 0
        if (!continues && abs(difference) < MIN_CLIMB_METERS) {
            when {
                sample.time - anchorTime > LEVEL_TIME_MS -> reset(sample)
                abs(difference) < LEVEL_METERS -> {
                    levelTime = sample.time
                    levelSteps = sample.steps
                }
            }
            return 0f
        }

        val seconds = (sample.time - levelTime) / 1000f
        if (abs(difference) > seconds * MAX_METERS_PER_SECOND) {
            reset(sample)
            return 0f
        }
        if (abs(difference) > (steps - levelSteps) * MAX_METERS_PER_STEP) {
            // The missing steps may still come
            val blockedFrom = blockedSince ?: sample.time.also { blockedSince = it }
            if (sample.time - blockedFrom > STEP_DELAY_MS) reset(sample)
            return 0f
        }
        reset(sample)
        direction = sign(difference)
        return difference
    }

    private fun reset(sample: Sample) {
        anchor = sample.altitude
        anchorTime = sample.time
        levelTime = sample.time
        levelSteps = sample.steps
        blockedSince = null
        direction = 0f
    }

    private companion object {
        const val MIN_SAMPLE_INTERVAL_MS = 900L
        const val SMOOTHING = 0.4f
        const val STEP_DELAY_MS = 10_000L
        const val LEVEL_TIME_MS = 120_000L
        const val LEVEL_METERS = 0.5f
        const val MIN_CLIMB_METERS = 2f

        /** One stair is about 0.17 m, this allows taking two at once. */
        const val MAX_METERS_PER_STEP = 0.4f

        /** Stairs are about 0.3 m/s, elevators usually 1 m/s and more. */
        const val MAX_METERS_PER_SECOND = 0.65f
    }
}

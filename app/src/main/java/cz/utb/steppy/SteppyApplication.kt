package cz.utb.steppy

import android.app.Application
import cz.utb.steppy.data.AltitudeSensor
import cz.utb.steppy.data.QuoteRepository
import cz.utb.steppy.data.SettingsRepository
import cz.utb.steppy.data.StepSensor
import cz.utb.steppy.data.StepsRepository
import cz.utb.steppy.data.local.SteppyDatabase
import cz.utb.steppy.reminders.ReminderScheduler
import cz.utb.steppy.tracking.ActivityTracker

/** Creates the data layer once and shares it with all ViewModels and the tracking service. */
class SteppyApplication : Application() {
    private val stepSensor by lazy { StepSensor(this) }
    private val altitudeSensor by lazy { AltitudeSensor(this) }

    val settingsRepository by lazy { SettingsRepository(this) }
    val reminderScheduler by lazy { ReminderScheduler(this) }
    val quoteRepository by lazy { QuoteRepository(this) }
    val stepsRepository by lazy {
        StepsRepository(
            stepsDao = SteppyDatabase.create(this).stepsDao(),
            stepSensor = stepSensor,
            altitudeSensor = altitudeSensor,
            settingsRepository = settingsRepository,
        )
    }
    val activityTracker by lazy {
        ActivityTracker(this, stepSensor, altitudeSensor, stepsRepository)
    }
}

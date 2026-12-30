package cz.utb.steppy

import android.app.Application
import cz.utb.steppy.data.QuoteRepository
import cz.utb.steppy.data.SettingsRepository
import cz.utb.steppy.data.StepSensor
import cz.utb.steppy.data.StepsRepository
import cz.utb.steppy.data.local.SteppyDatabase

/** Creates the data layer once and shares it with all ViewModels. */
class SteppyApplication : Application() {
    val settingsRepository by lazy { SettingsRepository(this) }
    val quoteRepository by lazy { QuoteRepository(this) }
    val stepsRepository by lazy {
        StepsRepository(
            stepsDao = SteppyDatabase.create(this).stepsDao(),
            stepSensor = StepSensor(this),
            settingsRepository = settingsRepository,
        )
    }
}

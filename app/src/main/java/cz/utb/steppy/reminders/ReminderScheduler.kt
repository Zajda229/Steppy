package cz.utb.steppy.reminders

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.time.ZonedDateTime

/**
 * Plans reminders with WorkManager, which keeps them after a reboot.
 *
 * Every run plans the next one. Unlike periodic work, this keeps the right hour when the clock
 * changes to summer time or the user travels to another time zone.
 */
class ReminderScheduler(private val context: Context) {

    fun turnOn(reminder: Reminder) = schedule(reminder, ExistingWorkPolicy.REPLACE)

    fun turnOff(reminder: Reminder) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(reminder))
    }

    /** Called by the running work, which would be cancelled by REPLACE. */
    fun scheduleNext(reminder: Reminder) = schedule(reminder, ExistingWorkPolicy.APPEND_OR_REPLACE)

    private fun schedule(reminder: Reminder, policy: ExistingWorkPolicy) {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(reminder.delayFrom(ZonedDateTime.now()))
            .setInputData(workDataOf(ReminderWorker.KEY_REMINDER to reminder.name))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(workName(reminder), policy, request)
    }

    private fun workName(reminder: Reminder) = "reminder_${reminder.name}"
}

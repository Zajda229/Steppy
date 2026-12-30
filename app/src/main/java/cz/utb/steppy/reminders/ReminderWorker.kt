package cz.utb.steppy.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cz.utb.steppy.MainActivity
import cz.utb.steppy.R
import cz.utb.steppy.SteppyApplication
import cz.utb.steppy.data.DaySummary
import cz.utb.steppy.ui.formatNumber
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime

/** Shows one reminder and plans the same one for the next day. */
class ReminderWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        val name = inputData.getString(KEY_REMINDER)
        val reminder = Reminder.entries.find { it.name == name } ?: return Result.failure()
        val app = applicationContext as SteppyApplication
        val settings = app.settingsRepository.settings.first()
        if (reminder !in settings.reminders) return Result.success()

        app.reminderScheduler.scheduleNext(reminder)
        // Without counting the number of steps would not be true
        if (settings.isTrackingEnabled && reminder.isCurrent(LocalTime.now())) {
            show(reminder, app.stepsRepository.observeLastWeek(LocalDate.now()).first().last())
        }
        return Result.success()
    }

    private fun show(reminder: Reminder, today: DaySummary) {
        val context = applicationContext
        val steps = context.formatNumber(today.steps)
        val goal = context.formatNumber(today.goal)
        val remaining = today.goal - today.steps

        val title = when {
            reminder == Reminder.Evening -> context.getString(R.string.reminder_evening_title)
            today.isGoalMet -> context.getString(R.string.goal_met)
            else -> context.resources.getQuantityString(
                R.plurals.steps_remaining,
                remaining,
                context.formatNumber(remaining),
            )
        }
        val text = if (reminder == Reminder.Evening && today.isGoalMet) {
            context.getString(R.string.reminder_evening_goal_met, steps, goal)
        } else {
            context.getString(R.string.tracking_steps, steps, goal)
        }

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        manager.notify(
            FIRST_NOTIFICATION_ID + reminder.ordinal,
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_nav_today)
                .setColor(context.getColor(R.color.brand_green))
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(openApp)
                .setAutoCancel(true)
                .build(),
        )
    }

    companion object {
        const val KEY_REMINDER = "reminder"
        private const val CHANNEL_ID = "reminders"

        // Number 1 belongs to the notification of the tracking service
        private const val FIRST_NOTIFICATION_ID = 2
    }
}

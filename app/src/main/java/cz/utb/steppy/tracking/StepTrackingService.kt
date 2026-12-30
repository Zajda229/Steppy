package cz.utb.steppy.tracking

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import cz.utb.steppy.MainActivity
import cz.utb.steppy.R
import cz.utb.steppy.SteppyApplication
import cz.utb.steppy.data.DaySummary
import cz.utb.steppy.data.currentDate
import cz.utb.steppy.ui.formatNumber
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Foreground service that counts steps all day, even when the app is closed. */
class StepTrackingService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var isTracking = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!enterForeground()) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!isTracking) {
            isTracking = true
            val app = application as SteppyApplication
            scope.launch { app.activityTracker.track() }
            scope.launch { updateNotification(app) }
            scope.launch { stopWhenDisabled(app) }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    /** Android refuses the service when the user takes the permission away in the meantime. */
    private fun enterForeground(): Boolean = try {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH
        } else {
            0
        }
        createChannel()
        ServiceCompat.startForeground(this, NOTIFICATION_ID, createNotification(null), type)
        true
    } catch (_: SecurityException) {
        false
    } catch (_: IllegalStateException) {
        false
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun updateNotification(app: SteppyApplication) {
        val manager = getSystemService(NotificationManager::class.java)
        currentDate()
            .flatMapLatest { app.stepsRepository.observeLastWeek(it) }
            .map { it.last() }
            .conflate()
            .collect { today ->
                manager.notify(NOTIFICATION_ID, createNotification(today))
                delay(NOTIFICATION_INTERVAL_MS)
            }
    }

    private suspend fun stopWhenDisabled(app: SteppyApplication) {
        app.settingsRepository.settings.first { !it.isTrackingEnabled }
        stopSelf()
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.tracking_channel),
            NotificationManager.IMPORTANCE_LOW,
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun createNotification(today: DaySummary?): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val text = if (today == null) {
            getString(R.string.tracking_starting)
        } else {
            getString(
                R.string.tracking_steps,
                formatNumber(today.steps),
                formatNumber(today.goal),
            )
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_nav_today)
            .setColor(getColor(R.color.brand_green))
            .setContentTitle(getString(R.string.tracking_title))
            .setContentText(text)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "step_tracking"
        private const val NOTIFICATION_ID = 1
        private const val NOTIFICATION_INTERVAL_MS = 10_000L

        /** Does nothing when the service already runs or steps must not be counted. */
        suspend fun startIfEnabled(context: Context) {
            val app = context.applicationContext as SteppyApplication
            if (!app.stepsRepository.isSensorAvailable || !context.canCountSteps()) return
            if (!app.settingsRepository.settings.first().isTrackingEnabled) return
            ContextCompat.startForegroundService(
                context,
                Intent(context, StepTrackingService::class.java),
            )
        }
    }
}

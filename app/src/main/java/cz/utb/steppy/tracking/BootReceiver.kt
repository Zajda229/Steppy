package cz.utb.steppy.tracking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Starts counting again after the phone is rebooted or the app is updated. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            // Settings are read from a file, so the receiver has to stay alive a little longer
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.Default).launch {
                try {
                    StepTrackingService.startIfEnabled(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}

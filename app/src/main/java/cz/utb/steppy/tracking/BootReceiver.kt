package cz.utb.steppy.tracking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Starts counting again after the phone is rebooted or the app is updated. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            StepTrackingService.start(context)
        }
    }
}

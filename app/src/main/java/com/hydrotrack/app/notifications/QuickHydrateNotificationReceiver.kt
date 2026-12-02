package com.hydrotrack.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.hydrotrack.app.HydroTrackApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class QuickHydrateNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_QUICK_ADD_WATER) return

        val volumeMl = intent.getIntExtra(EXTRA_VOLUME_ML, 250).coerceAtLeast(1)
        val notificationId = intent.getIntExtra(
            EXTRA_NOTIFICATION_ID,
            HydrationNotificationHelper.NOTIFICATION_ID_REMINDER
        )

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val repository = (appContext as HydroTrackApp).container.repository

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                repository.logQuickWaterIntake(volumeMl = volumeMl)
                NotificationManagerCompat.from(appContext).cancel(notificationId)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_QUICK_ADD_WATER = "com.hydrotrack.app.action.QUICK_ADD_WATER"
        const val EXTRA_VOLUME_ML = "extra_volume_ml"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}

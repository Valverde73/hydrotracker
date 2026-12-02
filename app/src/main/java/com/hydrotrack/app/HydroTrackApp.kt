package com.hydrotrack.app

import android.app.Application
import com.hydrotrack.app.notifications.HydrationNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class HydroTrackApp : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        HydrationNotificationHelper.ensureNotificationChannel(this)
        appScope.launch {
            val prefs = container.repository.userPreferencesFlow.first()
            container.syncReminderSchedule(prefs.notificationsEnabled)
        }
    }
}

package com.hydrotrack.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.hydrotrack.app.HydroTrackApp
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class HydrationReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as HydroTrackApp).container
        val repository = container.repository
        val shouldSendReminder = container.shouldSendHydrationReminderUseCase

        val today = LocalDate.now()
        val nowMillis = System.currentTimeMillis()
        val prefs = repository.userPreferencesFlow.first()
        val snapshot = repository.getTodayWidgetSnapshot(today)
        val lastIntakeMillis = repository.getLastIntakeTimestampForDate(today)
        val lastReminderSentMillis = repository.getLastReminderSentMillis()

        val shouldNotify = shouldSendReminder(
            notificationsEnabled = prefs.notificationsEnabled,
            startTimeStr = prefs.notificationStartTime,
            endTimeStr = prefs.notificationEndTime,
            intervalMinutes = prefs.notificationIntervalMinutes,
            todayEffectiveHydrationMl = snapshot.effectiveHydrationMl,
            todayTargetMl = snapshot.targetMl,
            lastIntakeTimestampMillis = lastIntakeMillis,
            lastReminderSentMillis = lastReminderSentMillis,
            nowMillis = nowMillis
        )

        if (shouldNotify) {
            val sent = HydrationNotificationHelper.showHydrationNotification(
                context = applicationContext,
                effectiveMl = snapshot.effectiveHydrationMl,
                targetMl = snapshot.targetMl,
                isTest = false
            )
            if (sent) {
                repository.recordReminderSent(nowMillis)
            }
        }

        return Result.success()
    }
}

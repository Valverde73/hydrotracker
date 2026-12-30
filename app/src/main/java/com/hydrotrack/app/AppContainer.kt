package com.hydrotrack.app

import android.content.Context
import androidx.room.Room
import com.hydrotrack.app.data.datastore.UserPreferencesDataStore
import com.hydrotrack.app.data.local.HydroTrackDatabase
import com.hydrotrack.app.data.repository.HydroTrackRepository
import com.hydrotrack.app.domain.usecase.CalculateDailyGoalUseCase
import com.hydrotrack.app.domain.usecase.CalculateHydrationUseCase
import com.hydrotrack.app.domain.usecase.CalculateStreakUseCase
import com.hydrotrack.app.domain.usecase.ShouldSendHydrationReminderUseCase
import com.hydrotrack.app.notifications.HydrationNotificationHelper
import com.hydrotrack.app.notifications.HydrationReminderScheduler
import com.hydrotrack.app.update.ApkInstaller
import com.hydrotrack.app.update.GitHubReleaseClient
import com.hydrotrack.app.widget.WidgetUpdater
import java.io.File

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    private val database: HydroTrackDatabase by lazy {
        Room.databaseBuilder(
            appContext,
            HydroTrackDatabase::class.java,
            "hydrotrack.db"
        ).build()
    }

    private val preferencesDataStore: UserPreferencesDataStore by lazy {
        UserPreferencesDataStore(appContext)
    }

    val calculateDailyGoalUseCase = CalculateDailyGoalUseCase()
    val calculateHydrationUseCase = CalculateHydrationUseCase()
    val calculateStreakUseCase = CalculateStreakUseCase()
    val shouldSendHydrationReminderUseCase = ShouldSendHydrationReminderUseCase()
    val gitHubReleaseClient = GitHubReleaseClient()

    val repository: HydroTrackRepository by lazy {
        HydroTrackRepository(
            preferencesDataStore = preferencesDataStore,
            dailyGoalDao = database.dailyGoalDao(),
            intakeLogDao = database.intakeLogDao(),
            drinkPresetDao = database.drinkPresetDao(),
            calculateDailyGoal = calculateDailyGoalUseCase,
            calculateHydration = calculateHydrationUseCase,
            calculateStreak = calculateStreakUseCase,
            onHydrationDataChanged = {
                runCatching {
                    WidgetUpdater.updateAllWidgets(appContext)
                }
            }
        )
    }

    fun syncReminderSchedule(enabled: Boolean) {
        HydrationReminderScheduler.syncSchedule(appContext, enabled)
    }

    fun sendTestNotification(effectiveMl: Int, targetMl: Int): Boolean {
        return HydrationNotificationHelper.showHydrationNotification(
            context = appContext,
            effectiveMl = effectiveMl,
            targetMl = targetMl,
            isTest = true
        )
    }

    suspend fun refreshAllWidgets() {
        WidgetUpdater.updateAllWidgets(appContext)
    }

    fun updateApkDestinationFile(fileName: String): File {
        return ApkInstaller.getApkFile(appContext, fileName)
    }
}

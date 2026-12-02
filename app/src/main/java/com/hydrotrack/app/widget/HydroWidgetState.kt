package com.hydrotrack.app.widget

import android.content.Context
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.hydrotrack.app.HydroTrackApp
import com.hydrotrack.app.domain.model.WidgetHydrationSnapshot

object HydroWidgetKeys {
    val DATE = stringPreferencesKey("widget_date")
    val EFFECTIVE_ML = intPreferencesKey("widget_effective_ml")
    val TOTAL_ML = intPreferencesKey("widget_total_ml")
    val TARGET_ML = intPreferencesKey("widget_target_ml")
    val STREAK_DAYS = intPreferencesKey("widget_streak_days")
    val UPDATED_AT = longPreferencesKey("widget_updated_at")

    val PARAM_VOLUME_ML = ActionParameters.Key<Int>("water_volume_ml")
}

object HydroWidgetUpdater {

    suspend fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        val repository = (appContext as HydroTrackApp).container.repository
        val snapshot: WidgetHydrationSnapshot = repository.getTodayWidgetSnapshot()
        val glanceManager = GlanceAppWidgetManager(appContext)
        val glanceIds = glanceManager.getGlanceIds(HydroWidget::class.java)

        val now = System.currentTimeMillis()
        glanceIds.forEach { glanceId ->
            updateAppWidgetState(
                context = appContext,
                definition = PreferencesGlanceStateDefinition,
                glanceId = glanceId
            ) { prefs ->
                prefs.toMutablePreferences().apply {
                    this[HydroWidgetKeys.DATE] = snapshot.dateKey
                    this[HydroWidgetKeys.EFFECTIVE_ML] = snapshot.effectiveHydrationMl
                    this[HydroWidgetKeys.TOTAL_ML] = snapshot.totalVolumeMl
                    this[HydroWidgetKeys.TARGET_ML] = snapshot.targetMl
                    this[HydroWidgetKeys.STREAK_DAYS] = snapshot.streakDays
                    this[HydroWidgetKeys.UPDATED_AT] = now
                }
            }
        }
        HydroWidget().updateAll(appContext)
    }
}

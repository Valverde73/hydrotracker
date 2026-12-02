package com.hydrotrack.app.widget

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.hydrotrack.app.HydroTrackApp
import com.hydrotrack.app.domain.model.WidgetHydrationSnapshot
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

object HydroWidgetKeys {
    val DATE = stringPreferencesKey("widget_date")
    val EFFECTIVE_ML = intPreferencesKey("widget_effective_ml")
    val TOTAL_ML = intPreferencesKey("widget_total_ml")
    val TARGET_ML = intPreferencesKey("widget_target_ml")
    val STREAK_DAYS = intPreferencesKey("widget_streak_days")
    val PRESETS_JSON = stringPreferencesKey("widget_presets_json")
    val UPDATED_AT = longPreferencesKey("widget_updated_at")

    val PARAM_PRESET_ID = ActionParameters.Key<Long>("preset_id")

    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun resolveSnapshot(
        prefs: Preferences,
        fallback: WidgetHydrationSnapshot
    ): WidgetHydrationSnapshot {
        val todayKey = LocalDate.now().toString()
        val isToday = prefs[DATE] == todayKey

        val effectiveMl = if (isToday) {
            prefs[EFFECTIVE_ML] ?: fallback.effectiveHydrationMl
        } else {
            fallback.effectiveHydrationMl
        }
        val totalMl = if (isToday) {
            prefs[TOTAL_ML] ?: fallback.totalVolumeMl
        } else {
            fallback.totalVolumeMl
        }
        val targetMl = if (isToday) {
            prefs[TARGET_ML] ?: fallback.targetMl
        } else {
            fallback.targetMl
        }
        val streakDays = prefs[STREAK_DAYS] ?: fallback.streakDays
        val storedPresetsJson = prefs[PRESETS_JSON]
        val presetSlots = if (!storedPresetsJson.isNullOrBlank()) {
            runCatching {
                json.decodeFromString<List<WidgetPresetSlot>>(storedPresetsJson)
            }.getOrDefault(fallback.presetSlots)
        } else {
            fallback.presetSlots
        }

        return WidgetHydrationSnapshot(
            dateKey = todayKey,
            effectiveHydrationMl = effectiveMl,
            totalVolumeMl = totalMl,
            targetMl = targetMl,
            streakDays = streakDays,
            presetSlots = presetSlots
        )
    }
}

object WidgetUpdater {

    suspend fun updateAllWidgets(context: Context) {
        val appContext = context.applicationContext
        val repository = (appContext as HydroTrackApp).container.repository
        val snapshot = repository.getTodayWidgetSnapshot()
        val presetsJson = HydroWidgetKeys.json.encodeToString(snapshot.presetSlots)
        val now = System.currentTimeMillis()
        val glanceManager = GlanceAppWidgetManager(appContext)

        updateWidgetClass(
            appContext = appContext,
            glanceManager = glanceManager,
            widget = HydroWidget(),
            widgetClass = HydroWidget::class.java,
            snapshot = snapshot,
            presetsJson = presetsJson,
            updatedAt = now
        )
        updateWidgetClass(
            appContext = appContext,
            glanceManager = glanceManager,
            widget = HydroRingDropWidget(),
            widgetClass = HydroRingDropWidget::class.java,
            snapshot = snapshot,
            presetsJson = presetsJson,
            updatedAt = now
        )
        updateWidgetClass(
            appContext = appContext,
            glanceManager = glanceManager,
            widget = HydroRingPercentWidget(),
            widgetClass = HydroRingPercentWidget::class.java,
            snapshot = snapshot,
            presetsJson = presetsJson,
            updatedAt = now
        )
    }

    private suspend fun <T : GlanceAppWidget> updateWidgetClass(
        appContext: Context,
        glanceManager: GlanceAppWidgetManager,
        widget: T,
        widgetClass: Class<T>,
        snapshot: WidgetHydrationSnapshot,
        presetsJson: String,
        updatedAt: Long
    ) {
        val glanceIds: List<GlanceId> = glanceManager.getGlanceIds(widgetClass)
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
                    this[HydroWidgetKeys.PRESETS_JSON] = presetsJson
                    this[HydroWidgetKeys.UPDATED_AT] = updatedAt
                }
            }
        }
        widget.updateAll(appContext)
    }
}

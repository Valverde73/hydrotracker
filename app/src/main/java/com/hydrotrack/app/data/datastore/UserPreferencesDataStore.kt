package com.hydrotrack.app.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hydrotrack.app.domain.model.UserPreferences
import com.hydrotrack.app.widget.WidgetPresetMapper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.hydroTrackDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "hydrotrack_preferences"
)

class UserPreferencesDataStore internal constructor(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.hydroTrackDataStore)

    private object Keys {
        val IS_ONBOARDING_COMPLETED = booleanPreferencesKey("is_onboarding_completed")
        val PRESETS_SEEDED = booleanPreferencesKey("presets_seeded")
        val WEIGHT_KG = floatPreferencesKey("weight_kg")
        val ML_PER_KG_FACTOR = intPreferencesKey("ml_per_kg_factor")
        val MIN_FLOOR_ML = intPreferencesKey("min_floor_ml")
        val TRAINING_BONUS_ML = intPreferencesKey("training_bonus_ml")
        val HEAT_BONUS_ML = intPreferencesKey("heat_bonus_ml")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFICATION_START_TIME = stringPreferencesKey("notification_start_time")
        val NOTIFICATION_END_TIME = stringPreferencesKey("notification_end_time")
        val NOTIFICATION_INTERVAL_MINUTES = intPreferencesKey("notification_interval_minutes")
        val LAST_REMINDER_SENT_MILLIS = longPreferencesKey("last_reminder_sent_millis")
        val WIDGET_PRESET_IDS = stringPreferencesKey("widget_preset_ids")
    }

    val userPreferencesFlow: Flow<UserPreferences> = dataStore.data.map { prefs ->
        UserPreferences(
            isOnboardingCompleted = prefs[Keys.IS_ONBOARDING_COMPLETED] ?: false,
            weightKg = prefs[Keys.WEIGHT_KG] ?: 70f,
            mlPerKgFactor = prefs[Keys.ML_PER_KG_FACTOR] ?: 32,
            minFloorMl = prefs[Keys.MIN_FLOOR_ML] ?: 0,
            trainingBonusMl = prefs[Keys.TRAINING_BONUS_ML] ?: 500,
            heatBonusMl = prefs[Keys.HEAT_BONUS_ML] ?: 350,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
            notificationStartTime = prefs[Keys.NOTIFICATION_START_TIME] ?: "08:30",
            notificationEndTime = prefs[Keys.NOTIFICATION_END_TIME] ?: "22:00",
            notificationIntervalMinutes = prefs[Keys.NOTIFICATION_INTERVAL_MINUTES] ?: 90,
            widgetPresetIds = WidgetPresetMapper.decodeSlotIds(prefs[Keys.WIDGET_PRESET_IDS])
        )
    }

    suspend fun getSnapshot(): UserPreferences = userPreferencesFlow.first()

    suspend fun isPresetsSeeded(): Boolean {
        return dataStore.data.first()[Keys.PRESETS_SEEDED] ?: false
    }

    suspend fun markPresetsSeeded() {
        dataStore.edit { prefs ->
            prefs[Keys.PRESETS_SEEDED] = true
        }
    }

    suspend fun completeOnboarding(
        weightKg: Float,
        mlPerKgFactor: Int
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.WEIGHT_KG] = weightKg
            prefs[Keys.ML_PER_KG_FACTOR] = mlPerKgFactor
            prefs[Keys.IS_ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun updateProfileSettings(
        weightKg: Float,
        mlPerKgFactor: Int,
        minFloorMl: Int,
        trainingBonusMl: Int,
        heatBonusMl: Int
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.WEIGHT_KG] = weightKg
            prefs[Keys.ML_PER_KG_FACTOR] = mlPerKgFactor
            prefs[Keys.MIN_FLOOR_ML] = minFloorMl
            prefs[Keys.TRAINING_BONUS_ML] = trainingBonusMl
            prefs[Keys.HEAT_BONUS_ML] = heatBonusMl
        }
    }

    suspend fun updateNotificationSettings(
        enabled: Boolean,
        startTime: String,
        endTime: String,
        intervalMinutes: Int
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_ENABLED] = enabled
            prefs[Keys.NOTIFICATION_START_TIME] = startTime
            prefs[Keys.NOTIFICATION_END_TIME] = endTime
            prefs[Keys.NOTIFICATION_INTERVAL_MINUTES] = intervalMinutes
        }
    }

    suspend fun getLastReminderSentMillis(): Long? {
        return dataStore.data.first()[Keys.LAST_REMINDER_SENT_MILLIS]
    }

    suspend fun setLastReminderSentMillis(timestampMillis: Long) {
        dataStore.edit { prefs ->
            prefs[Keys.LAST_REMINDER_SENT_MILLIS] = timestampMillis
        }
    }

    suspend fun getWidgetPresetIds(): List<Long?> {
        return WidgetPresetMapper.decodeSlotIds(
            dataStore.data.first()[Keys.WIDGET_PRESET_IDS]
        )
    }

    suspend fun updateWidgetPresetIds(slotIds: List<Long?>) {
        val encoded = WidgetPresetMapper.encodeSlotIds(slotIds)
        dataStore.edit { prefs ->
            if (encoded.isBlank()) {
                prefs.remove(Keys.WIDGET_PRESET_IDS)
            } else {
                prefs[Keys.WIDGET_PRESET_IDS] = encoded
            }
        }
    }
}

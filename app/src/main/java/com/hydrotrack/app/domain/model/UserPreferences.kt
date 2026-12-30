package com.hydrotrack.app.domain.model

data class UserPreferences(
    val isOnboardingCompleted: Boolean = false,
    val weightKg: Float = 70f,
    val mlPerKgFactor: Int = 32,
    val minFloorMl: Int = 0,
    val trainingBonusMl: Int = 500,
    val heatBonusMl: Int = 350,
    val notificationsEnabled: Boolean = false,
    val notificationStartTime: String = "08:30",
    val notificationEndTime: String = "22:00",
    val notificationIntervalMinutes: Int = 90,
    val widgetPresetIds: List<Long?> = emptyList()
)

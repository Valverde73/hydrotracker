package com.hydrotrack.app.domain.model

data class WidgetHydrationSnapshot(
    val dateKey: String,
    val effectiveHydrationMl: Int,
    val totalVolumeMl: Int,
    val targetMl: Int,
    val streakDays: Int
)

package com.hydrotrack.app.domain.model

import com.hydrotrack.app.widget.WidgetPresetSlot

data class WidgetHydrationSnapshot(
    val dateKey: String,
    val effectiveHydrationMl: Int,
    val totalVolumeMl: Int,
    val targetMl: Int,
    val streakDays: Int,
    val presetSlots: List<WidgetPresetSlot> = emptyList()
)

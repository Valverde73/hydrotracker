package com.hydrotrack.app.domain.model

import java.time.LocalDate

data class DailyHydrationRecord(
    val date: LocalDate,
    val targetMl: Int,
    val effectiveHydrationMl: Int,
    val totalVolumeMl: Int,
    val isTrainingDay: Boolean,
    val isHotWeather: Boolean
) {
    val isGoalMet: Boolean
        get() = targetMl > 0 && effectiveHydrationMl >= targetMl
}

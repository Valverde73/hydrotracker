package com.hydrotrack.app.domain.usecase

import com.hydrotrack.app.domain.model.UserPreferences
import kotlin.math.roundToInt

class CalculateDailyGoalUseCase {

    fun calculateBasalMl(
        weightKg: Float,
        mlPerKgFactor: Int,
        minFloorMl: Int
    ): Int {
        val computed = (weightKg.coerceAtLeast(0f) * mlPerKgFactor.coerceAtLeast(0)).roundToInt()
        return maxOf(minFloorMl.coerceAtLeast(0), computed)
    }

    operator fun invoke(
        weightKg: Float,
        mlPerKgFactor: Int,
        minFloorMl: Int,
        isTrainingDay: Boolean,
        trainingBonusMl: Int,
        isHotWeather: Boolean,
        heatBonusMl: Int
    ): Int {
        val basal = calculateBasalMl(
            weightKg = weightKg,
            mlPerKgFactor = mlPerKgFactor,
            minFloorMl = minFloorMl
        )
        val trainingExtra = if (isTrainingDay) trainingBonusMl.coerceAtLeast(0) else 0
        val heatExtra = if (isHotWeather) heatBonusMl.coerceAtLeast(0) else 0
        return basal + trainingExtra + heatExtra
    }

    operator fun invoke(
        preferences: UserPreferences,
        isTrainingDay: Boolean,
        isHotWeather: Boolean
    ): Int = invoke(
        weightKg = preferences.weightKg,
        mlPerKgFactor = preferences.mlPerKgFactor,
        minFloorMl = preferences.minFloorMl,
        isTrainingDay = isTrainingDay,
        trainingBonusMl = preferences.trainingBonusMl,
        isHotWeather = isHotWeather,
        heatBonusMl = preferences.heatBonusMl
    )
}

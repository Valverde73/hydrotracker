package com.hydrotrack.app.domain

import com.hydrotrack.app.domain.model.UserPreferences
import com.hydrotrack.app.domain.usecase.CalculateDailyGoalUseCase
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculateDailyGoalUseCaseTest {

    private val useCase = CalculateDailyGoalUseCase()

    @Test
    fun `basal calculation scales dynamically with weight and factor without hardcoded weights`() {
        val goal60 = useCase.calculateBasalMl(weightKg = 60f, mlPerKgFactor = 32, minFloorMl = 0)
        val goal85 = useCase.calculateBasalMl(weightKg = 85.5f, mlPerKgFactor = 34, minFloorMl = 0)

        assertEquals(1920, goal60)
        assertEquals(2907, goal85)
    }

    @Test
    fun `minimum floor overrides lower computed basal goal`() {
        val floored = useCase.calculateBasalMl(weightKg = 42f, mlPerKgFactor = 30, minFloorMl = 1750)
        val aboveFloor = useCase.calculateBasalMl(weightKg = 75f, mlPerKgFactor = 32, minFloorMl = 1750)

        assertEquals(1750, floored)
        assertEquals(2400, aboveFloor)
    }

    @Test
    fun `training and heat modifiers add independently and together`() {
        val prefs = UserPreferences(
            weightKg = 70f,
            mlPerKgFactor = 32,
            minFloorMl = 0,
            trainingBonusMl = 500,
            heatBonusMl = 350
        )

        val basalOnly = useCase(prefs, isTrainingDay = false, isHotWeather = false)
        val trainingOnly = useCase(prefs, isTrainingDay = true, isHotWeather = false)
        val heatOnly = useCase(prefs, isTrainingDay = false, isHotWeather = true)
        val bothModifiers = useCase(prefs, isTrainingDay = true, isHotWeather = true)

        assertEquals(2240, basalOnly)
        assertEquals(2740, trainingOnly)
        assertEquals(2590, heatOnly)
        assertEquals(3090, bothModifiers)
    }
}

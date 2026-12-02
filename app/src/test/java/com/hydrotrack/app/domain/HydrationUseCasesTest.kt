package com.hydrotrack.app.domain

import com.hydrotrack.app.domain.model.BeverageCategory
import com.hydrotrack.app.domain.model.DrinkComponent
import com.hydrotrack.app.domain.usecase.CalculateDailyGoalUseCase
import com.hydrotrack.app.domain.usecase.CalculateHydrationUseCase
import com.hydrotrack.app.domain.usecase.CalculateStreakUseCase
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class HydrationUseCasesTest {

    private val calculateDailyGoal = CalculateDailyGoalUseCase()
    private val calculateHydration = CalculateHydrationUseCase()
    private val calculateStreak = CalculateStreakUseCase()

    @Test
    fun `basal goal uses weight times factor and respects minimum floor`() {
        val normalGoal = calculateDailyGoal(
            weightKg = 72.5f,
            mlPerKgFactor = 32,
            minFloorMl = 0,
            isTrainingDay = false,
            trainingBonusMl = 500,
            isHotWeather = false,
            heatBonusMl = 350
        )
        assertEquals(2320, normalGoal)

        val flooredGoal = calculateDailyGoal(
            weightKg = 45.0f,
            mlPerKgFactor = 30,
            minFloorMl = 1600,
            isTrainingDay = false,
            trainingBonusMl = 500,
            isHotWeather = false,
            heatBonusMl = 350
        )
        assertEquals(1600, flooredGoal)
    }

    @Test
    fun `daily goal adds training and heat bonuses when active`() {
        val goal = calculateDailyGoal(
            weightKg = 70f,
            mlPerKgFactor = 32,
            minFloorMl = 0,
            isTrainingDay = true,
            trainingBonusMl = 500,
            isHotWeather = true,
            heatBonusMl = 350
        )
        assertEquals(2240 + 500 + 350, goal)
    }

    @Test
    fun `hydration calculation matches BHI reference presets`() {
        val water = calculateHydration(
            listOf(DrinkComponent(BeverageCategory.AGUA, 200))
        )
        assertEquals(200, water.totalVolumeMl)
        assertEquals(200, water.effectiveHydrationMl)

        val coffee = calculateHydration(
            listOf(DrinkComponent(BeverageCategory.CAFE, 100))
        )
        assertEquals(100, coffee.totalVolumeMl)
        assertEquals(90, coffee.effectiveHydrationMl)

        val postWorkoutShake = calculateHydration(
            listOf(
                DrinkComponent(BeverageCategory.AGUA, 400),
                DrinkComponent(BeverageCategory.CAFE, 100)
            )
        )
        assertEquals(500, postWorkoutShake.totalVolumeMl)
        assertEquals(490, postWorkoutShake.effectiveHydrationMl)

        val customMilk = calculateHydration(
            listOf(
                DrinkComponent(
                    category = BeverageCategory.LECHE_BATIDO,
                    volumeMl = 250,
                    customBhi = 1.40f
                )
            )
        )
        assertEquals(250, customMilk.totalVolumeMl)
        assertEquals(350, customMilk.effectiveHydrationMl)
    }

    @Test
    fun `streak stays active throughout today until goal is reached and increments on completion`() {
        val today = LocalDate.of(2026, 11, 30)
        val goals = mapOf(
            today.minusDays(3) to 2000,
            today.minusDays(2) to 2000,
            today.minusDays(1) to 2000,
            today to 2500
        )
        val effectiveBeforeTodayGoal = mapOf(
            today.minusDays(3) to 2100,
            today.minusDays(2) to 2000,
            today.minusDays(1) to 2200,
            today to 1200
        )
        assertEquals(3, calculateStreak(today, goals, effectiveBeforeTodayGoal))

        val effectiveAfterTodayGoal = effectiveBeforeTodayGoal + (today to 2500)
        assertEquals(4, calculateStreak(today, goals, effectiveAfterTodayGoal))
    }

    @Test
    fun `streak resets when yesterday was missed`() {
        val today = LocalDate.of(2026, 11, 30)
        val goals = mapOf(
            today.minusDays(2) to 2000,
            today.minusDays(1) to 2000,
            today to 2000
        )
        val effective = mapOf(
            today.minusDays(2) to 2100,
            today.minusDays(1) to 1500,
            today to 2000
        )
        assertEquals(1, calculateStreak(today, goals, effective))
    }
}

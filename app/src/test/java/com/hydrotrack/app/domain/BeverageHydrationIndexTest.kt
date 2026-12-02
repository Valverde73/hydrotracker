package com.hydrotrack.app.domain

import com.hydrotrack.app.domain.model.BeverageCategory
import com.hydrotrack.app.domain.model.DrinkComponent
import com.hydrotrack.app.domain.usecase.CalculateHydrationUseCase
import org.junit.Assert.assertEquals
import org.junit.Test

class BeverageHydrationIndexTest {

    private val calculateHydration = CalculateHydrationUseCase()

    @Test
    fun `simple beverages calculate exact effective hydration from BHI`() {
        val water = calculateHydration(listOf(DrinkComponent(BeverageCategory.AGUA, 200)))
        assertEquals(200, water.totalVolumeMl)
        assertEquals(200, water.effectiveHydrationMl)

        val coffee = calculateHydration(listOf(DrinkComponent(BeverageCategory.CAFE, 100)))
        assertEquals(100, coffee.totalVolumeMl)
        assertEquals(90, coffee.effectiveHydrationMl)

        val isotonic = calculateHydration(listOf(DrinkComponent(BeverageCategory.ISOTONICA, 500)))
        assertEquals(500, isotonic.totalVolumeMl)
        assertEquals(575, isotonic.effectiveHydrationMl)

        val tea = calculateHydration(listOf(DrinkComponent(BeverageCategory.TE_INFUSION, 200)))
        assertEquals(200, tea.totalVolumeMl)
        assertEquals(190, tea.effectiveHydrationMl)
    }

    @Test
    fun `composite multi-ingredient drinks sum total volume and weighted BHI`() {
        val postWorkoutShake = calculateHydration(
            listOf(
                DrinkComponent(BeverageCategory.AGUA, 400),
                DrinkComponent(BeverageCategory.CAFE, 100)
            )
        )
        assertEquals(500, postWorkoutShake.totalVolumeMl)
        assertEquals(490, postWorkoutShake.effectiveHydrationMl)

        val milkAndJuice = calculateHydration(
            listOf(
                DrinkComponent(BeverageCategory.LECHE_BATIDO, 250),
                DrinkComponent(BeverageCategory.ZUMO_NATURAL, 100)
            )
        )
        assertEquals(350, milkAndJuice.totalVolumeMl)
        assertEquals(405, milkAndJuice.effectiveHydrationMl)
    }

    @Test
    fun `custom BHI overrides default and clamps within 0_50 to 1_50`() {
        val customMilk = calculateHydration(
            listOf(
                DrinkComponent(
                    category = BeverageCategory.LECHE_BATIDO,
                    volumeMl = 200,
                    customBhi = 1.35f
                )
            )
        )
        assertEquals(200, customMilk.totalVolumeMl)
        assertEquals(270, customMilk.effectiveHydrationMl)

        val clampedLow = calculateHydration(
            listOf(
                DrinkComponent(
                    category = BeverageCategory.LECHE_BATIDO,
                    volumeMl = 200,
                    customBhi = 0.20f
                )
            )
        )
        assertEquals(100, clampedLow.effectiveHydrationMl)

        val clampedHigh = calculateHydration(
            listOf(
                DrinkComponent(
                    category = BeverageCategory.LECHE_BATIDO,
                    volumeMl = 200,
                    customBhi = 2.50f
                )
            )
        )
        assertEquals(300, clampedHigh.effectiveHydrationMl)
    }
}

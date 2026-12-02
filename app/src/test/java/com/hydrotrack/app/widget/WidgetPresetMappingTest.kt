package com.hydrotrack.app.widget

import com.hydrotrack.app.domain.model.BeverageCategory
import com.hydrotrack.app.domain.model.DrinkComponent
import com.hydrotrack.app.domain.model.DrinkPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetPresetMappingTest {

    private fun preset(
        id: Long,
        name: String,
        icon: String,
        components: List<DrinkComponent>
    ): DrinkPreset {
        val total = components.sumOf { it.volumeMl }
        val effective = components.sumOf { (it.volumeMl * it.effectiveBhi).toInt() }
        return DrinkPreset(
            id = id,
            name = name,
            iconName = icon,
            components = components,
            totalVolumeMl = total,
            effectiveHydrationMl = effective
        )
    }

    @Test
    fun `maps strictly first 4 dynamic presets and reflects edited volumes`() {
        val presets = listOf(
            preset(1L, "Vaso de Agua", "water_glass", listOf(DrinkComponent(BeverageCategory.AGUA, 300))),
            preset(2L, "Botella", "water_bottle", listOf(DrinkComponent(BeverageCategory.AGUA, 750))),
            preset(3L, "Café solo", "coffee", listOf(DrinkComponent(BeverageCategory.CAFE, 120))),
            preset(
                4L,
                "Batido",
                "shake",
                listOf(
                    DrinkComponent(BeverageCategory.LECHE_BATIDO, 350),
                    DrinkComponent(BeverageCategory.CAFE, 50)
                )
            ),
            preset(5L, "Extra Ignorado", "soda", listOf(DrinkComponent(BeverageCategory.REFRESCO, 330)))
        )

        val slots = WidgetPresetMapper.mapToSlots(presets)

        assertEquals(4, slots.size)
        assertEquals(1L, slots[0].presetId)
        assertEquals(300, slots[0].totalVolumeMl)
        assertEquals(BeverageCategory.AGUA, slots[0].primaryCategory)

        assertEquals(2L, slots[1].presetId)
        assertEquals(750, slots[1].totalVolumeMl)

        assertEquals(3L, slots[2].presetId)
        assertEquals(120, slots[2].totalVolumeMl)
        assertEquals(BeverageCategory.CAFE, slots[2].primaryCategory)

        assertEquals(4L, slots[3].presetId)
        assertEquals(400, slots[3].totalVolumeMl)
        assertEquals(BeverageCategory.LECHE_BATIDO, slots[3].primaryCategory)
    }

    @Test
    fun `handles empty and partial preset lists with fewer than 4 items safely`() {
        val emptySlots = WidgetPresetMapper.mapToSlots(emptyList())
        assertTrue(emptySlots.isEmpty())

        val twoPresets = listOf(
            preset(10L, "Té verde", "tea", listOf(DrinkComponent(BeverageCategory.TE_INFUSION, 250))),
            preset(11L, "Isotónica", "sports_drink", listOf(DrinkComponent(BeverageCategory.ISOTONICA, 500)))
        )
        val partialSlots = WidgetPresetMapper.mapToSlots(twoPresets)

        assertEquals(2, partialSlots.size)
        assertEquals(10L, partialSlots[0].presetId)
        assertEquals(BeverageCategory.TE_INFUSION, partialSlots[0].primaryCategory)
        assertEquals(11L, partialSlots[1].presetId)
        assertEquals(BeverageCategory.ISOTONICA, partialSlots[1].primaryCategory)
    }
}

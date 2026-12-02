package com.hydrotrack.app.domain.usecase

import com.hydrotrack.app.domain.model.DrinkComponent
import com.hydrotrack.app.domain.model.HydrationTotals
import kotlin.math.roundToInt

class CalculateHydrationUseCase {

    operator fun invoke(components: List<DrinkComponent>): HydrationTotals {
        val totalVolume = components.sumOf { it.volumeMl.coerceAtLeast(0) }
        val effectiveHydration = components.sumOf { component ->
            component.volumeMl.coerceAtLeast(0).toDouble() * component.effectiveBhi.toDouble()
        }.roundToInt()
        return HydrationTotals(
            totalVolumeMl = totalVolume,
            effectiveHydrationMl = effectiveHydration
        )
    }
}

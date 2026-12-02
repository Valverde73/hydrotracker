package com.hydrotrack.app.widget

import com.hydrotrack.app.domain.model.BeverageCategory
import com.hydrotrack.app.domain.model.DrinkPreset
import kotlinx.serialization.Serializable

@Serializable
data class WidgetPresetSlot(
    val presetId: Long,
    val name: String,
    val iconName: String,
    val primaryCategory: BeverageCategory,
    val totalVolumeMl: Int,
    val effectiveHydrationMl: Int
)

object WidgetPresetMapper {

    fun mapToSlots(
        presets: List<DrinkPreset>,
        maxSlots: Int = 4
    ): List<WidgetPresetSlot> {
        if (maxSlots <= 0 || presets.isEmpty()) return emptyList()
        return presets.take(maxSlots).map { preset ->
            val primaryCategory = preset.components
                .maxByOrNull { it.volumeMl }
                ?.category
                ?: BeverageCategory.AGUA

            WidgetPresetSlot(
                presetId = preset.id,
                name = preset.name,
                iconName = preset.iconName,
                primaryCategory = primaryCategory,
                totalVolumeMl = preset.totalVolumeMl,
                effectiveHydrationMl = preset.effectiveHydrationMl
            )
        }
    }
}

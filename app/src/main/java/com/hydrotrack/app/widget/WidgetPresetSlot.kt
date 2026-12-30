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

    const val DEFAULT_SLOT_COUNT = 4

    fun encodeSlotIds(
        slotIds: List<Long?>,
        maxSlots: Int = DEFAULT_SLOT_COUNT
    ): String {
        if (maxSlots <= 0 || slotIds.isEmpty()) return ""
        val normalized = slotIds
            .take(maxSlots)
            .map { id -> id?.takeIf { it > 0L }?.toString().orEmpty() }
        return if (normalized.all { it.isEmpty() }) "" else normalized.joinToString(",")
    }

    fun decodeSlotIds(
        raw: String?,
        maxSlots: Int = DEFAULT_SLOT_COUNT
    ): List<Long?> {
        if (maxSlots <= 0 || raw.isNullOrBlank()) return emptyList()
        return raw.split(",")
            .take(maxSlots)
            .map { token -> token.trim().toLongOrNull()?.takeIf { it > 0L } }
    }

    fun resolveSlotPresets(
        availablePresets: List<DrinkPreset>,
        configuredPresetIds: List<Long?>,
        maxSlots: Int = DEFAULT_SLOT_COUNT
    ): List<DrinkPreset> {
        if (maxSlots <= 0 || availablePresets.isEmpty()) return emptyList()
        val presetsById = availablePresets.associateBy { it.id }
        val resolved = arrayOfNulls<DrinkPreset>(maxSlots)

        for (i in 0 until maxSlots) {
            val targetId = configuredPresetIds.getOrNull(i)
            resolved[i] = targetId?.let { presetsById[it] }
        }

        val usedIds = resolved.filterNotNull().map { it.id }.toMutableSet()
        val fallbacks = ArrayDeque(availablePresets.filter { it.id !in usedIds })

        for (i in 0 until maxSlots) {
            if (resolved[i] == null && fallbacks.isNotEmpty()) {
                resolved[i] = fallbacks.removeFirst()
            }
        }

        return resolved.filterNotNull()
    }

    fun mapToSlots(
        presets: List<DrinkPreset>,
        configuredPresetIds: List<Long?> = emptyList(),
        maxSlots: Int = DEFAULT_SLOT_COUNT
    ): List<WidgetPresetSlot> {
        val resolved = resolveSlotPresets(
            availablePresets = presets,
            configuredPresetIds = configuredPresetIds,
            maxSlots = maxSlots
        )
        return resolved.map { preset ->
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

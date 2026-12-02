package com.hydrotrack.app.domain.model

data class DrinkPreset(
    val id: Long,
    val name: String,
    val iconName: String,
    val components: List<DrinkComponent>,
    val totalVolumeMl: Int,
    val effectiveHydrationMl: Int
)

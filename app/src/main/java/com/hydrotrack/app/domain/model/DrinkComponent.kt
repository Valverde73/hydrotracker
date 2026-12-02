package com.hydrotrack.app.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class DrinkComponent(
    val category: BeverageCategory,
    val volumeMl: Int,
    val customBhi: Float? = null
) {
    val effectiveBhi: Float
        get() = (customBhi ?: category.defaultBhi)
            .coerceIn(BeverageCategory.MIN_BHI, BeverageCategory.MAX_BHI)
}

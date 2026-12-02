package com.hydrotrack.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class BeverageCategory(
    val displayName: String,
    val defaultBhi: Float,
    val defaultIconName: String
) {
    AGUA("Agua", 1.00f, "water_glass"),
    TE_INFUSION("Té / Infusión", 0.95f, "tea"),
    CAFE("Café", 0.90f, "coffee"),
    ISOTONICA("Isotónica", 1.15f, "sports_drink"),
    LECHE_BATIDO("Leche / Batido", 1.20f, "shake"),
    ZUMO_NATURAL("Zumo natural", 1.05f, "juice"),
    REFRESCO("Refresco", 0.90f, "soda");

    companion object {
        const val MIN_BHI: Float = 0.50f
        const val MAX_BHI: Float = 1.50f
    }
}

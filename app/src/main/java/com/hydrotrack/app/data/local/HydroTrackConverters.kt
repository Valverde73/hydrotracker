package com.hydrotrack.app.data.local

import androidx.room.TypeConverter
import com.hydrotrack.app.domain.model.DrinkComponent
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class HydroTrackConverters {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @TypeConverter
    fun fromDrinkComponents(components: List<DrinkComponent>): String {
        return json.encodeToString(components)
    }

    @TypeConverter
    fun toDrinkComponents(componentsJson: String): List<DrinkComponent> {
        if (componentsJson.isBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<DrinkComponent>>(componentsJson)
        }.getOrDefault(emptyList())
    }
}

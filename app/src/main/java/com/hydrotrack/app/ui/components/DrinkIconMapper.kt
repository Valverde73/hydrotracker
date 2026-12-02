package com.hydrotrack.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Blender
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.EmojiFoodBeverage
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector

data class DrinkIconOption(
    val id: String,
    val label: String,
    val icon: ImageVector
)

object DrinkIconMapper {

    val options: List<DrinkIconOption> = listOf(
        DrinkIconOption("water_glass", "Vaso", Icons.Rounded.WaterDrop),
        DrinkIconOption("water_bottle", "Botella", Icons.Rounded.LocalDrink),
        DrinkIconOption("coffee", "Café", Icons.Rounded.Coffee),
        DrinkIconOption("shake", "Batido", Icons.Rounded.Blender),
        DrinkIconOption("tea", "Té", Icons.Rounded.EmojiFoodBeverage),
        DrinkIconOption("sports_drink", "Isotónica", Icons.Rounded.Bolt),
        DrinkIconOption("juice", "Zumo", Icons.Rounded.LocalBar),
        DrinkIconOption("soda", "Refresco", Icons.Rounded.LocalCafe)
    )

    fun iconFor(iconName: String): ImageVector {
        return options.firstOrNull { it.id == iconName }?.icon ?: Icons.Rounded.WaterDrop
    }
}

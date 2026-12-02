package com.hydrotrack.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = HydroPrimaryLight,
    onPrimary = HydroOnPrimaryLight,
    primaryContainer = HydroPrimaryContainerLight,
    onPrimaryContainer = HydroOnPrimaryContainerLight,
    secondary = HydroSecondaryLight,
    onSecondary = HydroOnSecondaryLight,
    secondaryContainer = HydroSecondaryContainerLight,
    onSecondaryContainer = HydroOnSecondaryContainerLight,
    tertiary = HydroTertiaryLight,
    onTertiary = HydroOnTertiaryLight,
    tertiaryContainer = HydroTertiaryContainerLight,
    onTertiaryContainer = HydroOnTertiaryContainerLight,
    background = HydroBackgroundLight,
    surface = HydroSurfaceLight,
    surfaceContainer = HydroSurfaceContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = HydroPrimaryDark,
    onPrimary = HydroOnPrimaryDark,
    primaryContainer = HydroPrimaryContainerDark,
    onPrimaryContainer = HydroOnPrimaryContainerDark,
    secondary = HydroSecondaryDark,
    onSecondary = HydroOnSecondaryDark,
    secondaryContainer = HydroSecondaryContainerDark,
    onSecondaryContainer = HydroOnSecondaryContainerDark,
    tertiary = HydroTertiaryDark,
    onTertiary = HydroOnTertiaryDark,
    tertiaryContainer = HydroTertiaryContainerDark,
    onTertiaryContainer = HydroOnTertiaryContainerDark,
    background = HydroBackgroundDark,
    surface = HydroSurfaceDark,
    surfaceContainer = HydroSurfaceContainerDark
)

@Composable
fun HydroTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = HydroTrackTypography,
        content = content
    )
}

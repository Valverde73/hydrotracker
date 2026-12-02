package com.hydrotrack.app.widget

import android.os.Build
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.glance.GlanceTheme
import androidx.glance.material3.ColorProviders
import com.hydrotrack.app.ui.theme.HydroBackgroundDark
import com.hydrotrack.app.ui.theme.HydroBackgroundLight
import com.hydrotrack.app.ui.theme.HydroOnPrimaryContainerDark
import com.hydrotrack.app.ui.theme.HydroOnPrimaryContainerLight
import com.hydrotrack.app.ui.theme.HydroOnPrimaryDark
import com.hydrotrack.app.ui.theme.HydroOnPrimaryLight
import com.hydrotrack.app.ui.theme.HydroOnSecondaryContainerDark
import com.hydrotrack.app.ui.theme.HydroOnSecondaryContainerLight
import com.hydrotrack.app.ui.theme.HydroPrimaryContainerDark
import com.hydrotrack.app.ui.theme.HydroPrimaryContainerLight
import com.hydrotrack.app.ui.theme.HydroPrimaryDark
import com.hydrotrack.app.ui.theme.HydroPrimaryLight
import com.hydrotrack.app.ui.theme.HydroSecondaryContainerDark
import com.hydrotrack.app.ui.theme.HydroSecondaryContainerLight
import com.hydrotrack.app.ui.theme.HydroSecondaryDark
import com.hydrotrack.app.ui.theme.HydroSecondaryLight
import com.hydrotrack.app.ui.theme.HydroTertiaryDark
import com.hydrotrack.app.ui.theme.HydroTertiaryLight

private val HydroFallbackGlanceColors = ColorProviders(
    light = lightColorScheme(
        primary = HydroPrimaryLight,
        onPrimary = HydroOnPrimaryLight,
        primaryContainer = HydroPrimaryContainerLight,
        onPrimaryContainer = HydroOnPrimaryContainerLight,
        secondary = HydroSecondaryLight,
        secondaryContainer = HydroSecondaryContainerLight,
        onSecondaryContainer = HydroOnSecondaryContainerLight,
        tertiary = HydroTertiaryLight,
        background = HydroBackgroundLight,
        surface = HydroBackgroundLight
    ),
    dark = darkColorScheme(
        primary = HydroPrimaryDark,
        onPrimary = HydroOnPrimaryDark,
        primaryContainer = HydroPrimaryContainerDark,
        onPrimaryContainer = HydroOnPrimaryContainerDark,
        secondary = HydroSecondaryDark,
        secondaryContainer = HydroSecondaryContainerDark,
        onSecondaryContainer = HydroOnSecondaryContainerDark,
        tertiary = HydroTertiaryDark,
        background = HydroBackgroundDark,
        surface = HydroBackgroundDark
    )
)

@Composable
fun HydroGlanceTheme(
    content: @Composable () -> Unit
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        GlanceTheme(content = content)
    } else {
        GlanceTheme(
            colors = HydroFallbackGlanceColors,
            content = content
        )
    }
}

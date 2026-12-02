package com.hydrotrack.app.widget

import android.content.Context
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.hydrotrack.app.HydroTrackApp
import com.hydrotrack.app.MainActivity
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
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

private val HydroGlanceColorProviders = ColorProviders(
    light = lightColorScheme(
        primary = HydroPrimaryLight,
        onPrimary = HydroOnPrimaryLight,
        primaryContainer = HydroPrimaryContainerLight,
        onPrimaryContainer = HydroOnPrimaryContainerLight,
        secondary = HydroSecondaryLight,
        secondaryContainer = HydroSecondaryContainerLight,
        onSecondaryContainer = HydroOnSecondaryContainerLight,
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
        background = HydroBackgroundDark,
        surface = HydroBackgroundDark
    )
)

class HydroWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, WIDE_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = (context.applicationContext as HydroTrackApp).container.repository
        val fallbackSnapshot = repository.getTodayWidgetSnapshot()

        provideContent {
            val prefs = currentState<Preferences>()
            val todayKey = LocalDate.now().toString()
            val storedDate = prefs[HydroWidgetKeys.DATE]
            val useStored = storedDate == todayKey

            val effectiveMl = if (useStored) {
                prefs[HydroWidgetKeys.EFFECTIVE_ML] ?: fallbackSnapshot.effectiveHydrationMl
            } else {
                fallbackSnapshot.effectiveHydrationMl
            }
            val targetMl = if (useStored) {
                prefs[HydroWidgetKeys.TARGET_ML] ?: fallbackSnapshot.targetMl
            } else {
                fallbackSnapshot.targetMl
            }
            val streakDays = prefs[HydroWidgetKeys.STREAK_DAYS] ?: fallbackSnapshot.streakDays

            GlanceTheme(colors = HydroGlanceColorProviders) {
                HydroWidgetContent(
                    effectiveMl = effectiveMl,
                    targetMl = targetMl,
                    streakDays = streakDays
                )
            }
        }
    }

    companion object {
        private val COMPACT_SIZE = DpSize(120.dp, 120.dp)
        private val WIDE_SIZE = DpSize(250.dp, 120.dp)
    }
}

@Composable
private fun HydroWidgetContent(
    effectiveMl: Int,
    targetMl: Int,
    streakDays: Int
) {
    val size = LocalSize.current
    val isWide = size.width >= 220.dp
    val formatter = NumberFormat.getIntegerInstance(Locale("es", "ES"))
    val safeTarget = targetMl.coerceAtLeast(1)
    val progress = (effectiveMl.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val percentage = ((effectiveMl.toFloat() / safeTarget.toFloat()) * 100f).toInt().coerceAtLeast(0)
    val dayWord = if (streakDays == 1) "día" else "días"

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .padding(12.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartActivity<MainActivity>())
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = "HydroTrack",
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = if (isWide) "🔥 $streakDays $dayWord" else "🔥 $streakDays d",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSecondaryContainer,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = GlanceModifier
                        .background(GlanceTheme.colors.secondaryContainer)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.Bottom
            ) {
                Text(
                    text = "${formatter.format(effectiveMl)} / ${formatter.format(targetMl)} ml",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = if (isWide) 17.sp else 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                if (isWide) {
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    Text(
                        text = "$percentage%",
                        style = TextStyle(
                            color = GlanceTheme.colors.primary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            LinearProgressIndicator(
                progress = progress,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = GlanceTheme.colors.primary,
                backgroundColor = GlanceTheme.colors.primaryContainer
            )
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Button(
                text = if (isWide) "Agua +250 ml" else "+250 ml",
                onClick = actionRunCallback<AddWaterActionCallback>(
                    actionParametersOf(HydroWidgetKeys.PARAM_VOLUME_ML to 250)
                ),
                colors = ButtonDefaults.buttonColors(
                    backgroundColor = GlanceTheme.colors.primaryContainer,
                    contentColor = GlanceTheme.colors.onPrimaryContainer
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Button(
                text = if (isWide) "Agua +500 ml" else "+500 ml",
                onClick = actionRunCallback<AddWaterActionCallback>(
                    actionParametersOf(HydroWidgetKeys.PARAM_VOLUME_ML to 500)
                ),
                colors = ButtonDefaults.buttonColors(
                    backgroundColor = GlanceTheme.colors.primary,
                    contentColor = GlanceTheme.colors.onPrimary
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
        }
    }
}

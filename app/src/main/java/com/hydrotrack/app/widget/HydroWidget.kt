package com.hydrotrack.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.hydrotrack.app.HydroTrackApp
import com.hydrotrack.app.MainActivity
import com.hydrotrack.app.domain.model.WidgetHydrationSnapshot

class HydroWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_PANORAMIC_SIZE, WIDE_PANORAMIC_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = (context.applicationContext as HydroTrackApp).container.repository
        val fallbackSnapshot = repository.getTodayWidgetSnapshot()

        provideContent {
            val prefs = currentState<Preferences>()
            val snapshot = HydroWidgetKeys.resolveSnapshot(prefs, fallbackSnapshot)

            HydroGlanceTheme {
                PanoramicHydroWidgetContent(snapshot = snapshot)
            }
        }
    }

    companion object {
        private val COMPACT_PANORAMIC_SIZE = DpSize(250.dp, 90.dp)
        private val WIDE_PANORAMIC_SIZE = DpSize(340.dp, 130.dp)
    }
}

@Composable
private fun PanoramicHydroWidgetContent(
    snapshot: WidgetHydrationSnapshot
) {
    val safeTarget = snapshot.targetMl.coerceAtLeast(1)
    val progress = (snapshot.effectiveHydrationMl.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val summaryText = WidgetRingRenderer.formatSummaryLine(
        effectiveMl = snapshot.effectiveHydrationMl,
        targetMl = snapshot.targetMl
    )
    val remainingText = WidgetRingRenderer.formatRemainingLine(
        effectiveMl = snapshot.effectiveHydrationMl,
        targetMl = snapshot.targetMl
    )

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.surface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        // Row 1: 4 dynamic Room preset circular buttons
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            if (snapshot.presetSlots.isEmpty()) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .clickable(actionStartActivity<MainActivity>())
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Añade bebidas en HydroTrack",
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    )
                }
            } else {
                snapshot.presetSlots.forEach { slot ->
                    PresetCircleSlot(
                        slot = slot,
                        modifier = GlanceModifier.defaultWeight()
                    )
                }
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        // Row 2 & 3: Summary + Progress Bar (tapping opens MainActivity)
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
                    text = summaryText,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = remainingText,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            LinearProgressIndicator(
                progress = progress,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .cornerRadius(8.dp),
                color = GlanceTheme.colors.primary,
                backgroundColor = GlanceTheme.colors.surfaceVariant
            )
        }
    }
}

@Composable
private fun PresetCircleSlot(
    slot: WidgetPresetSlot,
    modifier: ModifierPlaceholder = GlanceModifier
) {
    val bgColor = WidgetRingRenderer.categoryButtonColor(slot.primaryCategory)

    Column(
        modifier = modifier
            .clickable(
                actionRunCallback<LogPresetActionCallback>(
                    actionParametersOf(HydroWidgetKeys.PARAM_PRESET_ID to slot.presetId)
                )
            ),
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally
    ) {
        Box(
            modifier = GlanceModifier
                .size(44.dp)
                .cornerRadius(50.dp)
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(WidgetRingRenderer.iconResFor(slot.iconName)),
                contentDescription = slot.name,
                colorFilter = ColorFilter.tint(ColorProvider(Color.White)),
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier.size(22.dp)
            )
        }
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
            text = "${slot.totalVolumeMl}ml",
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            ),
            maxLines = 1
        )
    }
}

private typealias ModifierPlaceholder = GlanceModifier

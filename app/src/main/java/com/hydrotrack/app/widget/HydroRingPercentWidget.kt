package com.hydrotrack.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.hydrotrack.app.HydroTrackApp
import com.hydrotrack.app.domain.model.WidgetHydrationSnapshot
import com.hydrotrack.app.MainActivity

class HydroRingPercentWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = (context.applicationContext as HydroTrackApp).container.repository
        val fallbackSnapshot = repository.getTodayWidgetSnapshot()

        provideContent {
            val prefs = currentState<Preferences>()
            val snapshot = HydroWidgetKeys.resolveSnapshot(prefs, fallbackSnapshot)

            HydroGlanceTheme {
                RingPercentWidgetContent(snapshot = snapshot)
            }
        }
    }
}

@Composable
private fun RingPercentWidgetContent(
    snapshot: WidgetHydrationSnapshot
) {
    val context = LocalContext.current
    val safeTarget = snapshot.targetMl.coerceAtLeast(1)
    val ratio = (snapshot.effectiveHydrationMl.toFloat() / safeTarget.toFloat()).coerceAtLeast(0f)
    val percentage = WidgetRingRenderer.computePercentage(snapshot.effectiveHydrationMl, snapshot.targetMl)
    val effectiveText = "${WidgetRingRenderer.formatMl(snapshot.effectiveHydrationMl)} ml"
    val remainingText = WidgetRingRenderer.formatRemainingLine(
        effectiveMl = snapshot.effectiveHydrationMl,
        targetMl = snapshot.targetMl
    )

    val trackArgb = GlanceTheme.colors.surfaceVariant.getColor(context).toArgb()
    val progressArgb = GlanceTheme.colors.primary.getColor(context).toArgb()
    val overflowArgb = GlanceTheme.colors.tertiary.getColor(context).toArgb()

    val ringBitmap = WidgetRingRenderer.createProgressRingBitmap(
        sizePx = 340,
        strokeWidthPx = 28f,
        progressRatio = ratio,
        trackColorArgb = trackArgb,
        progressColorArgb = progressArgb,
        overflowColorArgb = overflowArgb
    )

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(actionStartActivity<MainActivity>())
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(ringBitmap),
            contentDescription = "$percentage% · $effectiveText",
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier.fillMaxSize()
        )

        Column(
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
            verticalAlignment = Alignment.Vertical.CenterVertically,
            modifier = GlanceModifier.padding(horizontal = 14.dp)
        ) {
            Text(
                text = "$percentage%",
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(1.dp))
            Text(
                text = effectiveText,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(1.dp))
            Text(
                text = remainingText,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1
            )
        }
    }
}

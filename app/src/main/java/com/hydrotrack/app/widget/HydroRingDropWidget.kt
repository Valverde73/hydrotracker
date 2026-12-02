package com.hydrotrack.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.ColorFilter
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
import androidx.glance.layout.size
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.hydrotrack.app.HydroTrackApp
import com.hydrotrack.app.MainActivity
import com.hydrotrack.app.R
import com.hydrotrack.app.domain.model.WidgetHydrationSnapshot

class HydroRingDropWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = (context.applicationContext as HydroTrackApp).container.repository
        val fallbackSnapshot = repository.getTodayWidgetSnapshot()

        provideContent {
            val prefs = currentState<Preferences>()
            val snapshot = HydroWidgetKeys.resolveSnapshot(prefs, fallbackSnapshot)

            HydroGlanceTheme {
                RingDropWidgetContent(snapshot = snapshot)
            }
        }
    }
}

@Composable
private fun RingDropWidgetContent(
    snapshot: WidgetHydrationSnapshot
) {
    val context = LocalContext.current
    val safeTarget = snapshot.targetMl.coerceAtLeast(1)
    val ratio = (snapshot.effectiveHydrationMl.toFloat() / safeTarget.toFloat()).coerceAtLeast(0f)

    val trackArgb = GlanceTheme.colors.surfaceVariant.getColor(context).toArgb()
    val progressArgb = GlanceTheme.colors.primary.getColor(context).toArgb()
    val overflowArgb = GlanceTheme.colors.tertiary.getColor(context).toArgb()

    val ringBitmap = WidgetRingRenderer.createProgressRingBitmap(
        sizePx = 280,
        strokeWidthPx = 28f,
        progressRatio = ratio,
        trackColorArgb = trackArgb,
        progressColorArgb = progressArgb,
        overflowColorArgb = overflowArgb
    )

    val summaryLine = WidgetRingRenderer.formatSummaryLine(
        effectiveMl = snapshot.effectiveHydrationMl,
        targetMl = snapshot.targetMl
    )
    val remainingLine = WidgetRingRenderer.formatRemainingLine(
        effectiveMl = snapshot.effectiveHydrationMl,
        targetMl = snapshot.targetMl
    )

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(actionStartActivity<MainActivity>())
            .padding(12.dp),
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier.size(84.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(ringBitmap),
                contentDescription = summaryLine,
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier.fillMaxSize()
            )
            Image(
                provider = ImageProvider(R.drawable.ic_widget_drop),
                contentDescription = null,
                colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier.size(28.dp)
            )
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        Text(
            text = summaryLine,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text(
            text = remainingLine,
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            ),
            maxLines = 1
        )
    }
}

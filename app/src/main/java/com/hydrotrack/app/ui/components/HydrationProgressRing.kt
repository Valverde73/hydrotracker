package com.hydrotrack.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun HydrationProgressRing(
    effectiveMl: Int,
    totalVolumeMl: Int,
    targetMl: Int,
    modifier: Modifier = Modifier,
    size: Dp = 236.dp,
    strokeWidth: Dp = 20.dp
) {
    val safeTarget = targetMl.coerceAtLeast(1)
    val rawRatio = effectiveMl.toFloat() / safeTarget.toFloat()
    val animatedRatioState = animateFloatAsState(
        targetValue = rawRatio.coerceAtLeast(0f),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "hydration_ring_ratio"
    )
    val percentage = (rawRatio * 100f).roundToInt().coerceAtLeast(0)
    val remainingMl = (targetMl - effectiveMl).coerceAtLeast(0)
    val surplusMl = (effectiveMl - targetMl).coerceAtLeast(0)

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)
            val ratio = animatedRatioState.value

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            val baseSweep = (ratio.coerceIn(0f, 1f)) * 360f
            if (baseSweep > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(primaryColor, secondaryColor, primaryColor)
                    ),
                    startAngle = -90f,
                    sweepAngle = baseSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            if (ratio > 1f) {
                val overflowSweep = ((ratio - 1f).coerceIn(0f, 1f)) * 360f
                drawArc(
                    color = tertiaryColor,
                    startAngle = -90f,
                    sweepAngle = overflowSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx * 0.62f, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "$percentage%",
                style = MaterialTheme.typography.displaySmall,
                color = if (ratioExceedsGoal(effectiveMl, targetMl)) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "$effectiveMl / $targetMl ml",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Bebido total: $totalVolumeMl ml",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (surplusMl > 0) {
                    "+$surplusMl ml sobre objetivo"
                } else if (remainingMl == 0 && targetMl > 0) {
                    "Objetivo cumplido"
                } else {
                    "Faltan $remainingMl ml"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (remainingMl == 0 && targetMl > 0) {
                    Color(0xFF1B8A5A)
                } else {
                    MaterialTheme.colorScheme.primary
                },
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun ratioExceedsGoal(effectiveMl: Int, targetMl: Int): Boolean {
    return targetMl > 0 && effectiveMl >= targetMl
}

package com.hydrotrack.app.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.ui.graphics.Color
import com.hydrotrack.app.R
import com.hydrotrack.app.domain.model.BeverageCategory
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

object WidgetRingRenderer {

    private val esLocale = Locale("es", "ES")

    fun createProgressRingBitmap(
        sizePx: Int,
        strokeWidthPx: Float,
        progressRatio: Float,
        trackColorArgb: Int,
        progressColorArgb: Int,
        overflowColorArgb: Int
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val inset = strokeWidthPx / 2f + 2f
        val rect = RectF(inset, inset, sizePx - inset, sizePx - inset)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeWidthPx
            strokeCap = Paint.Cap.ROUND
            color = trackColorArgb
        }
        canvas.drawArc(rect, -90f, 360f, false, trackPaint)

        val baseSweep = (progressRatio.coerceIn(0f, 1f)) * 360f
        if (baseSweep > 0f) {
            val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokeWidthPx
                strokeCap = Paint.Cap.ROUND
                color = progressColorArgb
            }
            canvas.drawArc(rect, -90f, baseSweep, false, progressPaint)
        }

        if (progressRatio > 1f) {
            val overflowSweep = ((progressRatio - 1f).coerceIn(0f, 1f)) * 360f
            val overflowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokeWidthPx * 0.58f
                strokeCap = Paint.Cap.ROUND
                color = overflowColorArgb
            }
            canvas.drawArc(rect, -90f, overflowSweep, false, overflowPaint)
        }

        return bitmap
    }

    fun formatMl(ml: Int): String {
        return NumberFormat.getIntegerInstance(esLocale).format(ml.coerceAtLeast(0))
    }

    fun computePercentage(effectiveMl: Int, targetMl: Int): Int {
        val safeTarget = targetMl.coerceAtLeast(1)
        return ((effectiveMl.toFloat() / safeTarget.toFloat()) * 100f)
            .roundToInt()
            .coerceAtLeast(0)
    }

    fun formatSummaryLine(effectiveMl: Int, targetMl: Int): String {
        val pct = computePercentage(effectiveMl, targetMl)
        return "${formatMl(effectiveMl)} ml • $pct%"
    }

    fun formatRemainingLine(effectiveMl: Int, targetMl: Int): String {
        val surplus = effectiveMl - targetMl
        return if (surplus > 0) {
            "+${formatMl(surplus)} ml"
        } else {
            val remaining = (targetMl - effectiveMl).coerceAtLeast(0)
            "Restante: ${formatMl(remaining)} ml"
        }
    }

    fun categoryButtonColor(category: BeverageCategory): Color {
        return when (category) {
            BeverageCategory.AGUA -> Color(0xFF0288D1)
            BeverageCategory.CAFE -> Color(0xFF795548)
            BeverageCategory.TE_INFUSION -> Color(0xFFAD6B2D)
            BeverageCategory.LECHE_BATIDO -> Color(0xFF2E7D32)
            BeverageCategory.ISOTONICA -> Color(0xFF00897B)
            BeverageCategory.ZUMO_NATURAL -> Color(0xFFEF6C00)
            BeverageCategory.REFRESCO -> Color(0xFF5E35B1)
        }
    }

    fun iconResFor(iconName: String): Int {
        return when (iconName) {
            "water_glass" -> R.drawable.ic_widget_water_glass
            "water_bottle" -> R.drawable.ic_widget_water_bottle
            "coffee" -> R.drawable.ic_widget_coffee
            "shake" -> R.drawable.ic_widget_shake
            "tea" -> R.drawable.ic_widget_tea
            "sports_drink" -> R.drawable.ic_widget_sports_drink
            "juice" -> R.drawable.ic_widget_juice
            "soda" -> R.drawable.ic_widget_soda
            else -> R.drawable.ic_widget_drop
        }
    }
}

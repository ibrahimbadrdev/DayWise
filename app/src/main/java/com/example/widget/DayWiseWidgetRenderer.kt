package com.example.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.roundToInt

object DayWiseWidgetRenderer {

    /**
     * Renders a compact, anti-aliased circular habit progress ring bitmap once per widget update
     * (well within RemoteViews bitmap memory limits).
     */
    fun renderProgressRing(
        progress: Float,
        completedCount: Int,
        totalCount: Int,
        trackColor: Int,
        progressColor: Int,
        primaryTextColor: Int,
        secondaryTextColor: Int,
        sizePx: Int = 220
    ): Bitmap {
        val safeProgress = progress.coerceIn(0f, 1f)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val strokeWidth = sizePx * 0.11f
        val padding = strokeWidth / 2f + sizePx * 0.04f
        val oval = RectF(padding, padding, sizePx - padding, sizePx - padding)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = trackColor
            this.strokeWidth = strokeWidth
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(oval, 0f, 360f, false, trackPaint)

        if (safeProgress > 0f) {
            val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = progressColor
                this.strokeWidth = strokeWidth
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawArc(oval, -90f, 360f * safeProgress, false, progressPaint)
        }

        val percentText = "${(safeProgress * 100f).roundToInt()}%"
        val percentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryTextColor
            textAlign = Paint.Align.CENTER
            textSize = sizePx * 0.24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val centerX = sizePx / 2f
        val percentY = sizePx * 0.49f
        canvas.drawText(percentText, centerX, percentY, percentPaint)

        val fractionText = "$completedCount/$totalCount"
        val fractionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryTextColor
            textAlign = Paint.Align.CENTER
            textSize = sizePx * 0.125f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText(fractionText, centerX, sizePx * 0.67f, fractionPaint)

        return bitmap
    }
}

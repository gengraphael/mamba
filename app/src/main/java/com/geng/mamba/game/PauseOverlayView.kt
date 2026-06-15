package com.geng.mamba.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

class PauseOverlayView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val circleDiameter = 120f
    private val circleRadius = circleDiameter / 2f
    private val symbolHeight = circleDiameter * 0.70f
    private val symbolWidth = circleDiameter * 0.55f
    private val barWidth = symbolWidth * 0.28f
    private val barGap = symbolWidth * 0.32f

    private val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(204, 128, 128, 128)
    }

    private val pausePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.WHITE
    }

    /**
     * Zeichnet den Pause-Kreis exakt mittig auf dem Screen.
     */
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val centerX = width / 2f
        val centerY = height / 2f

        canvas.drawCircle(centerX, centerY, circleRadius, circlePaint)
        drawPauseSymbol(canvas, centerX, centerY)
    }

    /**
     * Zeichnet zwei senkrechte Balken mittig in den Kreis.
     */
    private fun drawPauseSymbol(canvas: Canvas, centerX: Float, centerY: Float) {
        val top = centerY - symbolHeight / 2f
        val bottom = centerY + symbolHeight / 2f
        val leftBarLeft = centerX - barGap / 2f - barWidth
        val leftBarRight = centerX - barGap / 2f
        val rightBarLeft = centerX + barGap / 2f
        val rightBarRight = centerX + barGap / 2f + barWidth
        val cornerRadius = barWidth * 0.18f

        canvas.drawRoundRect(
            RectF(leftBarLeft, top, leftBarRight, bottom),
            cornerRadius,
            cornerRadius,
            pausePaint
        )
        canvas.drawRoundRect(
            RectF(rightBarLeft, top, rightBarRight, bottom),
            cornerRadius,
            cornerRadius,
            pausePaint
        )
    }
}

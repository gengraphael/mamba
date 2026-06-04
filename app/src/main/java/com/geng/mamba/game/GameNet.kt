package com.geng.mamba.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import androidx.core.content.ContextCompat

class GameNet(
    context: Context,
    private val points: List<Point>,
    private var fillcolor: Int
) : View(context) {


    private val paint = Paint().apply {
        color = ContextCompat.getColor(context, fillcolor)
        style = Paint.Style.FILL
    }

    /**
     * Zeichnet ein gefuelltes Polygon aus den uebergebenen Punkten.
     */
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (points.isEmpty()) return

        val path = Path().apply {
            moveTo(points[0].x.toFloat(), points[0].y.toFloat())
            for (i in 1 until points.size) {
                lineTo(points[i].x.toFloat(), points[i].y.toFloat())
            }
            close()
        }
        canvas.drawPath(path, paint)
    }
}

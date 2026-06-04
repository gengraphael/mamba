package com.geng.mamba.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import androidx.core.content.ContextCompat

class SpiderNetsView(
    context: Context,
    private val polygonsProvider: () -> List<List<Point>>,
    fillColor: Int
) : View(context) {
    private val paint = Paint().apply {
        color = ContextCompat.getColor(context, fillColor)
        style = Paint.Style.FILL
    }

    /**
     * Zeichnet alle aktuell gelieferten Spinnennetz-Polygone.
     */
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val polygons = polygonsProvider()
        if (polygons.isEmpty()) return

        polygons.forEach { points ->
            if (points.size < 3) return@forEach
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
}

package com.geng.mamba.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.Region
import android.graphics.RegionIterator
import android.view.View
import androidx.core.content.ContextCompat
import com.geng.mamba.R

class SpiderNetsView(
    context: Context,
    private val polygonsProvider: () -> List<List<Point>>,
    private val regionProvider: () -> Region?,
    private val segmentsProvider: () -> List<List<Point>>,
    fillColor: Int
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, fillColor)
        style = Paint.Style.FILL
        alpha = 185
    }
    private val segmentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.black)
        strokeWidth = 4f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    /**
     * Zeichnet die besetzte Netzflaeche und danach die dauerhaft sichtbaren Netzsegmente.
     */
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        drawOccupiedRegion(canvas)
        drawLegacyPolygons(canvas)
        drawNetSegments(canvas)
    }

    private fun drawOccupiedRegion(canvas: Canvas) {
        val region = regionProvider() ?: return
        val iterator = RegionIterator(region)
        val rect = Rect()
        while (iterator.next(rect)) {
            canvas.drawRect(rect, paint)
        }
    }

    private fun drawLegacyPolygons(canvas: Canvas) {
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

    private fun drawNetSegments(canvas: Canvas) {
        segmentsProvider().forEach { points ->
            if (points.size < 2) return@forEach
            val path = Path().apply {
                moveTo(points[0].x.toFloat(), points[0].y.toFloat())
                for (index in 1 until points.size) {
                    lineTo(points[index].x.toFloat(), points[index].y.toFloat())
                }
            }
            canvas.drawPath(path, segmentPaint)
        }
    }
}

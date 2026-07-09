package com.geng.mamba.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import androidx.core.content.ContextCompat
import com.geng.mamba.R

class GameNet(
    context: Context,
    private val points: List<Point>,
    private var fillcolor: Int
) : View(context) {


    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, fillcolor)
        style = Paint.Style.FILL
    }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.mamba_grid_blue)
        strokeWidth = GameVisualTuning.notebookGridStrokePx()
    }
    private val marginPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.mamba_grid_red)
        strokeWidth = GameVisualTuning.notebookMarginStrokePx()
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
        val bounds = RectF()
        path.computeBounds(bounds, true)

        canvas.save()
        canvas.clipPath(path)
        canvas.drawPath(path, paint)
        drawNotebookGrid(canvas, bounds)
        canvas.restore()
    }

    private fun drawNotebookGrid(canvas: Canvas, bounds: RectF) {
        val gridSize = GameVisualTuning.notebookGridSizePx()
        var x = bounds.left - (bounds.left % gridSize)
        while (x <= bounds.right) {
            canvas.drawLine(x, bounds.top, x, bounds.bottom, gridPaint)
            x += gridSize
        }

        var y = bounds.top - (bounds.top % gridSize)
        while (y <= bounds.bottom) {
            canvas.drawLine(bounds.left, y, bounds.right, y, gridPaint)
            y += gridSize
        }

        val marginX = bounds.left + GameVisualTuning.notebookMarginOffsetPx(bounds.width())
        canvas.drawLine(marginX, bounds.top, marginX, bounds.bottom, marginPaint)
    }
}

package com.geng.mamba.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import androidx.core.content.ContextCompat
import com.geng.mamba.R


class GameLine(context: Context) : View(context) {
    var _color = ContextCompat.getColor(context, R.color.black)
    var _strokeWidth = GameVisualTuning.lineStrokePx()
    var _style = Paint.Style.STROKE
    var _isAntiAlias = true

    private var paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = _color
        strokeWidth = _strokeWidth
        style = _style
        isAntiAlias = _isAntiAlias
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private var pointSegments = mutableListOf<List<Point>>()
    private val cachedPaths = mutableListOf<Path>()

    /**
     * Zeichnet die gespeicherten Punkte als zusammenhaengenden Pfad.
     */
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        cachedPaths.forEach { path ->
            canvas.drawPath(path, paint)
        }
    }

    fun setColor(newcolor: Int){
        _color = ContextCompat.getColor(context, newcolor)
        paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = _color
            strokeWidth = _strokeWidth
            style = _style
            isAntiAlias = _isAntiAlias
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
    }


    fun setStrokeWidth(newstrokeWidth: Float){
        _strokeWidth = newstrokeWidth
        paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = _color
            strokeWidth = _strokeWidth
            style = _style
            isAntiAlias = _isAntiAlias
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
    }


    /**
     * Ersetzt die Linienpunkte durch eine unabhaengige Kopie der uebergebenen Punkte.
     */
    fun setPoints(newPoints: List<Point>) {
        setPointSegments(if (newPoints.isEmpty()) emptyList() else listOf(newPoints))
    }

    /**
     * Ersetzt die Linienpunkte durch mehrere getrennte Teilpfade.
     */
    fun setPointSegments(newSegments: List<List<Point>>) {
        pointSegments.clear()
        pointSegments.addAll(
            newSegments
                .map { segment -> segment.map { it.deepCopy() } }
                .filter { it.size >= 2 }
        )
        rebuildPaths()
        postInvalidateOnAnimation()
    }

    private fun rebuildPaths() {
        cachedPaths.clear()
        pointSegments.forEach { points ->
            if (points.size < 2) {
                return@forEach
            }
            val path = Path()
            path.moveTo(points[0].x.toFloat(), points[0].y.toFloat())
            for (i in 1 until points.size) {
                path.lineTo(points[i].x.toFloat(), points[i].y.toFloat())
            }
            cachedPaths.add(path)
        }
    }
}


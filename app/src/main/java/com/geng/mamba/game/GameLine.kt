package com.geng.mamba.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import androidx.core.content.ContextCompat
import com.geng.mamba.R
import com.geng.mamba.helper.Masterdata


class GameLine(context: Context) : View(context) {
    var _color = ContextCompat.getColor(context, R.color.black)
    var _strokeWidth = 4f
    var _style = Paint.Style.STROKE
    var _isAntiAlias = true

    private var paint = Paint().apply {
        color = _color
        strokeWidth = _strokeWidth
        style = _style
        isAntiAlias = _isAntiAlias
    }

    private  var points = mutableListOf<Point>()

    /**
     * Zeichnet die gespeicherten Punkte als zusammenhaengenden Pfad.
     */
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val path = Path()
        if (points.isNotEmpty()) {
            path.moveTo(points[0].x.toFloat(), points[0].y.toFloat())
            for (i in 1 until points.size) {
                path.lineTo(points[i].x.toFloat(), points[i].y.toFloat())
            }
        }
        canvas.drawPath(path, paint)
    }

    fun setColor(newcolor: Int){
        _color = ContextCompat.getColor(context, newcolor)
        paint = Paint().apply {
            color = _color
            strokeWidth = _strokeWidth
            style = _style
            isAntiAlias = _isAntiAlias
        }
    }


    fun setStrokeWidth(newstrokeWidth: Float){
        _strokeWidth = newstrokeWidth
        paint = Paint().apply {
            color = _color
            strokeWidth = _strokeWidth
            style = _style
            isAntiAlias = _isAntiAlias
        }
    }


    /**
     * Ersetzt die Linienpunkte und zeichnet nur, solange die Spinnenlinie ungebissen ist.
     */
    fun setPoints(newPoints: List<Point>) {
        points.clear()
        if(Masterdata.spiderWayLineUnbiten){
            points.addAll(newPoints)
        }
        invalidate()
    }
}


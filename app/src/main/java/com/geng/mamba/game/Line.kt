package com.geng.mamba.game

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat

@SuppressLint("ViewConstructor")
class Line(context: Context, val linecolor:Int) : View(context) {
    var x1: Float = 0f
    var y1: Float = 0f
    var x2: Float = 0f
    var y2: Float = 0f
    var linestroke: Float = GameVisualTuning.lineStrokePx()

    private val paint  = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color  = ContextCompat.getColor(context, linecolor)
        strokeWidth = linestroke
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    /**
     * Zeichnet die Linie zwischen den gespeicherten Endpunkten.
     */
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawLine(x1, y1, x2, y2, paint)
    }

    /**
     * Aktualisiert beide Endpunkte der Linie.
     */
    fun updatePosition(_x1: Float, _y1: Float, _x2: Float, _y2: Float) {
        x1 = _x1
        y1 = _y1
        x2 = _x2
        y2 = _y2
    }

    fun setLineStroke(_linestroke: Float) {
        linestroke = _linestroke
        paint.strokeWidth = linestroke
        invalidate()
    }
}

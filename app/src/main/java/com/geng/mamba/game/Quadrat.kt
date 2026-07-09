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
class GameQuadrat(context: Context, val bgcolor:Int, val bordercolor:Int) : View(context) {
    var left: Float = 0f
    var right: Float = 0f
    var top: Float = 0f
    var bottom: Float = 0f

    private val fillPaint  = Paint().apply {
        color  = ContextCompat.getColor(context, bgcolor)
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint().apply {
        color = ContextCompat.getColor(context, bordercolor)
        strokeWidth = GameVisualTuning.borderStrokePx()
        style = Paint.Style.STROKE
    }

    /**
     * Zeichnet das Rechteck mit Fuellung und Rahmen.
     */
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(left, top, right, bottom, fillPaint)
        canvas.drawRect(left, top, right, bottom, borderPaint)
    }

    /**
     * Aktualisiert die Rechteckkoordinaten fuer den naechsten Zeichenvorgang.
     */
    fun updatePosition(_left: Float, _right: Float, _top: Float, _bottom: Float) {
        left = _left
        right = _right
        top = _top
        bottom = _bottom
    }
}

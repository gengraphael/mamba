package com.geng.mamba.game

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat

class CircleView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    var circleX: Float = 100f
    var circleY: Float = 100f
    var radius: Float = 50f

    private val paint = Paint().apply {
        color = Color.BLUE
        style = Paint.Style.FILL
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // Draw a circle at position (100, 100) with radius 50
        canvas.drawCircle(circleX, circleY, radius, paint)
    }

    fun setColor(activity: Activity, color: Int){
        paint.color = ContextCompat.getColor(activity, color)
    }

    fun setSize(size: Float) {
        radius = size/2
    }

    fun updatePosition(x: Float, y: Float) {
        circleX = x
        circleY = y
        invalidate() // Redraw the view
    }
}
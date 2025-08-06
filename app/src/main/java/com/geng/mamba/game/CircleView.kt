package com.geng.mamba.game

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat

/**
 * A simple view that draws a circle whose position, size and color can be modified.
 */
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
        canvas.drawCircle(circleX, circleY, radius, paint)
    }

    /**
     * Changes the fill color of the circle.
     *
     * @param activity the activity used to resolve the color resource
     * @param color the color resource identifier
     */
    fun setColor(activity: Activity, color: Int) {
        paint.color = ContextCompat.getColor(activity, color)
    }

    /**
     * Sets the diameter of the circle in pixels.
     *
     * @param size the desired diameter
     */
    fun setSize(size: Float) {
        radius = size / 2
    }

    /**
     * Updates the circle's position.
     *
     * @param x the x-coordinate in pixels
     * @param y the y-coordinate in pixels
     */
    fun updatePosition(x: Float, y: Float) {
        circleX = x
        circleY = y
        invalidate() // Redraw the view
    }
}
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
    var limits: Boolean = false
    var limitxmax: Float = 0f
    var limitxmin: Float = 0f
    var limitymax: Float = 0f
    var limitymin: Float = 0f

    private val paint = Paint().apply {
        color = Color.BLUE
        style = Paint.Style.FILL
    }

    /**
     * Zeichnet den Kreis an seiner aktuellen Position.
     */
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // Draw a circle at position (100, 100) with radius 50
        canvas.drawCircle(circleX, circleY, radius, paint)
    }

    fun setLimits(_limitxmin: Float, _limitxmax: Float, _limitymin: Float, _limitymax: Float){
        limitxmin = _limitxmin
        limitxmax = _limitxmax
        limitymin = _limitymin
        limitymax = _limitymax
        limits = true
    }

    fun setColor(activity: Activity, color: Int){
        paint.color = ContextCompat.getColor(activity, color)
    }

    fun setSize(size: Float) {
        radius = size/2
    }

    /**
     * Aktualisiert die Kreisposition und begrenzt sie optional auf gesetzte Limits.
     */
    fun updatePosition(x: Float, y: Float) {
        circleX = x
        circleY = y
        if(limits){
            if(x<limitxmin){
                circleX = limitxmin
            }
            if(x>limitxmax){
                circleX = limitxmax
            }
            if(y<limitymin){
                circleY = limitymin
            }
            if(y>limitymax){
                circleY = limitymax
            }
        }
    }

    /**
     * Fordert ein Neuzeichnen des Kreises an.
     */
    fun reDraw(){
        invalidate() // Redraw the view
    }

    /**
     * Prueft, ob der Kreis auf einem der gesetzten Limits liegt.
     */
    fun isAtBorder():Boolean{
        if (!limits) {
            return false
        }
        return floatEquals(circleX, limitxmin) ||
            floatEquals(circleX, limitxmax) ||
            floatEquals(circleY, limitymin) ||
            floatEquals(circleY, limitymax)
    }


    /**
     * Vergleicht zwei Float-Werte mit einer kleinen Toleranz.
     */
    fun floatEquals(a: Float, b: Float, epsilon: Float = 1e-6f): Boolean {
        return kotlin.math.abs(a - b) < epsilon
    }

}

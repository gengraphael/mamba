package com.geng.mamba.game

import android.content.Context
import android.graphics.drawable.Animatable
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatImageView
import com.geng.mamba.R
import kotlin.math.abs

class SpiderView(context: Context, attrs: AttributeSet?) : AppCompatImageView(context, attrs) {
    var centerX: Float = 100f
    var centerY: Float = 100f
    var radius: Float = 50f
    private var limits: Boolean = false
    private var limitxmax: Float = 0f
    private var limitxmin: Float = 0f
    private var limitymax: Float = 0f
    private var limitymin: Float = 0f

    init {
        setImageResource(R.drawable.spider_animated)
        scaleType = ScaleType.FIT_CENTER
    }

    fun setLimits(_limitxmin: Float, _limitxmax: Float, _limitymin: Float, _limitymax: Float) {
        limitxmin = _limitxmin
        limitxmax = _limitxmax
        limitymin = _limitymin
        limitymax = _limitymax
        limits = true
    }

    fun setSize(size: Float) {
        radius = size / 2f
        val params = layoutParams
        if (params != null) {
            params.width = size.toInt()
            params.height = size.toInt()
            layoutParams = params
        }
        requestLayout()
    }

    fun updatePosition(x: Float, y: Float) {
        centerX = x
        centerY = y
        if (limits) {
            if (x < limitxmin) {
                centerX = limitxmin
            }
            if (x > limitxmax) {
                centerX = limitxmax
            }
            if (y < limitymin) {
                centerY = limitymin
            }
            if (y > limitymax) {
                centerY = limitymax
            }
        }
        this.x = centerX - radius
        this.y = centerY - radius
    }

    fun setMoving(moving: Boolean) {
        val animatable = drawable as? Animatable
        if (moving) {
            animatable?.start()
        } else {
            animatable?.stop()
        }
    }

    fun reDraw() {
        invalidate()
    }

    fun isAtBorder(): Boolean {
        if (!limits) {
            return false
        }
        return floatEquals(centerX, limitxmin) ||
            floatEquals(centerX, limitxmax) ||
            floatEquals(centerY, limitymin) ||
            floatEquals(centerY, limitymax)
    }

    private fun floatEquals(a: Float, b: Float, epsilon: Float = 1e-6f): Boolean {
        return abs(a - b) < epsilon
    }
}

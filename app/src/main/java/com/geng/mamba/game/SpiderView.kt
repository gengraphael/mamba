package com.geng.mamba.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import androidx.appcompat.content.res.AppCompatResources
import com.geng.mamba.R
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class SpiderView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    var centerX: Float = 100f
    var centerY: Float = 100f
    var radius: Float = 50f
    private var limits: Boolean = false
    private var limitxmax: Float = 0f
    private var limitxmin: Float = 0f
    private var limitymax: Float = 0f
    private var limitymin: Float = 0f
    private var isMoving: Boolean = false

    private val spiderDrawable: Drawable? =
        AppCompatResources.getDrawable(context, R.drawable.spider_body)
    private val legPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 4f
        color = 0xFF1F1F1F.toInt()
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val legAngles = listOf(20f, 45f, 70f, 100f, 260f, 290f, 315f, 340f)
    private val legPhaseOffsets = listOf(0f, 0.7f, 1.4f, 2.1f, 0.35f, 1.05f, 1.75f, 2.45f)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = radius * 2f
        val halfSize = size / 2f
        val left = centerX - halfSize
        val top = centerY - halfSize
        val right = centerX + halfSize
        val bottom = centerY + halfSize

        drawLegs(canvas)

        spiderDrawable?.let { drawable ->
            drawable.setBounds(left.toInt(), top.toInt(), right.toInt(), bottom.toInt())
            drawable.draw(canvas)
        }
    }

    private fun drawLegs(canvas: Canvas) {
        val legLength = radius * 0.9f
        val wiggleAmplitude = if (isMoving) 8f else 0f
        val time = System.currentTimeMillis() / 120f

        for ((index, baseAngle) in legAngles.withIndex()) {
            val wiggle = sin(time + legPhaseOffsets[index]) * wiggleAmplitude
            val angle = Math.toRadians((baseAngle + wiggle).toDouble())
            val startX = centerX + cos(angle) * (radius * 0.6f)
            val startY = centerY + sin(angle) * (radius * 0.6f)
            val endX = centerX + cos(angle) * (radius * 0.6f + legLength)
            val endY = centerY + sin(angle) * (radius * 0.6f + legLength)
            canvas.drawLine(startX.toFloat(), startY.toFloat(), endX.toFloat(), endY.toFloat(), legPaint)
        }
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
    }

    fun setMoving(moving: Boolean) {
        isMoving = moving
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

package com.geng.mamba.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import com.geng.mamba.helper.Masterdata
import kotlin.math.cos
import kotlin.math.sin

class SpiderView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private var spiderX: Float = 100f
    private var spiderY: Float = 100f
    private var size: Float = 50f
    private var limits: Boolean = false
    private var limitxmax: Float = 0f
    private var limitxmin: Float = 0f
    private var limitymax: Float = 0f
    private var limitymin: Float = 0f
    private var isMoving: Boolean = false
    private var direction: Masterdata.MoveDirection = Masterdata.MoveDirection.WEST

    private val legPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        strokeWidth = 4f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(54, 39, 25)
        style = Paint.Style.FILL
    }
    private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(190, 150, 110)
        style = Paint.Style.FILL
    }
    private val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val pupilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.FILL
    }

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bodyRadius = size * 0.28f
        val headRadius = size * 0.19f
        val time = SystemClock.uptimeMillis().toFloat()
        val legSwing = if (isMoving) sin(time / 140f) * 12f else 0f
        val directionAngle = when (direction) {
            Masterdata.MoveDirection.NORTH -> -90f
            Masterdata.MoveDirection.SOUTH -> 90f
            Masterdata.MoveDirection.EAST -> 0f
            Masterdata.MoveDirection.WEST -> 180f
        }

        canvas.save()
        canvas.translate(spiderX, spiderY)
        canvas.rotate(directionAngle)

        val legSpacing = bodyRadius * 0.55f
        val legBaseX = bodyRadius * 0.45f
        val thighLength = size * 0.32f
        val shinLength = size * 0.25f

        for (index in 0 until 4) {
            val baseY = (index - 1.5f) * legSpacing
            val baseAngle = 35f + index * 12f
            drawLeg(canvas, legBaseX, baseY, thighLength, shinLength, baseAngle + legSwing, 1f)
            drawLeg(canvas, -legBaseX, baseY, thighLength, shinLength, -baseAngle - legSwing, -1f)
        }

        canvas.drawCircle(0f, 0f, bodyRadius, bodyPaint)
        canvas.drawCircle(bodyRadius * 0.8f, 0f, headRadius, headPaint)

        val eyeOffsetX = bodyRadius * 0.95f
        val eyeOffsetY = headRadius * 0.4f
        val eyeRadius = headRadius * 0.28f
        canvas.drawCircle(eyeOffsetX, -eyeOffsetY, eyeRadius, eyePaint)
        canvas.drawCircle(eyeOffsetX, eyeOffsetY, eyeRadius, eyePaint)
        val pupilRadius = eyeRadius * 0.45f
        canvas.drawCircle(eyeOffsetX + eyeRadius * 0.2f, -eyeOffsetY, pupilRadius, pupilPaint)
        canvas.drawCircle(eyeOffsetX + eyeRadius * 0.2f, eyeOffsetY, pupilRadius, pupilPaint)

        canvas.restore()

        if (isMoving) {
            postInvalidateOnAnimation()
        }
    }

    private fun drawLeg(
        canvas: Canvas,
        baseX: Float,
        baseY: Float,
        thighLength: Float,
        shinLength: Float,
        angleDegrees: Float,
        side: Float
    ) {
        val radians = Math.toRadians(angleDegrees.toDouble())
        val kneeX = baseX + cos(radians).toFloat() * thighLength
        val kneeY = baseY + sin(radians).toFloat() * thighLength
        val footAngle = Math.toRadians((angleDegrees + side * 18f).toDouble())
        val footX = kneeX + cos(footAngle).toFloat() * shinLength
        val footY = kneeY + sin(footAngle).toFloat() * shinLength
        canvas.drawLine(baseX, baseY, kneeX, kneeY, legPaint)
        canvas.drawLine(kneeX, kneeY, footX, footY, legPaint)
    }

    fun setLimits(_limitxmin: Float, _limitxmax: Float, _limitymin: Float, _limitymax: Float) {
        limitxmin = _limitxmin
        limitxmax = _limitxmax
        limitymin = _limitymin
        limitymax = _limitymax
        limits = true
    }

    fun setSize(newSize: Float) {
        size = newSize
    }

    fun updatePosition(x: Float, y: Float) {
        spiderX = x
        spiderY = y
        if (limits) {
            if (x < limitxmin) {
                spiderX = limitxmin
            }
            if (x > limitxmax) {
                spiderX = limitxmax
            }
            if (y < limitymin) {
                spiderY = limitymin
            }
            if (y > limitymax) {
                spiderY = limitymax
            }
        }
    }

    fun setMoving(moving: Boolean) {
        if (isMoving != moving) {
            isMoving = moving
            if (isMoving) {
                postInvalidateOnAnimation()
            }
        }
    }

    fun setDirection(newDirection: Masterdata.MoveDirection) {
        direction = newDirection
    }

    fun reDraw() {
        invalidate()
    }

    fun isAtBorder(): Boolean {
        if (!limits) {
            return false
        }
        return floatEquals(spiderX, limitxmin) ||
            floatEquals(spiderX, limitxmax) ||
            floatEquals(spiderY, limitymin) ||
            floatEquals(spiderY, limitymax)
    }

    private fun floatEquals(a: Float, b: Float, epsilon: Float = 1e-6f): Boolean {
        return kotlin.math.abs(a - b) < epsilon
    }
}

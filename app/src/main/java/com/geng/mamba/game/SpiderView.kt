package com.geng.mamba.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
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
        strokeWidth = 6f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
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
        val bodyRadius = size * 0.32f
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
        val legBaseX = bodyRadius * 0.5f
        val thighLength = size * 0.36f
        val shinLength = size * 0.28f

        for (index in 0 until 4) {
            val baseY = (index - 1.5f) * legSpacing
            val baseAngle = 35f + index * 12f
            drawLeg(canvas, legBaseX, baseY, thighLength, shinLength, baseAngle + legSwing, 1f)
            drawLeg(canvas, -legBaseX, baseY, thighLength, shinLength, -baseAngle - legSwing, -1f)
        }

        drawFuzzyBody(canvas, bodyRadius)

        val eyeOffsetX = bodyRadius * 0.35f
        val eyeOffsetY = bodyRadius * 0.2f
        val eyeRadius = bodyRadius * 0.28f
        canvas.drawCircle(eyeOffsetX, -eyeOffsetY, eyeRadius, eyePaint)
        canvas.drawCircle(eyeOffsetX, eyeOffsetY, eyeRadius, eyePaint)
        val pupilRadius = eyeRadius * 0.4f
        canvas.drawCircle(eyeOffsetX + eyeRadius * 0.1f, -eyeOffsetY, pupilRadius, pupilPaint)
        canvas.drawCircle(eyeOffsetX + eyeRadius * 0.1f, eyeOffsetY, pupilRadius, pupilPaint)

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
        val footAngle = Math.toRadians((angleDegrees + side * 22f).toDouble())
        val footX = kneeX + cos(footAngle).toFloat() * shinLength
        val footY = kneeY + sin(footAngle).toFloat() * shinLength
        val controlX = (baseX + kneeX) / 2f + side * 6f
        val controlY = (baseY + kneeY) / 2f + side * 6f
        val path = Path().apply {
            moveTo(baseX, baseY)
            quadTo(controlX, controlY, kneeX, kneeY)
            quadTo((kneeX + footX) / 2f, (kneeY + footY) / 2f, footX, footY)
        }
        canvas.drawPath(path, legPaint)
    }

    private fun drawFuzzyBody(canvas: Canvas, bodyRadius: Float) {
        val spikes = 18
        val innerRadius = bodyRadius * 0.9f
        val outerRadius = bodyRadius * 1.12f
        val path = Path()
        for (index in 0..spikes) {
            val angle = (index.toFloat() / spikes) * (Math.PI * 2.0)
            val radius = if (index % 2 == 0) outerRadius else innerRadius
            val x = cos(angle).toFloat() * radius
            val y = sin(angle).toFloat() * radius
            if (index == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }
        path.close()
        canvas.drawPath(path, bodyPaint)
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

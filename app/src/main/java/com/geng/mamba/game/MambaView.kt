package com.geng.mamba.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.geng.mamba.R
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

class MambaView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    data class Config(
        val headLength: Float,
        val middleLength: Float,
        val middleCount: Int,
        val tailLength: Float,
        val bodyWidth: Float
    ) {
        val totalLength: Float
            get() = headLength + (middleLength * middleCount) + tailLength
    }

    private val points = mutableListOf<PointF>()
    private var config = Config(60f, 30f, 6, 50f, 24f)
    private var limitxmin = 0f
    private var limitxmax = 0f
    private var limitymin = 0f
    private var limitymax = 0f
    private var limits = false

    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val bodyHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val tailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val pupilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
        updatePaints()
    }

    fun setLimits(_limitxmin: Float, _limitxmax: Float, _limitymin: Float, _limitymax: Float) {
        limitxmin = _limitxmin
        limitxmax = _limitxmax
        limitymin = _limitymin
        limitymax = _limitymax
        limits = true
    }

    fun setConfig(newConfig: Config) {
        config = newConfig
        updatePaints()
        invalidate()
    }

    fun reset(position: PointF, direction: PointF) {
        points.clear()
        val dirLength = hypot(direction.x, direction.y)
        val unit = if (dirLength > 0f) {
            PointF(direction.x / dirLength, direction.y / dirLength)
        } else {
            PointF(1f, 0f)
        }
        val spacing = min(config.bodyWidth * 0.6f, config.middleLength)
        val start = clamp(position)
        points.add(start)
        var total = 0f
        var cursor = PointF(start.x, start.y)
        while (total < config.totalLength) {
            cursor = PointF(cursor.x - unit.x * spacing, cursor.y - unit.y * spacing)
            points.add(clamp(cursor))
            total += spacing
        }
        invalidate()
    }

    fun updatePosition(x: Float, y: Float) {
        val clamped = clamp(PointF(x, y))
        if (points.isEmpty()) {
            reset(clamped, PointF(1f, 0f))
            return
        }
        val head = points.first()
        if (head.x == clamped.x && head.y == clamped.y) {
            return
        }
        points.add(0, clamped)
        trimToLength()
        invalidate()
    }

    fun reDraw() {
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (points.size < 2) {
            return
        }

        val bodyPath = Path()
        bodyPath.moveTo(points[0].x, points[0].y)
        for (i in 1 until points.size) {
            bodyPath.lineTo(points[i].x, points[i].y)
        }

        canvas.drawPath(bodyPath, bodyPaint)
        canvas.drawPath(bodyPath, bodyHighlightPaint)
        drawTail(canvas)
        drawHead(canvas)
    }

    private fun drawHead(canvas: Canvas) {
        val head = points[0]
        val next = points.getOrNull(1) ?: head
        val angle = atan2(head.y - next.y, head.x - next.x)
        val headWidth = config.bodyWidth * 1.25f
        val headLength = config.headLength
        canvas.save()
        canvas.translate(head.x, head.y)
        canvas.rotate(Math.toDegrees(angle).toFloat())
        val headRect = RectF(0f, -headWidth / 2f, headLength, headWidth / 2f)
        canvas.drawOval(headRect, headPaint)

        val eyeOffsetX = headLength * 0.65f
        val eyeOffsetY = headWidth * 0.22f
        val eyeRadius = headWidth * 0.14f
        val pupilRadius = eyeRadius * 0.5f
        canvas.drawCircle(eyeOffsetX, -eyeOffsetY, eyeRadius, eyePaint)
        canvas.drawCircle(eyeOffsetX, eyeOffsetY, eyeRadius, eyePaint)
        canvas.drawCircle(eyeOffsetX, -eyeOffsetY, pupilRadius, pupilPaint)
        canvas.drawCircle(eyeOffsetX, eyeOffsetY, pupilRadius, pupilPaint)
        canvas.restore()
    }

    private fun drawTail(canvas: Canvas) {
        val tail = points.last()
        val prev = points.getOrNull(points.size - 2) ?: tail
        val angle = atan2(tail.y - prev.y, tail.x - prev.x)
        val tailWidth = config.bodyWidth * 0.5f
        canvas.save()
        canvas.translate(tail.x, tail.y)
        canvas.rotate(Math.toDegrees(angle).toFloat())
        val tailPath = Path()
        tailPath.moveTo(0f, 0f)
        tailPath.lineTo(-config.tailLength, tailWidth / 2f)
        tailPath.lineTo(-config.tailLength, -tailWidth / 2f)
        tailPath.close()
        canvas.drawPath(tailPath, tailPaint)
        canvas.restore()
    }

    private fun trimToLength() {
        var remaining = config.totalLength
        var index = 0
        while (index < points.size - 1) {
            val current = points[index]
            val next = points[index + 1]
            val segment = hypot((next.x - current.x), (next.y - current.y))
            if (segment <= 0f) {
                points.removeAt(index + 1)
                continue
            }
            if (segment <= remaining) {
                remaining -= segment
                index++
            } else {
                val ratio = remaining / segment
                val newTail = PointF(
                    current.x + (next.x - current.x) * ratio,
                    current.y + (next.y - current.y) * ratio
                )
                val keep = points.subList(0, index + 1).toMutableList()
                keep.add(newTail)
                points.clear()
                points.addAll(keep)
                return
            }
        }
    }

    private fun updatePaints() {
        bodyPaint.strokeWidth = config.bodyWidth
        bodyPaint.color = ContextCompat.getColor(context, R.color.mamba_body)
        bodyHighlightPaint.strokeWidth = config.bodyWidth * 0.55f
        bodyHighlightPaint.color = ContextCompat.getColor(context, R.color.mamba_highlight)
        headPaint.color = ContextCompat.getColor(context, R.color.mamba_head)
        tailPaint.color = ContextCompat.getColor(context, R.color.mamba_body)
        eyePaint.color = ContextCompat.getColor(context, R.color.mamba_eye)
        pupilPaint.color = ContextCompat.getColor(context, R.color.mamba_pupil)
    }

    private fun clamp(point: PointF): PointF {
        if (!limits) {
            return point
        }
        return PointF(
            point.x.coerceIn(limitxmin, limitxmax),
            point.y.coerceIn(limitymin, limitymax)
        )
    }
}

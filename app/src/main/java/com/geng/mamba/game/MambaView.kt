package com.geng.mamba.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.geng.mamba.R
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

class MambaView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private val pathPoints = ArrayDeque<PointF>()
    private var headLength = 80f
    private var headRadius = 30f
    private var bodyRadius = 24f
    private var tailRadius = 12f
    private var segmentSpacing = 30f
    private var middleCount = 6
    private var tailCount = 5
    private var lastDirection = PointF(1f, 0f)

    private var headColor: Int = 0
    private var bodyColor: Int = 0

    private var limits: Boolean = false
    private var limitxmax: Float = 0f
    private var limitxmin: Float = 0f
    private var limitymax: Float = 0f
    private var limitymin: Float = 0f

    private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = ContextCompat.getColor(context, R.color.white)
    }
    private val pupilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = ContextCompat.getColor(context, R.color.black)
    }
    private val tonguePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = ContextCompat.getColor(context, R.color.black)
    }

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
    }

    fun setLimits(_limitxmin: Float, _limitxmax: Float, _limitymin: Float, _limitymax: Float) {
        limitxmin = _limitxmin
        limitxmax = _limitxmax
        limitymin = _limitymin
        limitymax = _limitymax
        limits = true
    }

    fun setColors(context: Context, bodyColorRes: Int, headColorRes: Int) {
        bodyColor = ContextCompat.getColor(context, bodyColorRes)
        headColor = ContextCompat.getColor(context, headColorRes)
        updateShaders()
    }

    fun setSegmentConfig(
        headLength: Float,
        headRadius: Float,
        bodyRadius: Float,
        tailRadius: Float,
        segmentSpacing: Float,
        middleCount: Int,
        tailCount: Int
    ) {
        this.headLength = headLength
        this.headRadius = headRadius
        this.bodyRadius = bodyRadius
        this.tailRadius = tailRadius
        this.segmentSpacing = max(1f, min(segmentSpacing, bodyRadius * 1.2f))
        this.middleCount = max(1, middleCount)
        this.tailCount = max(1, tailCount)
        updateShaders()
    }

    fun updatePosition(x: Float, y: Float) {
        val adjusted = clampPosition(x, y)
        if (pathPoints.isEmpty()) {
            pathPoints.add(PointF(adjusted.x, adjusted.y))
        } else {
            val last = pathPoints.last()
            val distance = hypot(adjusted.x - last.x, adjusted.y - last.y)
            if (distance > segmentSpacing * 0.2f) {
                pathPoints.add(PointF(adjusted.x, adjusted.y))
                lastDirection = PointF((adjusted.x - last.x) / distance, (adjusted.y - last.y) / distance)
            } else {
                last.x = adjusted.x
                last.y = adjusted.y
            }
        }
        ensureMinimumLength()
    }

    fun reDraw() {
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (pathPoints.isEmpty()) {
            return
        }
        val headPoint = pathPoints.last()
        val direction = resolveDirection()

        drawTail(canvas)
        drawMiddle(canvas)
        drawHead(canvas, headPoint, direction)
    }

    private fun drawHead(canvas: Canvas, headPoint: PointF, direction: Float) {
        canvas.save()
        canvas.translate(headPoint.x, headPoint.y)
        canvas.rotate(Math.toDegrees(direction.toDouble()).toFloat())
        val headRect = RectF(
            -headLength / 2f,
            -headRadius,
            headLength / 2f,
            headRadius
        )
        canvas.drawOval(headRect, headPaint)
        drawFace(canvas)
        canvas.restore()
    }

    private fun drawFace(canvas: Canvas) {
        val eyeOffsetX = headLength * 0.15f
        val eyeOffsetY = headRadius * 0.35f
        val eyeRadius = headRadius * 0.2f
        canvas.drawCircle(eyeOffsetX, -eyeOffsetY, eyeRadius, eyePaint)
        canvas.drawCircle(eyeOffsetX, eyeOffsetY, eyeRadius, eyePaint)
        val pupilRadius = eyeRadius * 0.5f
        canvas.drawCircle(eyeOffsetX + eyeRadius * 0.2f, -eyeOffsetY, pupilRadius, pupilPaint)
        canvas.drawCircle(eyeOffsetX + eyeRadius * 0.2f, eyeOffsetY, pupilRadius, pupilPaint)

        val tongue = Path().apply {
            moveTo(headLength / 2f, 0f)
            lineTo(headLength / 2f + headRadius * 0.6f, -headRadius * 0.2f)
            moveTo(headLength / 2f, 0f)
            lineTo(headLength / 2f + headRadius * 0.6f, headRadius * 0.2f)
        }
        canvas.drawPath(tongue, tonguePaint)
    }

    private fun drawMiddle(canvas: Canvas) {
        val totalSegments = middleCount
        for (i in 0 until totalSegments) {
            val distance = segmentStartOffset() + segmentSpacing * (i + 1)
            val pos = pointAtDistance(distance)
            val direction = directionAtDistance(distance)
            drawBodySegment(canvas, pos, direction, bodyRadius)
        }
    }

    private fun drawTail(canvas: Canvas) {
        for (i in 0 until tailCount) {
            val tailStart = middleCount - 0.4f
            val distance = segmentStartOffset() + segmentSpacing * (tailStart + i + 1f)
            val pos = pointAtDistance(distance)
            val direction = directionAtDistance(distance)
            val t = if (tailCount <= 1) 1f else i.toFloat() / (tailCount - 1).toFloat()
            val radius = lerp(bodyRadius * 0.85f, tailRadius, t)
            drawBodySegment(canvas, pos, direction, radius)
        }
    }

    private fun resolveDirection(): Float {
        if (pathPoints.size < 2) {
            return 0f
        }
        val last = pathPoints.last()
        val prev = pathPoints.elementAt(pathPoints.size - 2)
        return atan2(last.y - prev.y, last.x - prev.x)
    }

    private fun pointAtDistance(distance: Float): PointF {
        if (pathPoints.size == 1) {
            return pathPoints.first()
        }
        var remaining = distance
        for (i in pathPoints.size - 1 downTo 1) {
            val p1 = pathPoints.elementAt(i)
            val p0 = pathPoints.elementAt(i - 1)
            val segmentLength = hypot(p1.x - p0.x, p1.y - p0.y)
            if (segmentLength <= 0f) {
                continue
            }
            if (remaining <= segmentLength) {
                val ratio = remaining / segmentLength
                return PointF(
                    p1.x + (p0.x - p1.x) * ratio,
                    p1.y + (p0.y - p1.y) * ratio
                )
            }
            remaining -= segmentLength
        }
        return pathPoints.first()
    }

    private fun directionAtDistance(distance: Float): Float {
        val delta = max(1f, segmentSpacing * 0.3f)
        val p1 = pointAtDistance(distance)
        val p2 = pointAtDistance(distance + delta)
        return atan2(p2.y - p1.y, p2.x - p1.x)
    }

    private fun ensureMinimumLength() {
        val requiredLength = segmentStartOffset() + segmentSpacing * (middleCount + tailCount + 2)
        var length = totalPathLength()
        var tailDirection = lastDirection
        if (pathPoints.size >= 2) {
            val first = pathPoints.first()
            val second = pathPoints.elementAt(1)
            val segmentLength = hypot(second.x - first.x, second.y - first.y)
            if (segmentLength > 0f) {
                tailDirection = PointF((first.x - second.x) / segmentLength, (first.y - second.y) / segmentLength)
            }
        }
        while (length < requiredLength) {
            val tail = pathPoints.first()
            val extension = segmentSpacing
            val newTail = PointF(
                tail.x + tailDirection.x * extension,
                tail.y + tailDirection.y * extension
            )
            pathPoints.addFirst(newTail)
            length += extension
        }
    }

    private fun totalPathLength(): Float {
        var length = 0f
        for (i in pathPoints.size - 1 downTo 1) {
            val p1 = pathPoints.elementAt(i)
            val p0 = pathPoints.elementAt(i - 1)
            length += hypot(p1.x - p0.x, p1.y - p0.y)
        }
        return length
    }

    private fun segmentStartOffset(): Float {
        return max(headRadius * 0.9f, headLength * 0.35f)
    }

    private fun clampPosition(x: Float, y: Float): PointF {
        if (!limits) {
            return PointF(x, y)
        }
        return PointF(
            min(limitxmax, max(limitxmin, x)),
            min(limitymax, max(limitymin, y))
        )
    }

    private fun updateShaders() {
        val lighterHead = lighten(headColor, 0.25f)
        val darkerHead = darken(headColor, 0.25f)
        headPaint.shader = LinearGradient(
            0f,
            -headRadius,
            0f,
            headRadius,
            intArrayOf(lighterHead, headColor, darkerHead),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        bodyPaint.shader = headPaint.shader
    }

    private fun lighten(color: Int, factor: Float): Int {
        val r = min(255f, ((color shr 16) and 0xFF) + 255f * factor).toInt()
        val g = min(255f, ((color shr 8) and 0xFF) + 255f * factor).toInt()
        val b = min(255f, (color and 0xFF) + 255f * factor).toInt()
        return (color and -0x1000000) or (r shl 16) or (g shl 8) or b
    }

    private fun darken(color: Int, factor: Float): Int {
        val r = max(0f, ((color shr 16) and 0xFF) - 255f * factor).toInt()
        val g = max(0f, ((color shr 8) and 0xFF) - 255f * factor).toInt()
        val b = max(0f, (color and 0xFF) - 255f * factor).toInt()
        return (color and -0x1000000) or (r shl 16) or (g shl 8) or b
    }

    private fun lerp(start: Float, end: Float, t: Float): Float {
        return start + (end - start) * t
    }

    private fun drawBodySegment(canvas: Canvas, position: PointF, direction: Float, radius: Float) {
        val segmentLength = max(radius * 2.2f, segmentSpacing * 1.4f)
        canvas.save()
        canvas.translate(position.x, position.y)
        canvas.rotate(Math.toDegrees(direction.toDouble()).toFloat())
        val rect = RectF(-segmentLength / 2f, -radius, segmentLength / 2f, radius)
        canvas.drawRoundRect(rect, radius, radius, bodyPaint)
        canvas.restore()
    }
}

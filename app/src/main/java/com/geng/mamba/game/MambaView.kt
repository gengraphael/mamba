package com.geng.mamba.game

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.geng.mamba.R
import kotlin.math.abs
import kotlin.math.hypot

class MambaView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private var headLength: Float = 0f
    private var segmentLength: Float = 0f
    private var tailLength: Float = 0f
    private var segmentThickness: Float = 0f
    private var middleCount: Int = 0

    private var limits: Boolean = false
    private var limitxmax: Float = 0f
    private var limitxmin: Float = 0f
    private var limitymax: Float = 0f
    private var limitymin: Float = 0f

    private val pathPoints = ArrayList<PointF>()

    private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val tailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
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

    fun setColors(activity: Activity) {
        headPaint.color = ContextCompat.getColor(activity, R.color.mamba_head)
        bodyPaint.color = ContextCompat.getColor(activity, R.color.mamba_body)
        tailPaint.color = ContextCompat.getColor(activity, R.color.mamba_tail)
        outlinePaint.color = ContextCompat.getColor(activity, R.color.mamba_outline)
        eyePaint.color = ContextCompat.getColor(activity, R.color.mamba_eye)
    }

    fun setSegmentConfig(
        headLength: Float,
        segmentLength: Float,
        tailLength: Float,
        segmentThickness: Float,
        middleCount: Int
    ) {
        this.headLength = headLength
        this.segmentLength = segmentLength
        this.tailLength = tailLength
        this.segmentThickness = segmentThickness
        this.middleCount = middleCount
        outlinePaint.strokeWidth = segmentThickness * 0.12f
        ensurePathCapacity()
    }

    fun updatePosition(x: Float, y: Float) {
        val clamped = clampToLimits(x, y)
        if (pathPoints.isEmpty() || !pointsMatch(pathPoints.first(), clamped)) {
            pathPoints.add(0, clamped)
        }
        trimPathToLength(requiredPathLength())
    }

    fun resetPath(x: Float, y: Float) {
        val clamped = clampToLimits(x, y)
        pathPoints.clear()
        pathPoints.add(clamped)
    }

    fun reDraw() {
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (pathPoints.isEmpty() || headLength <= 0f || segmentThickness <= 0f) {
            return
        }

        val headCenter = pointAtDistance(headLength / 2f)
        drawSegment(canvas, headCenter, headLength, segmentThickness, headPaint, outlinePaint)
        drawEye(canvas, headCenter, headLength, segmentThickness)

        var offset = headLength
        repeat(middleCount) {
            val center = pointAtDistance(offset + segmentLength / 2f)
            drawSegment(canvas, center, segmentLength, segmentThickness, bodyPaint, outlinePaint)
            offset += segmentLength
        }

        val tailCenter = pointAtDistance(offset + tailLength / 2f)
        drawSegment(
            canvas,
            tailCenter,
            tailLength,
            segmentThickness * 0.85f,
            tailPaint,
            outlinePaint
        )
    }

    private fun clampToLimits(x: Float, y: Float): PointF {
        var clampedX = x
        var clampedY = y
        if (limits) {
            if (clampedX < limitxmin) clampedX = limitxmin
            if (clampedX > limitxmax) clampedX = limitxmax
            if (clampedY < limitymin) clampedY = limitymin
            if (clampedY > limitymax) clampedY = limitymax
        }
        return PointF(clampedX, clampedY)
    }

    private fun requiredPathLength(): Float {
        return headLength + (middleCount * segmentLength) + tailLength + segmentLength
    }

    private fun ensurePathCapacity() {
        if (pathPoints.isEmpty()) {
            pathPoints.add(PointF(0f, 0f))
        }
    }

    private fun trimPathToLength(maxLength: Float) {
        var total = 0f
        var index = 0
        while (index < pathPoints.size - 1) {
            val current = pathPoints[index]
            val next = pathPoints[index + 1]
            val dist = distance(current, next)
            total += dist
            if (total > maxLength) {
                pathPoints.subList(index + 1, pathPoints.size).clear()
                break
            }
            index++
        }
    }

    private fun pointAtDistance(distance: Float): SegmentPoint {
        var remaining = distance
        if (pathPoints.size == 1) {
            return SegmentPoint(pathPoints.first(), Direction.EAST)
        }
        for (i in 0 until pathPoints.size - 1) {
            val start = pathPoints[i]
            val end = pathPoints[i + 1]
            val segmentDistance = distance(start, end)
            if (segmentDistance <= 0f) continue
            if (remaining <= segmentDistance) {
                val ratio = remaining / segmentDistance
                val x = start.x + (end.x - start.x) * ratio
                val y = start.y + (end.y - start.y) * ratio
                val direction = if (abs(end.x - start.x) >= abs(end.y - start.y)) {
                    if (end.x >= start.x) Direction.EAST else Direction.WEST
                } else {
                    if (end.y >= start.y) Direction.SOUTH else Direction.NORTH
                }
                return SegmentPoint(PointF(x, y), direction)
            }
            remaining -= segmentDistance
        }
        val last = pathPoints.last()
        return SegmentPoint(last, Direction.SOUTH)
    }

    private fun drawSegment(
        canvas: Canvas,
        segmentPoint: SegmentPoint,
        length: Float,
        thickness: Float,
        fillPaint: Paint,
        strokePaint: Paint
    ) {
        val halfLength = length / 2f
        val halfThickness = thickness / 2f
        val rect = when (segmentPoint.direction) {
            Direction.EAST, Direction.WEST -> RectF(
                segmentPoint.point.x - halfLength,
                segmentPoint.point.y - halfThickness,
                segmentPoint.point.x + halfLength,
                segmentPoint.point.y + halfThickness
            )
            Direction.NORTH, Direction.SOUTH -> RectF(
                segmentPoint.point.x - halfThickness,
                segmentPoint.point.y - halfLength,
                segmentPoint.point.x + halfThickness,
                segmentPoint.point.y + halfLength
            )
        }
        canvas.drawRect(rect, fillPaint)
        canvas.drawRect(rect, strokePaint)
    }

    private fun drawEye(canvas: Canvas, segmentPoint: SegmentPoint, length: Float, thickness: Float) {
        val eyeOffset = length * 0.2f
        val eyeRadius = thickness * 0.12f
        val (x, y) = when (segmentPoint.direction) {
            Direction.EAST -> PointF(segmentPoint.point.x + eyeOffset, segmentPoint.point.y - thickness * 0.15f)
            Direction.WEST -> PointF(segmentPoint.point.x - eyeOffset, segmentPoint.point.y - thickness * 0.15f)
            Direction.NORTH -> PointF(segmentPoint.point.x - thickness * 0.15f, segmentPoint.point.y - eyeOffset)
            Direction.SOUTH -> PointF(segmentPoint.point.x - thickness * 0.15f, segmentPoint.point.y + eyeOffset)
        }
        canvas.drawCircle(x, y, eyeRadius, eyePaint)
    }

    private fun distance(a: PointF, b: PointF): Float = hypot((a.x - b.x).toDouble(), (a.y - b.y).toDouble()).toFloat()

    private fun pointsMatch(a: PointF, b: PointF): Boolean = abs(a.x - b.x) < 0.5f && abs(a.y - b.y) < 0.5f

    private enum class Direction {
        NORTH, SOUTH, EAST, WEST
    }

    private data class SegmentPoint(val point: PointF, val direction: Direction)
}

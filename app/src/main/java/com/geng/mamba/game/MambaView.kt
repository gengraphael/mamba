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
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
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
    private val pointsLock = Any()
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
    private val tonguePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0xFFFF6FB5.toInt()
    }
    private val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val pupilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private var tonguePhase = 0f
    private var lastMovement = 0f
    private var moving = true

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

    /**
     * Initialisiert den Mamba-Koerper an einer Position in Blickrichtung.
     */
    fun reset(position: PointF, direction: PointF) {
        synchronized(pointsLock) {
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
        }
        invalidate()
    }

    /**
     * Fuegt einen neuen Kopfpunkt hinzu und kuerzt den Koerper auf die konfigurierte Laenge.
     */
    fun updatePosition(x: Float, y: Float) {
        val clamped = clamp(PointF(x, y))
        synchronized(pointsLock) {
            if (points.isEmpty()) {
                reset(clamped, PointF(1f, 0f))
                return
            }
            val head = points.first()
            if (head.x == clamped.x && head.y == clamped.y) {
                return
            }
            points.add(0, clamped)
            val previous = points.getOrNull(1)
            lastMovement = if (previous != null) {
                hypot(clamped.x - previous.x, clamped.y - previous.y)
            } else {
                0f
            }
            trimToLength()
        }
        invalidate()
    }

    fun isPointNearTail(point: Point, hitRadius: Float): Boolean {
        val snapshot = pointsSnapshot()
        if (snapshot.size < 4) {
            return false
        }
        val hitPoint = point.deepCopy()
        val tailStartIndex = 2
        for (index in tailStartIndex until snapshot.size - 1) {
            val start = snapshot[index].toPoint()
            val end = snapshot[index + 1].toPoint()
            if (hitPoint.distanceToSegment(start, end) <= hitRadius) {
                return true
            }
        }
        return false
    }

    /**
     * Liefert den kleinsten Abstand eines Punkts zur kompletten Mamba-Koerperlinie.
     */
    fun distanceToBody(point: Point): Double {
        val snapshot = pointsSnapshot()
        if (snapshot.isEmpty()) {
            return Double.POSITIVE_INFINITY
        }
        if (snapshot.size == 1) {
            return point.distanceTo(snapshot.first().toPoint())
        }

        var minimumDistance = Double.POSITIVE_INFINITY
        for (index in 0 until snapshot.size - 1) {
            val distance = point.distanceToSegment(
                snapshot[index].toPoint(),
                snapshot[index + 1].toPoint()
            )
            if (distance < minimumDistance) {
                minimumDistance = distance
            }
        }
        return minimumDistance
    }

    /**
     * Fordert ein Neuzeichnen der Mamba-View an.
     */
    fun reDraw() {
        invalidate()
    }

    fun setMoving(isMoving: Boolean) {
        moving = isMoving
        if (!isMoving) {
            lastMovement = 0f
        }
        invalidate()
    }

    /**
     * Zeichnet Koerperpfad, Highlights und Kopf der Mamba.
     */
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val snapshot = pointsSnapshot()
        if (snapshot.size < 2) {
            return
        }

        val bodyPath = Path()
        bodyPath.moveTo(snapshot[0].x, snapshot[0].y)
        for (i in 1 until snapshot.size) {
            bodyPath.lineTo(snapshot[i].x, snapshot[i].y)
        }

        canvas.drawPath(bodyPath, bodyPaint)
        canvas.drawPath(bodyPath, bodyHighlightPaint)
        drawHead(canvas, snapshot)
    }

    /**
     * Zeichnet den Kopf in Bewegungsrichtung inklusive Augen und Zunge.
     */
    private fun drawHead(canvas: Canvas, snapshot: List<PointF>) {
        val head = snapshot[0]
        val next = snapshot.getOrNull(1) ?: head
        val angle = atan2(head.y - next.y, head.x - next.x)
        val headWidth = config.bodyWidth * 1.25f
        val headLength = config.headLength
        canvas.save()
        canvas.translate(head.x, head.y)
        canvas.rotate(Math.toDegrees(angle.toDouble()).toFloat())
        val headRect = RectF(0f, -headWidth / 2f, headLength, headWidth / 2f)
        canvas.drawOval(headRect, headPaint)
        drawTongue(canvas, headLength, headWidth)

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

    /**
     * Zeichnet und animiert die Zunge anhand der letzten Bewegung.
     */
    private fun drawTongue(canvas: Canvas, headLength: Float, headWidth: Float) {
        val tongueLength = headLength * 0.4f
        val tongueThickness = headWidth * 0.12f
        tonguePaint.strokeWidth = tongueThickness
        val movementFactor = if (moving && lastMovement > 0f) 1f else 0.2f
        val baseOffset = 0f
        val wiggle = sin(tonguePhase) * headWidth * 0.16f * movementFactor

        val path = Path().apply {
            moveTo(headLength * 0.92f, baseOffset)
            quadTo(
                headLength + tongueLength * 0.35f,
                baseOffset + wiggle,
                headLength + tongueLength,
                baseOffset
            )
        }
        canvas.drawPath(path, tonguePaint)

        if (moving && lastMovement > 0f) {
            tonguePhase = (tonguePhase + 0.08f + (lastMovement * 0.0025f)) % (2f * Math.PI.toFloat())
            postInvalidateOnAnimation()
        }
    }

    /**
     * Entfernt zu lange Schwanzsegmente, damit die Mamba-Laenge konstant bleibt.
     */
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

    /**
     * Aktualisiert alle Paint-Objekte anhand der aktuellen View-Konfiguration.
     */
    private fun updatePaints() {
        bodyPaint.strokeWidth = config.bodyWidth
        bodyPaint.color = ContextCompat.getColor(context, R.color.mamba_body)
        bodyHighlightPaint.strokeWidth = config.bodyWidth * 0.55f
        bodyHighlightPaint.color = ContextCompat.getColor(context, R.color.mamba_highlight)
        headPaint.color = ContextCompat.getColor(context, R.color.mamba_head)
        eyePaint.color = ContextCompat.getColor(context, R.color.mamba_eye)
        pupilPaint.color = ContextCompat.getColor(context, R.color.mamba_pupil)
    }

    /**
     * Begrenz einen Punkt auf das Spielfeld, wenn Limits gesetzt sind.
     */
    private fun clamp(point: PointF): PointF {
        if (!limits) {
            return point
        }
        return PointF(
            point.x.coerceIn(limitxmin, limitxmax),
            point.y.coerceIn(limitymin, limitymax)
        )
    }

    private fun pointsSnapshot(): List<PointF> {
        return synchronized(pointsLock) {
            points.map { PointF(it.x, it.y) }
        }
    }

    private fun PointF.toPoint(): Point {
        return Point(x.roundToInt(), y.roundToInt())
    }
}

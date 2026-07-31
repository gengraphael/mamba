package com.geng.mamba.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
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

    private val bodyPath = Path()
    private val tonguePath = Path()
    private val tongueForkPath = Path()
    private val headShapePath = Path()
    private val snoutShapePath = Path()
    private val eyeRect = RectF()

    private val bodyOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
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
    private val headOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val muzzlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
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
    private val eyeGlintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val faceDetailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val eyeGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.RED
    }
    private var speedMultiplier = 1f
    private var fastIntensity = 0f
    private var tonguePhase = 0f
    private var lastMovement = 0f
    private var moving = true

    init {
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
            val visualMovement = hypot(clamped.x - head.x, clamped.y - head.y)
            if (visualMovement < minimumVisualMovementPx()) {
                lastMovement = 0f
                return
            }
            points.add(0, clamped)
            val previous = points.getOrNull(1)
            lastMovement = if (previous != null) {
                hypot(clamped.x - previous.x, clamped.y - previous.y)
            } else {
                0f
            }
            if (moving && lastMovement > 0f) {
                tonguePhase = (tonguePhase + 0.08f + (lastMovement * 0.0025f)) %
                    (2f * Math.PI.toFloat())
            }
            trimToLength()
        }
        invalidate()
    }

    private fun minimumVisualMovementPx(): Float {
        return (config.bodyWidth * 0.08f).coerceIn(1f, 4f)
    }

    fun isPointNearTail(point: Point, hitRadius: Float): Boolean {
        return synchronized(pointsLock) {
            if (points.size < 4) {
                return@synchronized false
            }
            for (index in 2 until points.size - 1) {
                if (distanceToSegment(point.x.toFloat(), point.y.toFloat(), points[index], points[index + 1]) <= hitRadius) {
                    return@synchronized true
                }
            }
            false
        }
    }

    /**
     * Liefert den kleinsten Abstand eines Punkts zur kompletten Mamba-Koerperlinie.
     */
    fun distanceToBody(point: Point): Double {
        return synchronized(pointsLock) {
            if (points.isEmpty()) {
                return@synchronized Double.POSITIVE_INFINITY
            }
            if (points.size == 1) {
                return@synchronized hypot(
                    (point.x - points[0].x).toDouble(),
                    (point.y - points[0].y).toDouble()
                )
            }

            var minimumDistance = Double.POSITIVE_INFINITY
            for (index in 0 until points.size - 1) {
                val distance = distanceToSegment(
                    point.x.toFloat(),
                    point.y.toFloat(),
                    points[index],
                    points[index + 1]
                ).toDouble()
                if (distance < minimumDistance) {
                    minimumDistance = distance
                }
            }
            minimumDistance
        }
    }

    /**
     * Fordert ein Neuzeichnen der Mamba-View an.
     */
    fun reDraw() {
        invalidate()
    }

    fun setSpeedMultiplier(multiplier: Double) {
        val normalized = MambaSpeedRules.sanitizeMultiplier(multiplier).toFloat()
        if (kotlin.math.abs(normalized - speedMultiplier) < 0.002f) {
            return
        }
        speedMultiplier = normalized
        fastIntensity = MambaSpeedRules.fastEyeIntensity(normalized.toDouble())
        updateDynamicColors()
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
        var headX = 0f
        var headY = 0f
        var nextX = 0f
        var nextY = 0f
        bodyPath.rewind()
        synchronized(pointsLock) {
            if (points.size < 2) {
                return
            }
            headX = points[0].x
            headY = points[0].y
            nextX = points[1].x
            nextY = points[1].y
            bodyPath.moveTo(headX, headY)
            for (index in 1 until points.size) {
                bodyPath.lineTo(points[index].x, points[index].y)
            }
        }

        canvas.drawPath(bodyPath, bodyOutlinePaint)
        canvas.drawPath(bodyPath, bodyPaint)
        canvas.drawPath(bodyPath, bodyHighlightPaint)
        drawHead(canvas, headX, headY, nextX, nextY)
    }


    /**
     * Zeichnet den Kopf in Bewegungsrichtung inklusive Augen und Zunge.
     */
    private fun drawHead(canvas: Canvas, headX: Float, headY: Float, nextX: Float, nextY: Float) {
        val angle = atan2(headY - nextY, headX - nextX)
        val headWidth = config.bodyWidth * 1.55f
        val headLength = config.headLength * 1.08f
        canvas.save()
        canvas.translate(headX, headY)
        canvas.rotate(Math.toDegrees(angle.toDouble()).toFloat())

        configureHeadShape(headShapePath, headLength, headWidth)
        canvas.drawPath(headShapePath, headOutlinePaint)
        canvas.save()
        canvas.scale(0.91f, 0.84f, headLength * 0.34f, 0f)
        canvas.drawPath(headShapePath, headPaint)
        canvas.restore()

        configureSnoutPatch(snoutShapePath, headLength, headWidth)
        canvas.drawPath(snoutShapePath, muzzlePaint)
        drawTongue(canvas, headLength, headWidth)

        val eyeOffsetX = headLength * 0.46f
        val eyeOffsetY = headWidth * 0.39f
        val eyeRadiusX = headLength * 0.105f
        val eyeRadiusY = headWidth * 0.125f
        val pupilRadius = eyeRadiusY * 0.58f
        val pupilShift = eyeRadiusX * 0.18f
        drawEye(canvas, eyeOffsetX, -eyeOffsetY, eyeRadiusX, eyeRadiusY, pupilRadius, pupilShift)
        drawEye(canvas, eyeOffsetX, eyeOffsetY, eyeRadiusX, eyeRadiusY, pupilRadius, pupilShift)

        val nostrilX = headLength * 0.88f
        val nostrilOffset = headWidth * 0.15f
        val nostrilRadius = maxOf(1.0f, headWidth * 0.040f)
        canvas.drawCircle(nostrilX, -nostrilOffset, nostrilRadius, faceDetailPaint)
        canvas.drawCircle(nostrilX, nostrilOffset, nostrilRadius, faceDetailPaint)
        canvas.restore()
    }

    private fun drawEye(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radiusX: Float,
        radiusY: Float,
        pupilRadius: Float,
        pupilShift: Float
    ) {
        val eyeScale = 1f + fastIntensity * 0.38f
        val scaledRadiusX = radiusX * eyeScale
        val scaledRadiusY = radiusY * eyeScale
        if (fastIntensity > 0f) {
            eyeGlowPaint.alpha = (45 + fastIntensity * 105).roundToInt()
            canvas.drawCircle(centerX, centerY, maxOf(scaledRadiusX, scaledRadiusY) * 1.75f, eyeGlowPaint)
            eyeGlowPaint.alpha = (90 + fastIntensity * 130).roundToInt()
            canvas.drawCircle(centerX, centerY, maxOf(scaledRadiusX, scaledRadiusY) * 1.28f, eyeGlowPaint)
        }
        eyeRect.set(centerX - scaledRadiusX, centerY - scaledRadiusY, centerX + scaledRadiusX, centerY + scaledRadiusY)
        canvas.drawOval(eyeRect, eyePaint)
        canvas.drawCircle(centerX + pupilShift, centerY, pupilRadius * eyeScale, pupilPaint)
        canvas.drawCircle(
            centerX + pupilShift * 0.55f,
            centerY - pupilRadius * 0.30f,
            pupilRadius * 0.25f,
            eyeGlintPaint
        )
    }

    private fun configureHeadShape(path: Path, headLength: Float, headWidth: Float) {
        path.rewind()
        path.moveTo(-headLength * 0.20f, 0f)
        path.cubicTo(
            -headLength * 0.10f, -headWidth * 0.24f,
            headLength * 0.05f, -headWidth * 0.47f,
            headLength * 0.28f, -headWidth * 0.56f
        )
        path.cubicTo(
            headLength * 0.55f, -headWidth * 0.64f,
            headLength * 0.86f, -headWidth * 0.45f,
            headLength * 0.98f, -headWidth * 0.23f
        )
        path.quadTo(headLength * 1.08f, 0f, headLength * 0.98f, headWidth * 0.23f)
        path.cubicTo(
            headLength * 0.86f, headWidth * 0.45f,
            headLength * 0.55f, headWidth * 0.64f,
            headLength * 0.28f, headWidth * 0.56f
        )
        path.cubicTo(
            headLength * 0.05f, headWidth * 0.47f,
            -headLength * 0.10f, headWidth * 0.24f,
            -headLength * 0.20f, 0f
        )
        path.close()
    }

    private fun configureSnoutPatch(path: Path, headLength: Float, headWidth: Float) {
        path.rewind()
        path.moveTo(headLength * 0.48f, -headWidth * 0.28f)
        path.cubicTo(
            headLength * 0.70f, -headWidth * 0.31f,
            headLength * 0.91f, -headWidth * 0.22f,
            headLength * 0.98f, 0f
        )
        path.cubicTo(
            headLength * 0.91f, headWidth * 0.22f,
            headLength * 0.70f, headWidth * 0.31f,
            headLength * 0.48f, headWidth * 0.28f
        )
        path.quadTo(headLength * 0.56f, 0f, headLength * 0.48f, -headWidth * 0.28f)
        path.close()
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

        val tongueEndX = headLength + tongueLength
        tonguePath.rewind()
        tonguePath.moveTo(headLength * 0.92f, baseOffset)
        tonguePath.quadTo(
            headLength + tongueLength * 0.35f,
            baseOffset + wiggle,
            tongueEndX,
            baseOffset
        )
        canvas.drawPath(tonguePath, tonguePaint)

        val forkLength = tongueLength * 0.28f
        tongueForkPath.rewind()
        tongueForkPath.moveTo(tongueEndX, baseOffset)
        tongueForkPath.lineTo(tongueEndX + forkLength, baseOffset - forkLength * 0.55f)
        tongueForkPath.moveTo(tongueEndX, baseOffset)
        tongueForkPath.lineTo(tongueEndX + forkLength, baseOffset + forkLength * 0.55f)
        canvas.drawPath(tongueForkPath, tonguePaint)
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
                points[index + 1] = newTail
                if (index + 2 < points.size) {
                    points.subList(index + 2, points.size).clear()
                }
                return
            }
        }
    }

    /**
     * Aktualisiert alle Paint-Objekte anhand der aktuellen View-Konfiguration.
     */
    private fun updatePaints() {
        bodyOutlinePaint.strokeWidth = config.bodyWidth * 1.34f
        bodyOutlinePaint.color = ContextCompat.getColor(context, R.color.mamba_ink)
        bodyPaint.strokeWidth = config.bodyWidth
        bodyPaint.color = ContextCompat.getColor(context, R.color.mamba_head)
        bodyHighlightPaint.strokeWidth = config.bodyWidth * 0.38f
        bodyHighlightPaint.color = ContextCompat.getColor(context, R.color.mamba_highlight)
        bodyHighlightPaint.alpha = 210
        headOutlinePaint.color = ContextCompat.getColor(context, R.color.mamba_ink)
        headPaint.color = ContextCompat.getColor(context, R.color.mamba_head)
        muzzlePaint.color = ContextCompat.getColor(context, R.color.mamba_green)
        eyePaint.color = ContextCompat.getColor(context, R.color.white)
        pupilPaint.color = ContextCompat.getColor(context, R.color.mamba_pupil)
        eyeGlintPaint.color = ContextCompat.getColor(context, R.color.white)
        faceDetailPaint.color = ContextCompat.getColor(context, R.color.mamba_ink)
        updateDynamicColors()
    }

    private fun updateDynamicColors() {
        bodyOutlinePaint.color = ContextCompat.getColor(context, R.color.mamba_ink)
        bodyPaint.color = ContextCompat.getColor(context, R.color.mamba_head)
        bodyHighlightPaint.color = ContextCompat.getColor(context, R.color.mamba_highlight)
        headOutlinePaint.color = bodyOutlinePaint.color
        headPaint.color = bodyPaint.color
        muzzlePaint.color = ContextCompat.getColor(context, R.color.mamba_green)
        eyePaint.color = if (fastIntensity > 0f) {
            ColorUtils.blendARGB(Color.rgb(255, 92, 75), Color.RED, fastIntensity)
        } else {
            ContextCompat.getColor(context, R.color.white)
        }
        pupilPaint.color = if (fastIntensity > 0f) Color.rgb(65, 0, 0) else ContextCompat.getColor(context, R.color.mamba_pupil)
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

    private fun distanceToSegment(pointX: Float, pointY: Float, start: PointF, end: PointF): Float {
        val dx = end.x - start.x
        val dy = end.y - start.y
        val lengthSquared = dx * dx + dy * dy
        if (lengthSquared <= 0f) {
            return hypot(pointX - start.x, pointY - start.y)
        }
        val projection = (((pointX - start.x) * dx + (pointY - start.y) * dy) / lengthSquared)
            .coerceIn(0f, 1f)
        val closestX = start.x + projection * dx
        val closestY = start.y + projection * dy
        return hypot(pointX - closestX, pointY - closestY)
    }
}

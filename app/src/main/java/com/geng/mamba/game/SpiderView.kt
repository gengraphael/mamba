package com.geng.mamba.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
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

    private var moving: Boolean = false
    private var legPhase: Float = 0f
    private var movementAngle: Float = 0f
    private var movementStrength: Float = 0f

    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFF1B1B1B.toInt()
    }

    private val eyeWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFFFFFFFF.toInt()
    }

    private val pupilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFF000000.toInt()
    }

    private val legPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0xFF1B1B1B.toInt()
        strokeCap = Paint.Cap.ROUND
    }

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
    }

    /**
     * Zeichnet Spinnenkoerper, Beine und Augen.
     */
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bodyRadius = radius
        val spikeRadius = radius * 1.15f
        val spikeCount = 24

        val bodyPath = Path()
        for (i in 0 until spikeCount) {
            val angle = (2.0 * PI * i / spikeCount).toFloat()
            val localRadius = if (i % 2 == 0) spikeRadius else bodyRadius
            val x = centerX + cos(angle) * localRadius
            val y = centerY + sin(angle) * localRadius
            if (i == 0) {
                bodyPath.moveTo(x, y)
            } else {
                bodyPath.lineTo(x, y)
            }
        }
        bodyPath.close()
        canvas.drawPath(bodyPath, bodyPaint)

        drawLegs(canvas, bodyRadius)
        drawEyes(canvas, bodyRadius)
    }

    /**
     * Zeichnet die Beine mit leichter Bewegung anhand der aktuellen Laufrichtung.
     */
    private fun drawLegs(canvas: Canvas, bodyRadius: Float) {
        val legLength = bodyRadius * 1.25f
        val legWidth = maxOf(4f, bodyRadius * 0.15f)
        legPaint.strokeWidth = legWidth

        val baseAngles = listOf(
            315f, 340f, 365f, 390f,
            150f, 175f, 200f, 225f
        )

        baseAngles.forEachIndexed { index, baseAngle ->
            val angleRad = Math.toRadians(baseAngle.toDouble()).toFloat()
            val swing = if (moving) sin(legPhase + index) * 0.35f else 0.08f
            val tilt = (movementStrength * 0.1f) * cos(movementAngle - angleRad)
            val finalAngle = angleRad + swing + tilt

            val anchorX = centerX + cos(angleRad) * (bodyRadius * 0.85f)
            val anchorY = centerY + sin(angleRad) * (bodyRadius * 0.85f)

            val midX = anchorX + cos(finalAngle) * (legLength * 0.5f)
            val midY = anchorY + sin(finalAngle) * (legLength * 0.5f)
            val endX = anchorX + cos(finalAngle) * legLength
            val endY = anchorY + sin(finalAngle) * legLength

            val controlX = midX + cos(finalAngle + 0.9f) * (legLength * 0.2f)
            val controlY = midY + sin(finalAngle + 0.9f) * (legLength * 0.2f)

            val path = Path()
            path.moveTo(anchorX, anchorY)
            path.quadTo(controlX, controlY, endX, endY)
            canvas.drawPath(path, legPaint)
        }
    }

    /**
     * Zeichnet Augen und Pupillen mit Blickrichtung zur aktuellen Bewegung.
     */
    private fun drawEyes(canvas: Canvas, bodyRadius: Float) {
        val eyeRadius = bodyRadius * 0.28f
        val pupilRadius = eyeRadius * 0.45f
        val eyeOffsetX = bodyRadius * 0.35f
        val eyeOffsetY = bodyRadius * -0.1f

        val leftEyeX = centerX - eyeOffsetX
        val rightEyeX = centerX + eyeOffsetX
        val eyeY = centerY + eyeOffsetY

        canvas.drawCircle(leftEyeX, eyeY, eyeRadius, eyeWhitePaint)
        canvas.drawCircle(rightEyeX, eyeY, eyeRadius, eyeWhitePaint)

        val pupilShiftX = movementStrength * 0.2f * cos(movementAngle)
        val pupilShiftY = movementStrength * 0.2f * sin(movementAngle)

        canvas.drawCircle(leftEyeX + pupilShiftX, eyeY + pupilShiftY, pupilRadius, pupilPaint)
        canvas.drawCircle(rightEyeX + pupilShiftX, eyeY + pupilShiftY, pupilRadius, pupilPaint)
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

    fun setMoving(isMoving: Boolean) {
        moving = isMoving
    }

    /**
     * Aktualisiert den Bewegungsvektor fuer Animation von Augen und Beinen.
     */
    fun setMovementVector(dx: Float, dy: Float) {
        if (dx == 0f && dy == 0f) {
            movementStrength = 0f
            return
        }
        movementAngle = atan2(dy, dx)
        movementStrength = min(1f, kotlin.math.sqrt(dx * dx + dy * dy) / 10f)
    }

    /**
     * Aktualisiert die Spinnenposition und begrenzt sie optional auf das Spielfeld.
     */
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
        if (moving) {
            legPhase = (legPhase + 0.35f) % (2f * Math.PI.toFloat())
        }
    }

    /**
     * Fordert ein Neuzeichnen der Spinnen-View an.
     */
    fun reDraw() {
        invalidate()
    }

    /**
     * Prueft, ob die aktuelle Spinnenposition an einem konfigurierten Rand liegt.
     */
    fun isAtBorder(): Boolean {
        if (!limits) {
            return false
        }
        return floatEquals(centerX, limitxmin) ||
            floatEquals(centerX, limitxmax) ||
            floatEquals(centerY, limitymin) ||
            floatEquals(centerY, limitymax)
    }

    /**
     * Vergleicht zwei Float-Werte mit einer kleinen Toleranz.
     */
    private fun floatEquals(a: Float, b: Float, epsilon: Float = 1e-6f): Boolean {
        return kotlin.math.abs(a - b) < epsilon
    }
}

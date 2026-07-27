package com.geng.mamba.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.geng.mamba.R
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

    private val highlightRect = RectF()
    private val fangPath = Path()

    private val bodyOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFF101010.toInt()
    }

    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFF303034.toInt()
    }

    private val bodyHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFF4A4A50.toInt()
        alpha = 190
    }

    private val eyeWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFFFFFFFF.toInt()
    }

    private val pupilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFF000000.toInt()
    }

    private val eyeGlintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFFFFFFFF.toInt()
    }

    private val cheekPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val fangPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFFFFFFFF.toInt()
    }

    private val stoppedIndicatorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0xCCFFFFFF.toInt()
        strokeWidth = 3f
    }
    private val legPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0xFF1B1B1B.toInt()
        strokeCap = Paint.Cap.ROUND
    }

    init {
        cheekPaint.color = ContextCompat.getColor(context, R.color.mamba_pink)
    }

    /**
     * Zeichnet Spinnenkoerper, Beine und Augen.
     */
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bodyRadius = radius
        drawLegs(canvas, bodyRadius)
        canvas.drawCircle(centerX, centerY, bodyRadius * 1.08f, bodyOutlinePaint)
        canvas.drawCircle(centerX, centerY, bodyRadius, bodyPaint)
        highlightRect.set(
            centerX - bodyRadius * 0.58f,
            centerY - bodyRadius * 0.62f,
            centerX + bodyRadius * 0.22f,
            centerY - bodyRadius * 0.08f
        )
        canvas.drawOval(highlightRect, bodyHighlightPaint)
        drawEyes(canvas, bodyRadius)
        drawCheeksAndFangs(canvas, bodyRadius)
    }

    /**
     * Zeichnet die Beine mit leichter Bewegung anhand der aktuellen Laufrichtung.
     */
    private fun drawLegs(canvas: Canvas, bodyRadius: Float) {
        val legWidth = maxOf(2.5f, bodyRadius * 0.18f)
        legPaint.strokeWidth = legWidth

        var legIndex = 0
        for (sideIndex in 0..1) {
            val side = if (sideIndex == 0) -1f else 1f
            for (leg in 0..3) {
                val vertical = (leg - 1.5f) * 0.44f
                val walkSwing = if (moving) sin(legPhase + legIndex * 0.85f) * bodyRadius * 0.20f else 0f
                val directionTilt = movementStrength * sin(movementAngle) * bodyRadius * 0.10f
                val anchorX = centerX + side * bodyRadius * 0.72f
                val anchorY = centerY + vertical * bodyRadius * 0.72f
                val kneeX = centerX + side * bodyRadius * 1.28f
                val kneeY = centerY + vertical * bodyRadius * 1.12f - walkSwing * 0.45f
                val footX = centerX + side * bodyRadius * 1.68f
                val footY = centerY + vertical * bodyRadius * 1.58f + walkSwing + directionTilt
                canvas.drawLine(anchorX, anchorY, kneeX, kneeY, legPaint)
                canvas.drawLine(kneeX, kneeY, footX, footY, legPaint)
                legIndex++
            }
        }
    }

    /**
     * Zeichnet Augen und Pupillen mit Blickrichtung zur aktuellen Bewegung.
     */
    private fun drawEyes(canvas: Canvas, bodyRadius: Float) {
        val eyeRadius = bodyRadius * 0.30f
        val pupilRadius = eyeRadius * 0.48f
        val eyeOffsetX = bodyRadius * 0.31f
        val eyeOffsetY = bodyRadius * -0.12f

        val leftEyeX = centerX - eyeOffsetX
        val rightEyeX = centerX + eyeOffsetX
        val eyeY = centerY + eyeOffsetY

        canvas.drawCircle(leftEyeX, eyeY, eyeRadius, eyeWhitePaint)
        canvas.drawCircle(rightEyeX, eyeY, eyeRadius, eyeWhitePaint)

        val pupilShiftX = bodyRadius * 0.12f * movementStrength * cos(movementAngle)
        val pupilShiftY = bodyRadius * 0.12f * movementStrength * sin(movementAngle)

        canvas.drawCircle(leftEyeX + pupilShiftX, eyeY + pupilShiftY, pupilRadius, pupilPaint)
        canvas.drawCircle(rightEyeX + pupilShiftX, eyeY + pupilShiftY, pupilRadius, pupilPaint)
        val glintRadius = pupilRadius * 0.28f
        canvas.drawCircle(leftEyeX + pupilShiftX - pupilRadius * 0.20f, eyeY + pupilShiftY - pupilRadius * 0.20f, glintRadius, eyeGlintPaint)
        canvas.drawCircle(rightEyeX + pupilShiftX - pupilRadius * 0.20f, eyeY + pupilShiftY - pupilRadius * 0.20f, glintRadius, eyeGlintPaint)
    }

    private fun drawCheeksAndFangs(canvas: Canvas, bodyRadius: Float) {
        val cheekY = centerY + bodyRadius * 0.31f
        val cheekOffset = bodyRadius * 0.57f
        val cheekRadius = maxOf(1.2f, bodyRadius * 0.10f)
        canvas.drawCircle(centerX - cheekOffset, cheekY, cheekRadius, cheekPaint)
        canvas.drawCircle(centerX + cheekOffset, cheekY, cheekRadius, cheekPaint)

        val fangTop = centerY + bodyRadius * 0.39f
        val fangBottom = centerY + bodyRadius * 0.67f
        val fangHalfWidth = bodyRadius * 0.12f
        val fangOffset = bodyRadius * 0.19f
        fangPath.rewind()
        fangPath.moveTo(centerX - fangOffset - fangHalfWidth, fangTop)
        fangPath.lineTo(centerX - fangOffset + fangHalfWidth, fangTop)
        fangPath.lineTo(centerX - fangOffset, fangBottom)
        fangPath.close()
        fangPath.moveTo(centerX + fangOffset - fangHalfWidth, fangTop)
        fangPath.lineTo(centerX + fangOffset + fangHalfWidth, fangTop)
        fangPath.lineTo(centerX + fangOffset, fangBottom)
        fangPath.close()
        canvas.drawPath(fangPath, fangPaint)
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
        invalidate()
    }

    fun setMoving(isMoving: Boolean) {
        moving = isMoving
        invalidate()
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
        invalidate()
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

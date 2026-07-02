package com.geng.mamba.helper

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import androidx.core.content.ContextCompat
import com.geng.mamba.R
import com.geng.mamba.game.PlayfieldBounds
import com.geng.mamba.game.PlayfieldType

class PlayfieldPreviewView(
    context: Context,
    private val playfieldType: PlayfieldType
) : View(context) {

    private val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.mamba_panel)
        style = Paint.Style.FILL
    }
    private val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val fieldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.mamba_paper)
        style = Paint.Style.FILL
    }
    private val fieldBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.mamba_ink)
        style = Paint.Style.STROKE
        strokeWidth = resources.displayMetrics.density * 2f
    }

    override fun setSelected(selected: Boolean) {
        super.setSelected(selected)
        invalidate()
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) {
            return
        }

        val density = resources.displayMetrics.density
        val outerInset = 3f * density
        val cornerRadius = 10f * density
        val cardBounds = RectF(
            outerInset,
            outerInset,
            width - outerInset,
            height - outerInset
        )
        canvas.drawRoundRect(cardBounds, cornerRadius, cornerRadius, cardPaint)

        framePaint.color = ContextCompat.getColor(
            context,
            if (isSelected) R.color.mamba_green_dark else R.color.mamba_shadow
        )
        framePaint.strokeWidth = (if (isSelected) 5f else 2f) * density
        canvas.drawRoundRect(cardBounds, cornerRadius, cornerRadius, framePaint)

        val horizontalInset = 18f * density
        val verticalInset = 14f * density
        val fieldBounds = PlayfieldBounds(
            minX = horizontalInset.toInt(),
            maxX = (width - horizontalInset).toInt(),
            minY = verticalInset.toInt(),
            maxY = (height - verticalInset).toInt()
        )
        if (fieldBounds.width <= 0 || fieldBounds.height <= 0) {
            return
        }
        val polygon = playfieldType.createPolygon(fieldBounds)
        val path = Path().apply {
            moveTo(polygon.first().x.toFloat(), polygon.first().y.toFloat())
            polygon.drop(1).forEach { point ->
                lineTo(point.x.toFloat(), point.y.toFloat())
            }
            close()
        }
        canvas.drawPath(path, fieldPaint)
        canvas.drawPath(path, fieldBorderPaint)
    }
}

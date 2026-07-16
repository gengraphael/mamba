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
        strokeWidth = MambaStyle.dp(context, 2f).toFloat().coerceAtLeast(1f)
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

        val scale = MambaStyle.screenScale(context)
        val outerInset = MambaStyle.dp(context, 3f, scale).toFloat()
        val cornerRadius = MambaStyle.dp(context, 10f, scale).toFloat()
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
        framePaint.strokeWidth = MambaStyle.dp(context, if (isSelected) 5f else 2f, scale)
            .toFloat()
            .coerceAtLeast(1f)
        canvas.drawRoundRect(cardBounds, cornerRadius, cornerRadius, framePaint)

        val horizontalInset = MambaStyle.dp(context, 18f, scale).toFloat()
        val verticalInset = MambaStyle.dp(context, 14f, scale).toFloat()
        val fieldBounds = PlayfieldBounds(
            minX = horizontalInset.toInt(),
            maxX = (width - horizontalInset).toInt(),
            minY = verticalInset.toInt(),
            maxY = (height - verticalInset).toInt()
        )
        if (fieldBounds.width <= 0 || fieldBounds.height <= 0) {
            return
        }
        if (playfieldType == PlayfieldType.MIXED) {
            drawMixedPreview(canvas, fieldBounds)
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

    private fun drawMixedPreview(canvas: Canvas, bounds: PlayfieldBounds) {
        val types = listOf(PlayfieldType.SQUARE, PlayfieldType.U_SHAPE, PlayfieldType.PLUS_SHAPE)
        val gap = MambaStyle.dp(context, 5f).coerceAtLeast(2)
        val itemWidth = (bounds.width - gap * 2) / 3
        types.forEachIndexed { index, type ->
            val left = bounds.minX + index * (itemWidth + gap)
            val polygon = type.createPolygon(PlayfieldBounds(left, left + itemWidth, bounds.minY, bounds.maxY))
            val path = Path().apply {
                moveTo(polygon.first().x.toFloat(), polygon.first().y.toFloat())
                polygon.drop(1).forEach { point -> lineTo(point.x.toFloat(), point.y.toFloat()) }
                close()
            }
            canvas.drawPath(path, fieldPaint)
            canvas.drawPath(path, fieldBorderPaint)
        }
    }
}

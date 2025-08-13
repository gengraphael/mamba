package com.geng.mamba.game

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat


class PolygonLine(context: Context) : View(context) {

    private val paint = Paint().apply {
        color = Color.BLACK
        strokeWidth = 4f
        style = Paint.Style.STROKE
        isAntiAlias = true
    }

    private  var points = mutableListOf<Point>()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val path = Path()
        if (points.isNotEmpty()) {
            path.moveTo(points[0].x.toFloat(), points[0].y.toFloat())
            for (i in 1 until points.size) {
                path.lineTo(points[i].x.toFloat(), points[i].y.toFloat())
            }
        }

        canvas.drawPath(path, paint)
    }


    fun setPoints(newPoints: List<Point>) {
        points.clear()
        points.addAll(newPoints)
        invalidate() // sorgt dafür, dass die View neu gezeichnet wird
    }



}


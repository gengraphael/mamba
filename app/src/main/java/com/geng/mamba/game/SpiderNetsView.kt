package com.geng.mamba.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Region
import android.graphics.RegionIterator
import android.view.View
import androidx.core.content.ContextCompat
import com.geng.mamba.R
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

class SpiderNetsView(
    context: Context,
    private val polygonsProvider: () -> List<List<Point>>,
    private val regionProvider: () -> Region?,
    private val closedNetRegionsProvider: () -> List<Region>,
    private val segmentsProvider: () -> List<List<Point>>,
    fillColor: Int
) : View(context) {
    private data class NetClip(val path: Path, val bounds: RectF, val seed: Int)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, fillColor)
        style = Paint.Style.FILL
        alpha = 185
    }
    private val webPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.mamba_ink)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val segmentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.black)
        strokeWidth = 4f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    /**
     * Zeichnet die besetzte Netzflaeche, ein eigenes Muster je geschlossenem Netz
     * und danach die dauerhaft sichtbaren Netzsegmente.
     */
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        drawOccupiedRegion(canvas)
        val clips = drawClosedNetRegions()
        clips.addAll(drawLegacyPolygons(canvas))
        clips.forEach { clip -> drawWebPattern(canvas, clip) }
        drawNetSegments(canvas)
    }

    private fun drawOccupiedRegion(canvas: Canvas) {
        val region = regionProvider() ?: return
        val iterator = RegionIterator(region)
        val rect = Rect()

        while (iterator.next(rect)) {
            canvas.drawRect(rect, paint)
        }
    }

    private fun drawClosedNetRegions(): MutableList<NetClip> {
        val clips = mutableListOf<NetClip>()
        closedNetRegionsProvider().forEachIndexed { index, region ->
            clipForRegion(region, index)?.let { clips.add(it) }
        }
        return clips
    }

    private fun clipForRegion(region: Region, index: Int): NetClip? {
        val iterator = RegionIterator(region)
        val rect = Rect()
        val bounds = Rect()
        val path = Path()
        var hasRects = false

        while (iterator.next(rect)) {
            path.addRect(RectF(rect), Path.Direction.CW)
            hasRects = true
        }
        if (!hasRects || !region.getBounds(bounds)) {
            return null
        }
        val boundsF = RectF(bounds)
        return NetClip(path, boundsF, seedFor(boundsF, index))
    }

    private fun drawLegacyPolygons(canvas: Canvas): List<NetClip> {
        val polygons = polygonsProvider()
        if (polygons.isEmpty()) return emptyList()

        val clips = mutableListOf<NetClip>()
        polygons.forEachIndexed { index, points ->
            if (points.size < 3) return@forEachIndexed
            val path = Path().apply {
                moveTo(points[0].x.toFloat(), points[0].y.toFloat())
                for (i in 1 until points.size) {
                    lineTo(points[i].x.toFloat(), points[i].y.toFloat())
                }
                close()
            }
            val bounds = boundsFor(points)
            canvas.drawPath(path, paint)
            clips.add(NetClip(path, bounds, seedFor(points, index)))
        }
        return clips
    }

    private fun drawWebPattern(canvas: Canvas, clip: NetClip) {
        val alpha = GameVisualTuning.spiderNetPatternAlpha.coerceIn(0, 255)
        if (alpha <= 0) return

        val bounds = clip.bounds
        val smallerSide = min(bounds.width(), bounds.height())
        if (smallerSide < 12f) return

        webPaint.alpha = alpha
        webPaint.strokeWidth = (smallerSide * 0.006f).coerceIn(1f, 3f)

        val seed = clip.seed
        val density = 0.82f + (((seed ushr 4) and 0x07).toFloat() * 0.07f)
        val spokeCount = (9f * density).roundToInt().coerceIn(7, 16)
        val ringCount = (4f * density + (smallerSide / 220f)).roundToInt().coerceIn(3, 8)
        val centerShiftX = (((seed and 0x0F).toFloat() - 7.5f) / 100f) * bounds.width()
        val centerShiftY = ((((seed ushr 8) and 0x0F).toFloat() - 7.5f) / 100f) * bounds.height()
        val centerX = (bounds.centerX() + centerShiftX).coerceIn(bounds.left + 2f, bounds.right - 2f)
        val centerY = (bounds.centerY() + centerShiftY).coerceIn(bounds.top + 2f, bounds.bottom - 2f)
        val farX = maxOf(abs(centerX - bounds.left), abs(bounds.right - centerX))
        val farY = maxOf(abs(centerY - bounds.top), abs(bounds.bottom - centerY))
        val maxRadius = hypot(farX, farY) * 1.08f
        val angleOffset = (((seed ushr 12) and 0xFF).toFloat() / 255f) * TWO_PI

        canvas.save()
        canvas.clipPath(clip.path)
        for (index in 0 until spokeCount) {
            val angle = angleOffset + (TWO_PI * index / spokeCount)
            val endX = centerX + cos(angle.toDouble()).toFloat() * maxRadius
            val endY = centerY + sin(angle.toDouble()).toFloat() * maxRadius
            canvas.drawLine(centerX, centerY, endX, endY, webPaint)
        }

        for (ringIndex in 1..ringCount) {
            val ringRatio = ringIndex.toFloat() / (ringCount + 1f)
            val ringPath = Path()
            for (pointIndex in 0..spokeCount) {
                val angle = angleOffset + (TWO_PI * pointIndex / spokeCount)
                val wobbleSeed = (seed + ringIndex * 31 + pointIndex * 17) and 0x0F
                val wobble = 1f + ((wobbleSeed.toFloat() / 15f) - 0.5f) * 0.18f
                val radius = maxRadius * ringRatio * wobble
                val x = centerX + cos(angle.toDouble()).toFloat() * radius
                val y = centerY + sin(angle.toDouble()).toFloat() * radius
                if (pointIndex == 0) {
                    ringPath.moveTo(x, y)
                } else {
                    ringPath.lineTo(x, y)
                }
            }
            canvas.drawPath(ringPath, webPaint)
        }
        canvas.restore()
    }

    private fun drawNetSegments(canvas: Canvas) {
        segmentsProvider().forEach { points ->
            if (points.size < 2) return@forEach
            val path = Path().apply {
                moveTo(points[0].x.toFloat(), points[0].y.toFloat())
                for (index in 1 until points.size) {
                    lineTo(points[index].x.toFloat(), points[index].y.toFloat())
                }
            }
            canvas.drawPath(path, segmentPaint)
        }
    }

    private fun boundsFor(points: List<Point>): RectF {
        var left = points[0].x.toFloat()
        var top = points[0].y.toFloat()
        var right = left
        var bottom = top
        points.forEach { point ->
            val x = point.x.toFloat()
            val y = point.y.toFloat()
            left = minOf(left, x)
            top = minOf(top, y)
            right = maxOf(right, x)
            bottom = maxOf(bottom, y)
        }
        return RectF(left, top, right, bottom)
    }
    private fun seedFor(bounds: RectF, extra: Int): Int {
        val raw = bounds.left.roundToInt() * 73_856_093 xor
            bounds.top.roundToInt() * 19_349_663 xor
            bounds.width().roundToInt() * 83_492_791 xor
            bounds.height().roundToInt() * 2_654_435_761.toInt() xor
            extra * 97_531
        return raw and Int.MAX_VALUE
    }

    private fun seedFor(points: List<Point>, extra: Int): Int {
        var seed = extra * 97_531 + points.size * 31
        points.forEachIndexed { index, point ->
            seed = seed xor (point.x * 73_856_093) xor (point.y * 19_349_663) xor (index * 83_492_791)
        }
        return seed and Int.MAX_VALUE
    }

    private companion object {
        const val TWO_PI = 6.2831855f
    }
}

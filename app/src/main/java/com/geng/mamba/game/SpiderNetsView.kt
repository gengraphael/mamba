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
    private val revisionProvider: () -> Long,
    fillColor: Int
) : View(context) {
    private data class NetClip(val clipPath: Path, val webPath: Path, val webStrokeWidth: Float)

    private data class DrawCache(
        val revision: Long,
        val occupiedRects: List<Rect>,
        val closedClips: List<NetClip>,
        val legacyPolygons: List<NetClip>,
        val segmentPaths: List<Path>
    )

    private data class WebPattern(val path: Path, val strokeWidth: Float)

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
        strokeWidth = GameVisualTuning.netSegmentStrokePx()
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private var drawCache: DrawCache? = null

    /**
     * Zeichnet die besetzte Netzflaeche, ein eigenes Muster je geschlossenem Netz
     * und danach die dauerhaft sichtbaren Netzsegmente. Die teuren Pfade werden nur
     * neu aufgebaut, wenn sich die Netzdaten wirklich geaendert haben.
     */
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cache = currentDrawCache()

        cache.occupiedRects.forEach { rect ->
            canvas.drawRect(rect, paint)
        }
        cache.legacyPolygons.forEach { polygon ->
            canvas.drawPath(polygon.clipPath, paint)
        }

        val alpha = GameVisualTuning.spiderNetPatternAlpha.coerceIn(0, 255)
        if (alpha > 0) {
            webPaint.alpha = alpha
            cache.closedClips.forEach { clip -> drawWebPattern(canvas, clip) }
            cache.legacyPolygons.forEach { clip -> drawWebPattern(canvas, clip) }
        }

        cache.segmentPaths.forEach { path ->
            canvas.drawPath(path, segmentPaint)
        }
    }

    private fun currentDrawCache(): DrawCache {
        val revision = revisionProvider()
        drawCache?.takeIf { it.revision == revision }?.let { return it }
        return rebuildDrawCache(revision).also { drawCache = it }
    }

    private fun rebuildDrawCache(revision: Long): DrawCache {
        return DrawCache(
            revision = revision,
            occupiedRects = rectsForRegion(regionProvider()),
            closedClips = clipsForClosedRegions(),
            legacyPolygons = clipsForLegacyPolygons(),
            segmentPaths = pathsForSegments()
        )
    }

    private fun rectsForRegion(region: Region?): List<Rect> {
        if (region == null) return emptyList()

        val iterator = RegionIterator(region)
        val rect = Rect()
        val rects = mutableListOf<Rect>()
        while (iterator.next(rect)) {
            rects.add(Rect(rect))
        }
        return rects
    }

    private fun clipsForClosedRegions(): List<NetClip> {
        return closedNetRegionsProvider().mapIndexedNotNull { index, region ->
            clipForRegion(region, index)
        }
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
        val webPattern = buildWebPattern(boundsF, seedFor(boundsF, index))
        return NetClip(path, webPattern.path, webPattern.strokeWidth)
    }

    private fun clipsForLegacyPolygons(): List<NetClip> {
        val polygons = polygonsProvider()
        if (polygons.isEmpty()) return emptyList()

        return polygons.mapIndexedNotNull { index, points ->
            if (points.size < 3) return@mapIndexedNotNull null
            val path = Path().apply {
                moveTo(points[0].x.toFloat(), points[0].y.toFloat())
                for (i in 1 until points.size) {
                    lineTo(points[i].x.toFloat(), points[i].y.toFloat())
                }
                close()
            }
            val bounds = boundsFor(points)
            val webPattern = buildWebPattern(bounds, seedFor(points, index))
            NetClip(path, webPattern.path, webPattern.strokeWidth)
        }
    }

    private fun pathsForSegments(): List<Path> {
        return segmentsProvider().mapNotNull { points ->
            if (points.size < 2) return@mapNotNull null
            Path().apply {
                moveTo(points[0].x.toFloat(), points[0].y.toFloat())
                for (index in 1 until points.size) {
                    lineTo(points[index].x.toFloat(), points[index].y.toFloat())
                }
            }
        }
    }

    private fun drawWebPattern(canvas: Canvas, clip: NetClip) {
        canvas.save()
        canvas.clipPath(clip.clipPath)
        webPaint.strokeWidth = clip.webStrokeWidth
        canvas.drawPath(clip.webPath, webPaint)
        canvas.restore()
    }

    private fun buildWebPattern(bounds: RectF, seed: Int): WebPattern {
        val smallerSide = min(bounds.width(), bounds.height())
        if (smallerSide < 12f) return WebPattern(Path(), 1f)

        val strokeWidth = GameVisualTuning.netPatternStrokePx(smallerSide)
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
        val webPath = Path()

        for (index in 0 until spokeCount) {
            val angle = angleOffset + (TWO_PI * index / spokeCount)
            val endX = centerX + cos(angle.toDouble()).toFloat() * maxRadius
            val endY = centerY + sin(angle.toDouble()).toFloat() * maxRadius
            webPath.moveTo(centerX, centerY)
            webPath.lineTo(endX, endY)
        }

        for (ringIndex in 1..ringCount) {
            val ringRatio = ringIndex.toFloat() / (ringCount + 1f)
            for (pointIndex in 0..spokeCount) {
                val angle = angleOffset + (TWO_PI * pointIndex / spokeCount)
                val wobbleSeed = (seed + ringIndex * 31 + pointIndex * 17) and 0x0F
                val wobble = 1f + ((wobbleSeed.toFloat() / 15f) - 0.5f) * 0.18f
                val radius = maxRadius * ringRatio * wobble
                val x = centerX + cos(angle.toDouble()).toFloat() * radius
                val y = centerY + sin(angle.toDouble()).toFloat() * radius
                if (pointIndex == 0) {
                    webPath.moveTo(x, y)
                } else {
                    webPath.lineTo(x, y)
                }
            }
        }

        return WebPattern(webPath, strokeWidth)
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

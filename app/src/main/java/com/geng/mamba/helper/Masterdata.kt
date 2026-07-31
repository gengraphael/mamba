package com.geng.mamba.helper

import android.animation.ValueAnimator
import android.app.Activity
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Region
import android.graphics.RegionIterator
import android.os.SystemClock
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import com.geng.mamba.R
import com.geng.mamba.game.Point
import com.geng.mamba.game.GameLine
import com.geng.mamba.game.GameNet
import com.geng.mamba.game.GameVisualTuning
import com.geng.mamba.game.NetClosureVisualAnchor
import com.geng.mamba.game.PlayfieldType
import com.geng.mamba.game.boarderratio
import com.geng.mamba.game.createPlayfieldPolygon
import com.geng.mamba.game.distanceToPolygonEdges
import com.geng.mamba.game.isPointInsidePolygon
import com.geng.mamba.game.simplifyPoints
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sqrt


object Masterdata {
    private const val OCCUPIED_REGION_CELL_SIZE = 4
    private const val STAGE_POINT_BONUS_DURATION_MILLIS = 60_000L
    private const val STAGE_POINT_BONUS_START_MULTIPLIER = 3.0
    private const val STAGE_POINT_BONUS_END_MULTIPLIER = 1.0
    private data class OccupiedRegionGridCache(
        val playfieldType: PlayfieldType,
        val cellSize: Int,
        val playMinX: Int,
        val playMaxX: Int,
        val playMinY: Int,
        val playMaxY: Int,
        val gridWidth: Int,
        val gridHeight: Int,
        val baseBlocked: BooleanArray
    ) {
        val cellCount: Int = gridWidth * gridHeight

        fun matches(
            playfieldType: PlayfieldType,
            cellSize: Int,
            playMinX: Int,
            playMaxX: Int,
            playMinY: Int,
            playMaxY: Int
        ): Boolean {
            return this.playfieldType == playfieldType &&
                this.cellSize == cellSize &&
                this.playMinX == playMinX &&
                this.playMaxX == playMaxX &&
                this.playMinY == playMinY &&
                this.playMaxY == playMaxY
        }
    }

    // ads
    var isFullScreenAfterGameover = false

    // statics
    enum class MoveDirection {
        NORTH, SOUTH, EAST, WEST
    }

    // spider
    @Volatile
    var spiderPosition: Point= Point(0,0)
    private val spiderStateLock = Any()
    private val spiderWayPoints = mutableListOf<Point>()
    private val spiderNetSegments = mutableListOf<List<Point>>()
    var spiderWayLine: GameLine? = null
    @Volatile
    private var spiderWayLineUnbiten: Boolean = true
    private val spiderNetsList = mutableListOf<MutableList<Point>>()
    private val spiderClosedNetRegions = mutableListOf<Region>()
    @Volatile
    private var occupiedRegionGridCache: OccupiedRegionGridCache? = null
    private var spiderNetRenderRevision: Long = 0L
    var occupiedAreaPercentage: Double = 0.0
    var occupiedAreaPercentageLast: Double = 0.0
    var occupiedAreaGoal: Double = 0.0
    var totalPoints: Int =0
    private var displayedPoints: Int = 0
    private var pointsAnimator: ValueAnimator? = null
    private var pointsAnimationGeneration: Long = 0L
    var remainingLives: Int = 0
    var lifeBonusAwardedForCurrentStage: Boolean = false

    // game stats
    private var gameStartedAtMillis: Long = 0L
    private var pausedStartedAtMillis: Long = 0L
    private var accumulatedPausedMillis: Long = 0L
    var gameDurationMillis: Long = 0L
    private var stageStartedAtMillis: Long = 0L
    private var stagePausedStartedAtMillis: Long = 0L
    private var stageAccumulatedPausedMillis: Long = 0L
    private var stageDurationMillis: Long = 0L

    // mamba
    @Volatile
    var mambaPosition: Point = Point(0,0)
    @Volatile
    var mambaPositionPrevious: Point = Point(0,0)

    // gameArea
    var playableArea = mutableListOf<Point>()
    var playfieldType: PlayfieldType = PlayfieldType.SQUARE
    @Volatile
    var gamerAreaInitialized: Boolean = false
    var totalWidth: Int = 0
    var totalHeight: Int = 0
    @Volatile
    var displayPhysicalDensity: Float = 1f
    @Volatile
    var displayPhysicalScale: Float = 1f
    var totalArea: Double = 0.0
    var edgeLeftUpper: Point = Point(0,0)
    var edgeRightUpper: Point = Point(0,0)
    var edgeLeftLower: Point = Point(0,0)
    var edgeRightLower: Point = Point(0,0)
    var minimalX: Int = 0
    var maximalX: Int = 0
    var middleX: Int = 0
    var minimalY: Int = 0
    var maximalY: Int = 0
    var middleY: Int = 0

    var innerGamefield: GameNet? = null
    private var spiderOccupiedRegion: Region? = null
    private var occupiedAreaPixels: Int = 0
    var outerGameLine: GameLine? = null
    val elevation_spider = 90f
    val elevation_mamba = 80f
    val elevation_border = 50f
    val elevation_spider_line = 45f
    val elevation_spider_net = 40f
    val elevation_background = 30f
    val minimalDistanceMambaNet = 30.toDouble()

    // --- time
    //val writelog = true
    //var randomdirectioncounter = 0
    //var ts: Instant? = null
    //var mills: Long = 0
    //fun randomdirectioncounterINC(){
    //    initTS()
    //    randomdirectioncounter += 1
    //    if(randomdirectioncounter%100==0){
    //        countTS()
    //        print("randomdirectioncounter:$randomdirectioncounter in mills:$mills")
    //    }
    //}
    //fun initTS(){
    //    if(ts==null){
    //        ts = Instant.now()
    //    }
    //}
    //fun countTS(){
    //    val now = Instant.now()
    //    mills = Duration.between(ts, now).toMillis()
    //}
    // --- time

    /**
     * Setzt alle laufenden Netz- und Flaechenwerte fuer eine neue Stage zurueck.
     */
    fun defaults(activity: Activity){
        synchronized(spiderStateLock) {
            spiderWayPoints.clear()
            spiderNetSegments.clear()
            spiderWayLineUnbiten = true
            spiderNetsList.clear()
            spiderClosedNetRegions.clear()
            spiderOccupiedRegion = null
            occupiedAreaPixels = 0
            bumpSpiderNetRenderRevisionLocked()
        }
        occupiedAreaPercentage = 0.0
        lifeBonusAwardedForCurrentStage = false
    }

    private fun bumpSpiderNetRenderRevisionLocked() {
        spiderNetRenderRevision++
    }

    fun spiderNetRenderRevision(): Long {
        return synchronized(spiderStateLock) {
            spiderNetRenderRevision
        }
    }

    /**
     * Entfernt alle Wegpunkte der aktuellen Spinnenlinie.
     */
    fun clearSpiderWayPoints() {
        synchronized(spiderStateLock) {
            spiderWayPoints.clear()
        }
    }

    /**
     * Liefert den aktuellen Status der Spinnenlinie.
     */
    fun isSpiderWayLineUnbiten(): Boolean {
        return synchronized(spiderStateLock) {
            spiderWayLineUnbiten
        }
    }

    /**
     * Setzt den Status der Spinnenlinie thread-sicher.
     */
    fun setSpiderWayLineUnbiten(isUnbiten: Boolean) {
        synchronized(spiderStateLock) {
            spiderWayLineUnbiten = isUnbiten
        }
    }

    /**
     * Fuegt eine Kopie eines Wegpunktes thread-sicher zur aktuellen Spinnenlinie hinzu.
     */
    fun addSpiderWayPoint(position: Point) {
        synchronized(spiderStateLock) {
            spiderWayPoints.add(position.deepCopy())
        }
    }

    /**
     * Ersetzt die aktuelle Spinnenlinie durch eine Kopie der uebergebenen Punkte.
     */
    fun replaceSpiderWayPoints(points: List<Point>) {
        synchronized(spiderStateLock) {
            spiderWayPoints.clear()
            spiderWayPoints.addAll(points.map { it.deepCopy() })
        }
    }

    /**
     * Liefert eine schnelle Momentaufnahme der aktuellen Spinnenlinie.
     */
    fun spiderWayPointsSnapshot(): List<Point> {
        return synchronized(spiderStateLock) {
            spiderWayPoints.toList()
        }
    }

    /**
     * Liefert alle dauerhaft gezogenen Netzsegmente als Kopien.
     */
    fun spiderNetSegmentsSnapshot(): List<List<Point>> {
        return synchronized(spiderStateLock) {
            spiderNetSegments.map { segment -> segment.map { it.deepCopy() } }
        }
    }

    /**
     * Stellt gespeicherte dauerhafte Netzsegmente wieder her und berechnet die Flaeche neu.
     */
    fun restoreSpiderNetSegments(segments: List<List<Point>>, activity: Activity? = null) {
        val restoredSegments = segments
            .map { segment -> segment.map { it.deepCopy() } }
            .filter { it.size >= 2 }

        synchronized(spiderStateLock) {
            spiderNetSegments.clear()
            spiderClosedNetRegions.clear()
            spiderOccupiedRegion = null
            occupiedAreaPixels = 0
            bumpSpiderNetRenderRevisionLocked()
        }

        restoredSegments.forEach { segment ->
            val oldState = synchronized(spiderStateLock) {
                spiderOccupiedRegion?.let { Region(it) } to occupiedAreaPixels
            }
            synchronized(spiderStateLock) {
                spiderNetSegments.add(segment)
            }
            recalculateSpiderOccupiedRegionFromWalls()
            val newOccupiedPixels = synchronized(spiderStateLock) {
                occupiedAreaPixels
            }
            if (newOccupiedPixels > oldState.second) {
                rememberNewlyOccupiedNet(oldState.first)
            }
        }

        if (restoredSegments.isEmpty()) {
            recalculateSpiderOccupiedRegionFromWalls()
        }
        updateOccupiedAreaPercentage(activity)
    }

    /**
     * Liefert eine flache Kompatibilitaetsansicht der sichtbaren Spinnenlinie.
     */
    fun drawableSpiderWayPointsSnapshot(): List<Point> {
        return drawableSpiderWaySegmentsSnapshot().flatten()
    }

    /**
     * Liefert sichtbare Teilstuecke der aktuellen Spinnenlinie ausserhalb besetzter Netzflaeche.
     */
    fun drawableSpiderWaySegmentsSnapshot(): List<List<Point>> {
        val snapshotAndRegion = synchronized(spiderStateLock) {
            if (!spiderWayLineUnbiten || spiderWayPoints.size < 2) {
                emptyList<Point>() to null
            } else {
                spiderWayPoints.map { it.deepCopy() } to spiderOccupiedRegion?.let { Region(it) }
            }
        }
        val snapshot = snapshotAndRegion.first
        if (snapshot.size < 2) {
            return emptyList()
        }
        return visibleSegmentPiecesOutsideRegion(snapshot, snapshotAndRegion.second)
    }

    /**
     * Prueft thread-sicher, ob Spinnen-Wegpunkte vorhanden sind.
     */
    fun hasSpiderWayPoints(): Boolean {
        return synchronized(spiderStateLock) {
            spiderWayPoints.isNotEmpty()
        }
    }

    /**
     * Liefert die Anzahl aktueller Spinnen-Wegpunkte.
     */
    fun spiderWayPointCount(): Int {
        return synchronized(spiderStateLock) {
            spiderWayPoints.size
        }
    }

    /**
     * Konsumiert die aktuelle Spinnenlinie fuer ein Netzpolygon und behaelt den letzten Punkt.
     */
    fun consumeSpiderWayPointsForNet(): List<Point>? {
        return synchronized(spiderStateLock) {
            if (spiderWayPoints.size < 2) {
                null
            } else {
                val snapshot = spiderWayPoints.toList()
                val lastSpiderPoint = snapshot.last().deepCopy()
                spiderWayPoints.clear()
                spiderWayPoints.add(lastSpiderPoint)
                snapshot
            }
        }
    }

    /**
     * Markiert die aktuelle Spinnenlinie als geschnitten und leert ihre Punkte.
     */
    fun cutSpiderWayLine() {
        synchronized(spiderStateLock) {
            spiderWayLineUnbiten = false
            spiderWayPoints.clear()
        }
    }

    /**
     * Prueft thread-sicher, ob gespeicherte Netzpolygone existieren.
     */
    fun hasSpiderNets(): Boolean {
        return synchronized(spiderStateLock) {
            spiderNetsList.isNotEmpty() || spiderNetSegments.isNotEmpty() || occupiedAreaPixels > 0
        }
    }

    /**
     * Liefert eine schnelle Momentaufnahme aller gespeicherten Netzpolygone.
     */
    fun spiderNetsSnapshot(): List<List<Point>> {
        return synchronized(spiderStateLock) {
            spiderNetsList.map { polygon -> polygon.toList() }
        }
    }

    /**
     * Liefert eine Kopie der aktuell berechneten besetzten Region.
     */
    fun spiderOccupiedRegionSnapshot(): Region? {
        return synchronized(spiderStateLock) {
            spiderOccupiedRegion?.let { Region(it) }
        }
    }

    /**
     * Liefert unveraenderliche Flaechenschnappschuesse aller einzeln geschlossenen Netze.
     */
    fun spiderClosedNetRegionsSnapshot(): List<Region> {
        return synchronized(spiderStateLock) {
            spiderClosedNetRegions.map { region -> Region(region) }
        }
    }
    /**
     * Liefert einen garantiert innerhalb liegenden Effektanker und die Bounds des letzten Netzes.
     * Unter dem State-Lock wird nur eine Region kopiert; die Rechtecksuche laeuft danach lock-frei.
     */
    fun latestSpiderClosedNetVisualAnchorSnapshot(): NetClosureVisualAnchor? {
        val latestRegion = synchronized(spiderStateLock) {
            spiderClosedNetRegions.lastOrNull()?.let { region -> Region(region) }
        } ?: return null
        val bounds = Rect()
        if (!latestRegion.getBounds(bounds)) {
            return null
        }

        val iterator = RegionIterator(latestRegion)
        val rect = Rect()
        val bestRect = Rect()
        var bestArea = -1L
        while (iterator.next(rect)) {
            val area = rect.width().toLong() * rect.height().toLong()
            if (area > bestArea) {
                bestArea = area
                bestRect.set(rect)
            }
        }
        if (bestArea <= 0L) {
            return null
        }
        return NetClosureVisualAnchor(
            center = Point(bestRect.centerX(), bestRect.centerY()),
            widthPx = bounds.width(),
            heightPx = bounds.height()
        )
    }

    /**
     * Prueft, ob ein Punkt bereits in einer besetzten Netzflaeche liegt.
     */
    fun isPointInsideSpiderOccupiedRegion(point: Point): Boolean {
        return synchronized(spiderStateLock) {
            spiderOccupiedRegion?.contains(point.x, point.y) == true
        }
    }

    /**
     * Liefert alle Kanten, an die ein neuer Spinnenpfad anschliessen kann.
     */
    fun closureBoundarySegmentsSnapshot(): List<Pair<Point, Point>> {
        val segments = playableBoundarySegmentsSnapshot().toMutableList()

        synchronized(spiderStateLock) {
            spiderNetSegments.forEach { line ->
                for (index in 0 until line.size - 1) {
                    segments.add(line[index].deepCopy() to line[index + 1].deepCopy())
                }
            }
            spiderNetsList.forEach { polygon ->
                for (index in polygon.indices) {
                    segments.add(polygon[index].deepCopy() to polygon[(index + 1) % polygon.size].deepCopy())
                }
            }
        }
        return segments
    }

    fun playableBoundarySegmentsSnapshot(): List<Pair<Point, Point>> {
        if (playableArea.size < 2) {
            return emptyList()
        }
        return playableArea.indices.map { index ->
            playableArea[index].deepCopy() to
                playableArea[(index + 1) % playableArea.size].deepCopy()
        }
    }

    fun isPointOnPlayableBoundary(point: Point, tolerance: Double = 1.5): Boolean {
        return distanceToPolygonEdges(point, playableArea).let { distance ->
            distance.isFinite() && distance <= tolerance
        }
    }

    fun isPointInsidePlayableArea(point: Point): Boolean {
        return isPointInsidePolygon(point, playableArea) || isPointOnPlayableBoundary(point)
    }

    /**
     * Speichert einen geschlossenen Spinnenpfad als dauerhaft sichtbares Netzsegment.
     */
    fun addSpiderNetSegment(segment: List<Point>, activity: Activity? = null): Boolean {
        if (segment.size < 2) {
            return false
        }
        val oldRegion = synchronized(spiderStateLock) {
            spiderOccupiedRegion?.let { Region(it) }
        }
        val oldOccupiedPixels = synchronized(spiderStateLock) {
            occupiedAreaPixels
        }
        val visibleSegments = visibleNewSegmentPieces(segment, oldRegion)
        if (visibleSegments.isEmpty()) {
            return false
        }

        synchronized(spiderStateLock) {
            spiderNetSegments.addAll(visibleSegments)
        }
        recalculateSpiderOccupiedRegionFromWalls(activity)

        val newOccupiedPixels = synchronized(spiderStateLock) {
            occupiedAreaPixels
        }
        if (newOccupiedPixels <= oldOccupiedPixels) {
            synchronized(spiderStateLock) {
                repeat(visibleSegments.size) {
                    if (spiderNetSegments.isNotEmpty()) {
                        spiderNetSegments.removeAt(spiderNetSegments.lastIndex)
                    }
                }
                spiderOccupiedRegion = oldRegion
                occupiedAreaPixels = oldOccupiedPixels
                bumpSpiderNetRenderRevisionLocked()
            }
            updateOccupiedAreaPercentage(activity)
            return false
        }
        rememberNewlyOccupiedNet(oldRegion)
        return true
    }

    /**
     * Speichert nur die seit dem letzten Netzabschluss neu belegte Flaeche.
     * Der Snapshot wird spaeter nicht mit weiteren Netzen vereinigt.
     */
    private fun rememberNewlyOccupiedNet(oldRegion: Region?) {
        val newRegion = synchronized(spiderStateLock) {
            spiderOccupiedRegion?.let { Region(it) }
        } ?: return
        val addedRegion = Region(newRegion)
        if (oldRegion != null) {
            addedRegion.op(oldRegion, Region.Op.DIFFERENCE)
        }
        val bounds = Rect()
        if (!addedRegion.getBounds(bounds)) {
            return
        }
        synchronized(spiderStateLock) {
            spiderClosedNetRegions.add(Region(addedRegion))
            bumpSpiderNetRenderRevisionLocked()
        }
    }

    /**
     * Entfernt Teile eines neuen Netzpfads, die bereits innerhalb bestehender Netzflaeche liegen.
     */
    private fun visibleNewSegmentPieces(segment: List<Point>, oldRegion: Region?): List<List<Point>> {
        return visibleSegmentPiecesOutsideRegion(segment, oldRegion)
    }

    /**
     * Entfernt Teile eines Netzpfads, die innerhalb einer bestehenden Netzflaeche liegen.
     */
    private fun visibleSegmentPiecesOutsideRegion(segment: List<Point>, region: Region?): List<List<Point>> {
        if (segment.size < 2) {
            return emptyList()
        }
        if (region == null) {
            return listOf(segment.map { it.deepCopy() })
        }

        val pieces = mutableListOf<List<Point>>()
        var currentPiece = mutableListOf<Point>()

        fun finishPiece() {
            if (currentPiece.size >= 2) {
                pieces.add(simplifyPoints(currentPiece).map { it.deepCopy() })
            }
            currentPiece = mutableListOf()
        }

        for (index in 0 until segment.size - 1) {
            var skipFirstPoint = index > 0
            forEachPointOnSegment(segment[index], segment[index + 1]) { x, y ->
                if (skipFirstPoint) {
                    skipFirstPoint = false
                    return@forEachPointOnSegment
                }
                if (region.contains(x, y)) {
                    finishPiece()
                } else {
                    currentPiece.add(Point(x, y))
                }
            }
        }
        finishPiece()

        return pieces.filter { it.size >= 2 }
    }

    /**
     * Durchlaeuft alle ganzzahligen Punkte auf einer Strecke ohne Zwischenliste.
     */
    private inline fun forEachPointOnSegment(start: Point, end: Point, visit: (Int, Int) -> Unit) {
        var x0 = start.x
        var y0 = start.y
        val x1 = end.x
        val y1 = end.y
        val dx = kotlin.math.abs(x1 - x0)
        val dy = kotlin.math.abs(y1 - y0)
        val stepX = if (x0 < x1) 1 else -1
        val stepY = if (y0 < y1) 1 else -1
        var error = dx - dy

        while (true) {
            visit(x0, y0)
            if (x0 == x1 && y0 == y1) {
                break
            }
            val doubleError = error * 2
            if (doubleError > -dy) {
                error -= dy
                x0 += stepX
            }
            if (doubleError < dx) {
                error += dx
                y0 += stepY
            }
        }
    }

    /**
     * Fuegt ein neues Netzpolygon hinzu und aktualisiert die besetzte Flaeche.
     */
    fun addSpiderNetPolygon(polygon: MutableList<Point>, activity: Activity? = null) {
        val polygonCopy = polygon.map { it.deepCopy() }.toMutableList()
        val region = createRegionFromPolygon(polygonCopy)
        synchronized(spiderStateLock) {
            spiderNetsList.add(polygonCopy)
            if (region != null && spiderOccupiedRegion == null) {
                spiderOccupiedRegion = Region(region)
                occupiedAreaPixels = calculateRegionArea(region)
            } else if (region != null) {
                val occupiedRegion = spiderOccupiedRegion ?: return@synchronized
                val addedArea = Region(region)
                addedArea.op(occupiedRegion, Region.Op.DIFFERENCE)
                occupiedAreaPixels += calculateRegionArea(addedArea)
                occupiedRegion.op(region, Region.Op.UNION)
            }
            bumpSpiderNetRenderRevisionLocked()
        }
        updateOccupiedAreaPercentage(activity)
    }

    private fun occupiedRegionGridCacheFor(
        cellSize: Int,
        playMinX: Int,
        playMaxX: Int,
        playMinY: Int,
        playMaxY: Int,
        gridWidth: Int,
        gridHeight: Int
    ): OccupiedRegionGridCache {
        occupiedRegionGridCache
            ?.takeIf { cache ->
                cache.gridWidth == gridWidth &&
                    cache.gridHeight == gridHeight &&
                    cache.matches(playfieldType, cellSize, playMinX, playMaxX, playMinY, playMaxY)
            }
            ?.let { return it }

        val baseBlocked = BooleanArray(gridWidth * gridHeight)
        fun indexOf(cellX: Int, cellY: Int): Int = cellY * gridWidth + cellX

        for (cellY in 0 until gridHeight) {
            for (cellX in 0 until gridWidth) {
                val centerX = (playMinX + cellX * cellSize + cellSize / 2)
                    .coerceAtMost(playMaxX)
                val centerY = (playMinY + cellY * cellSize + cellSize / 2)
                    .coerceAtMost(playMaxY)
                if (!isPointInsidePlayableArea(Point(centerX, centerY))) {
                    baseBlocked[indexOf(cellX, cellY)] = true
                }
            }
        }

        return OccupiedRegionGridCache(
            playfieldType = playfieldType,
            cellSize = cellSize,
            playMinX = playMinX,
            playMaxX = playMaxX,
            playMinY = playMinY,
            playMaxY = playMaxY,
            gridWidth = gridWidth,
            gridHeight = gridHeight,
            baseBlocked = baseBlocked
        ).also { cache ->
            occupiedRegionGridCache = cache
        }
    }

    private fun warmOccupiedRegionGridCache() {
        if (totalWidth <= 0 || totalHeight <= 0 || minimalX >= maximalX || minimalY >= maximalY) {
            return
        }

        val cellSize = OCCUPIED_REGION_CELL_SIZE.coerceAtLeast(1)
        val playMinX = minimalX.coerceAtLeast(0)
        val playMaxX = maximalX.coerceAtMost(totalWidth)
        val playMinY = minimalY.coerceAtLeast(0)
        val playMaxY = maximalY.coerceAtMost(totalHeight)
        val gridWidth = ((playMaxX - playMinX) / cellSize) + 1
        val gridHeight = ((playMaxY - playMinY) / cellSize) + 1
        if (gridWidth <= 0 || gridHeight <= 0) {
            return
        }

        occupiedRegionGridCacheFor(
            cellSize = cellSize,
            playMinX = playMinX,
            playMaxX = playMaxX,
            playMinY = playMinY,
            playMaxY = playMaxY,
            gridWidth = gridWidth,
            gridHeight = gridHeight
        )
    }

    /**
     * Berechnet die besetzte Netzflaeche aus allen dauerhaften Netzlinien neu.
     */
    fun recalculateSpiderOccupiedRegionFromWalls(activity: Activity? = null) {
        if (totalWidth <= 0 || totalHeight <= 0 || minimalX >= maximalX || minimalY >= maximalY) {
            return
        }

        val cellSize = OCCUPIED_REGION_CELL_SIZE.coerceAtLeast(1)
        val playMinX = minimalX.coerceAtLeast(0)
        val playMaxX = maximalX.coerceAtMost(totalWidth)
        val playMinY = minimalY.coerceAtLeast(0)
        val playMaxY = maximalY.coerceAtMost(totalHeight)
        val gridWidth = ((playMaxX - playMinX) / cellSize) + 1
        val gridHeight = ((playMaxY - playMinY) / cellSize) + 1
        if (gridWidth <= 0 || gridHeight <= 0) {
            return
        }

        val gridCache = occupiedRegionGridCacheFor(
            cellSize = cellSize,
            playMinX = playMinX,
            playMaxX = playMaxX,
            playMinY = playMinY,
            playMaxY = playMaxY,
            gridWidth = gridWidth,
            gridHeight = gridHeight
        )
        val cellCount = gridCache.cellCount
        val blocked = gridCache.baseBlocked.copyOf()
        val visited = BooleanArray(cellCount)

        fun indexOf(cellX: Int, cellY: Int): Int = cellY * gridWidth + cellX
        fun cellXOf(x: Int): Int {
            return ((x.coerceIn(playMinX, playMaxX) - playMinX) / cellSize)
                .coerceIn(0, gridWidth - 1)
        }
        fun cellYOf(y: Int): Int {
            return ((y.coerceIn(playMinY, playMaxY) - playMinY) / cellSize)
                .coerceIn(0, gridHeight - 1)
        }
        fun markCell(cellX: Int, cellY: Int) {
            if (cellX in 0 until gridWidth && cellY in 0 until gridHeight) {
                blocked[indexOf(cellX, cellY)] = true
            }
        }
        fun markSegment(start: Point, end: Point) {
            var x0 = cellXOf(start.x)
            var y0 = cellYOf(start.y)
            val x1 = cellXOf(end.x)
            val y1 = cellYOf(end.y)
            val dx = kotlin.math.abs(x1 - x0)
            val dy = kotlin.math.abs(y1 - y0)
            val stepX = if (x0 < x1) 1 else -1
            val stepY = if (y0 < y1) 1 else -1
            var error = dx - dy

            while (true) {
                markCell(x0, y0)
                if (x0 == x1 && y0 == y1) {
                    break
                }
                val doubleError = error * 2
                if (doubleError > -dy) {
                    error -= dy
                    x0 += stepX
                }
                if (doubleError < dx) {
                    error += dx
                    y0 += stepY
                }
            }
        }
        fun findFloodStart(): Int? {
            val startCellX = cellXOf(mambaPosition.x)
            val startCellY = cellYOf(mambaPosition.y)
            val startIndex = indexOf(startCellX, startCellY)
            if (!blocked[startIndex]) {
                return startIndex
            }
            val maxRadius = (60 / cellSize + 2).coerceAtLeast(2)
            for (radius in 1..maxRadius) {
                val fromY = (startCellY - radius).coerceAtLeast(0)
                val toY = (startCellY + radius).coerceAtMost(gridHeight - 1)
                val fromX = (startCellX - radius).coerceAtLeast(0)
                val toX = (startCellX + radius).coerceAtMost(gridWidth - 1)
                for (cellY in fromY..toY) {
                    for (cellX in fromX..toX) {
                        val index = indexOf(cellX, cellY)
                        if (!blocked[index]) {
                            return index
                        }
                    }
                }
            }
            return null
        }

        closureBoundarySegmentsSnapshot().forEach { (start, end) ->
            markSegment(start, end)
        }

        val floodStart = findFloodStart()
        if (floodStart != null) {
            val queue = IntArray(cellCount)
            var queueStart = 0
            var queueEnd = 0

            fun enqueue(index: Int) {
                if (visited[index] || blocked[index]) {
                    return
                }
                visited[index] = true
                queue[queueEnd] = index
                queueEnd++
            }

            enqueue(floodStart)

            while (queueStart < queueEnd) {
                val current = queue[queueStart]
                queueStart++
                val x = current % gridWidth
                val y = current / gridWidth

                if (x > 0) {
                    enqueue(current - 1)
                }
                if (x < gridWidth - 1) {
                    enqueue(current + 1)
                }
                if (y > 0) {
                    enqueue(current - gridWidth)
                }
                if (y < gridHeight - 1) {
                    enqueue(current + gridWidth)
                }
            }
        }

        val newRegion = Region()
        var newOccupiedPixels = 0
        for (localY in 0 until gridHeight) {
            var x = 0
            val rowOffset = localY * gridWidth
            val realTop = playMinY + localY * cellSize
            val realBottom = minOf(realTop + cellSize, playMaxY + 1)
            while (x < gridWidth) {
                while (x < gridWidth && (visited[rowOffset + x] || blocked[rowOffset + x])) {
                    x++
                }
                if (x >= gridWidth) {
                    break
                }
                val startX = x
                while (x < gridWidth && !visited[rowOffset + x] && !blocked[rowOffset + x]) {
                    x++
                }
                val realLeft = playMinX + startX * cellSize
                val realRight = minOf(playMinX + x * cellSize, playMaxX + 1)
                newRegion.op(Rect(realLeft, realTop, realRight, realBottom), Region.Op.UNION)
                newOccupiedPixels += (realRight - realLeft) * (realBottom - realTop)
            }
        }

        synchronized(spiderStateLock) {
            spiderOccupiedRegion = newRegion
            occupiedAreaPixels = newOccupiedPixels
            bumpSpiderNetRenderRevisionLocked()
        }
        updateOccupiedAreaPercentage(activity)
    }
    /**
     * Setzt den gesamten Spielzustand inklusive Punkte, Positionen und Spielfeldgrenzen zurueck.
     */
    fun reset(activity: Activity) {
        defaults(activity)
        occupiedAreaPercentageLast = 0.0
        totalPoints = 0
        resetPointsDisplay(activity)
        remainingLives = 0
        lifeBonusAwardedForCurrentStage = false
        spiderPosition =  Point(0,0)
        mambaPosition = Point(0, 0)
        resetGameTimer()

        gamerAreaInitialized = false
        playfieldType = PlayfieldType.SQUARE
        playableArea.clear()
        totalWidth = 0
        totalHeight = 0
        displayPhysicalDensity = 1f
        displayPhysicalScale = 1f
        totalArea = 0.0
        occupiedRegionGridCache = null
        edgeLeftUpper = Point(0, 0)
        edgeRightUpper = Point(0, 0)
        edgeLeftLower = Point(0, 0)
        edgeRightLower = Point(0, 0)
        minimalX = 0
        maximalX = 0
        middleX = 0
        minimalY = 0
        maximalY = 0
        middleY = 0
    }

    /**
     * Berechnet die Flaeche eines Polygons mit der Shoelace-Formel.
     */
    private fun polygonArea(points: List<Point>): Double {
        if (points.size < 3) return 0.0
        var area = 0.0
        for (i in points.indices) {
            val j = (i + 1) % points.size
            area += points[i].x * points[j].y - points[j].x * points[i].y
        }
        return kotlin.math.abs(area) / 2.0
    }

    /**
     * Berechnet die Flaeche des aktuell spielbaren Bereichs.
     */
    private fun playableAreaSize(): Double {
        return polygonArea(playableArea)
    }

    /**
     * Aktualisiert den prozentual besetzten Flaechenanteil aus allen Netzpolygonen.
     */
    fun updateOccupiedAreaPercentage(activity: Activity? = null) {
        if(totalArea==0.0){
            totalArea = playableAreaSize()
            if (totalArea == 0.0) {
                occupiedAreaPercentage = 0.0
                activity?.let { updateOccupiedAreaText(it) }
                return
            }
        }


        val occupiedArea = synchronized(spiderStateLock) {
            occupiedAreaPixels
        }

        if (occupiedArea == 0) {
            occupiedAreaPercentage = 0.0
            activity?.let { updateOccupiedAreaText(it) }
            return
        }

        occupiedAreaPercentage = (occupiedArea.toDouble() / totalArea) * 100
        activity?.let { updateOccupiedAreaText(it) }
    }

    /**
     * Summiert die Pixel-Flaeche einer Android-Region ueber ihre Rechteck-Segmente.
     */
    private fun calculateRegionArea(region: Region): Int {
        var area = 0
        val iterator = RegionIterator(region)
        val rect = Rect()
        while (iterator.next(rect)) {
            area += rect.width() * rect.height()
        }
        return area
    }

    /**
     * Wandelt ein Polygon in eine Android-Region fuer Flaechenoperationen um.
     */
    private fun createRegionFromPolygon(points: List<Point>): Region? {
        if (points.size < 3) return null

        val path = Path()
        path.moveTo(points[0].x.toFloat(), points[0].y.toFloat())
        for (i in 1 until points.size) {
            val point = points[i]
            path.lineTo(point.x.toFloat(), point.y.toFloat())
        }
        path.close()

        val bounds = RectF()
        path.computeBounds(bounds, true)
        if (bounds.isEmpty) return null

        val region = Region()
        val clip = Region(
            bounds.left.toInt(),
            bounds.top.toInt(),
            kotlin.math.ceil(bounds.right).toInt(),
            kotlin.math.ceil(bounds.bottom).toInt()
        )

        region.setPath(path, clip)
        return region
    }

    /**
     * Aktualisiert die Fortschrittsanzeige fuer besetzte Flaeche.
     */
    fun updateOccupiedAreaText(activity: Activity) {
        val progressValue = (occupiedAreaPercentage.coerceIn(0.0, 100.0)).roundToInt()
        val displayText = activity.getString(
            R.string.text_occupied_area_percentage,
            progressValue.toString()
        )

        activity.runOnUiThread {
            val percentageView = activity.findViewById<TextView>(R.id.text_occupied_area_percentage)
            percentageView?.text = displayText
        }
    }

    fun updateOccupiedAreaGoalText(activity: Activity) {
        val displayText = activity.getString(
            R.string.text_occupied_area_goal,
            occupiedAreaGoal.roundToInt().toString()
        )

        activity.runOnUiThread {
            val goalView = activity.findViewById<TextView>(R.id.text_goal)
            goalView?.text = displayText
        }
    }

    /**
     * Aktualisiert die Stage-Anzeige im Spielkopf.
     */
    fun updateStageAreaText(activity: Activity, newStage: String) {
        val displayText = activity.getString(R.string.text_stage)

        activity.runOnUiThread {
            val stageView = activity.findViewById<TextView>(R.id.text_stage)
            stageView?.text = displayText + newStage
        }
    }

    /**
     * Aktualisiert die Punkteanzeige im Spielkopf.
     */
    fun updatePointsText(activity: Activity, points: Int) {
        val targetPoints = points.coerceAtLeast(0)
        activity.runOnUiThread {
            val pointsView = activity.findViewById<TextView>(R.id.text_points) ?: return@runOnUiThread
            pointsAnimator?.cancel()
            val generation = ++pointsAnimationGeneration
            val startPoints = displayedPoints.coerceAtMost(targetPoints)
            val difference = targetPoints - startPoints

            fun showPoints(value: Int) {
                displayedPoints = value
                pointsView.text = activity.getString(R.string.text_points_value, value)
            }

            if (difference <= 0) {
                showPoints(targetPoints)
            } else {
                pointsAnimator = ValueAnimator.ofInt(startPoints, targetPoints).apply {
                    duration = (320.0 + sqrt(difference.toDouble()) * 6.0)
                        .roundToInt()
                        .coerceIn(320, 1_100)
                        .toLong()
                    interpolator = DecelerateInterpolator(1.35f)
                    addUpdateListener { animator ->
                        if (generation == pointsAnimationGeneration) {
                            showPoints(animator.animatedValue as Int)
                        }
                    }
                    start()
                }
            }

            val params = pointsView.layoutParams as? LinearLayout.LayoutParams
            if (params != null) {
                params.weight = when {
                    targetPoints >= 1_000_000 -> 1.30f
                    targetPoints >= 1_000 -> 1.18f
                    else -> 1.0f
                }
                pointsView.layoutParams = params
            }
        }
    }

    private fun resetPointsDisplay(activity: Activity) {
        displayedPoints = 0
        pointsAnimationGeneration += 1L
        activity.runOnUiThread {
            pointsAnimator?.cancel()
            pointsAnimator = null
            activity.findViewById<TextView>(R.id.text_points)?.text =
                activity.getString(R.string.text_points_initial)
        }
    }

    fun updateLivesText(activity: Activity) {
        val livesText = activity.getString(R.string.text_lives, remainingLives.coerceAtLeast(0))
        activity.runOnUiThread {
            val livesView = activity.findViewById<TextView>(R.id.text_lives)
            livesView?.text = livesText
        }
    }

    fun initializeLives(activity: Activity, lives: Int) {
        remainingLives = lives.coerceAtLeast(0)
        updateLivesText(activity)
    }

    fun spendLife(activity: Activity): Boolean {
        if (remainingLives <= 0) {
            updateLivesText(activity)
            return false
        }
        remainingLives -= 1
        updateLivesText(activity)
        return true
    }

    fun grantLastLifeBonusIfEligible(activity: Activity) {
        if (lifeBonusAwardedForCurrentStage) {
            return
        }
        if (remainingLives == 0 && occupiedAreaPercentage > 80.0) {
            remainingLives += 1
            lifeBonusAwardedForCurrentStage = true
            updateLivesText(activity)
        }
    }

    @Synchronized
    fun startGameTimer(activity: Activity, restoredDurationMillis: Long = 0L) {
        gameStartedAtMillis = SystemClock.elapsedRealtime() - restoredDurationMillis.coerceAtLeast(0L)
        pausedStartedAtMillis = 0L
        accumulatedPausedMillis = 0L
        gameDurationMillis = restoredDurationMillis.coerceAtLeast(0L)
        updateDurationText(activity)
    }

    @Synchronized
    fun pauseGameTimer(activity: Activity? = null) {
        if (gameStartedAtMillis == 0L || pausedStartedAtMillis != 0L) {
            return
        }
        gameDurationMillis = currentGameDurationMillis()
        pausedStartedAtMillis = SystemClock.elapsedRealtime()
        pauseStageTimer()
        activity?.let { updateDurationText(it) }
    }

    @Synchronized
    fun resumeGameTimer(activity: Activity? = null) {
        if (gameStartedAtMillis == 0L || pausedStartedAtMillis == 0L) {
            return
        }
        accumulatedPausedMillis += SystemClock.elapsedRealtime() - pausedStartedAtMillis
        pausedStartedAtMillis = 0L
        resumeStageTimer()
        activity?.let { updateDurationText(it) }
    }

    @Synchronized
    fun stopGameTimer(activity: Activity? = null) {
        gameDurationMillis = currentGameDurationMillis()
        gameStartedAtMillis = 0L
        pausedStartedAtMillis = 0L
        accumulatedPausedMillis = 0L
        stopStageTimer()
        activity?.let { updateDurationText(it) }
    }

    @Synchronized
    fun startStageTimer(restoredStageDurationMillis: Long = 0L) {
        val duration = restoredStageDurationMillis.coerceAtLeast(0L)
        stageStartedAtMillis = SystemClock.elapsedRealtime() - duration
        stageAccumulatedPausedMillis = 0L
        stageDurationMillis = duration
        stagePausedStartedAtMillis = if (pausedStartedAtMillis == 0L) {
            0L
        } else {
            SystemClock.elapsedRealtime()
        }
    }

    @Synchronized
    fun currentStageDurationMillis(): Long {
        if (stageStartedAtMillis == 0L) {
            return stageDurationMillis.coerceAtLeast(0L)
        }
        val now = if (stagePausedStartedAtMillis == 0L) {
            SystemClock.elapsedRealtime()
        } else {
            stagePausedStartedAtMillis
        }
        return (now - stageStartedAtMillis - stageAccumulatedPausedMillis).coerceAtLeast(0L)
    }

    fun currentStagePointMultiplier(): Double {
        val stageDuration = currentStageDurationMillis()
        if (stageDuration >= STAGE_POINT_BONUS_DURATION_MILLIS) {
            return STAGE_POINT_BONUS_END_MULTIPLIER
        }
        val progress = stageDuration.toDouble() / STAGE_POINT_BONUS_DURATION_MILLIS.toDouble()
        return (
            STAGE_POINT_BONUS_START_MULTIPLIER -
                ((STAGE_POINT_BONUS_START_MULTIPLIER - STAGE_POINT_BONUS_END_MULTIPLIER) * progress)
            ).coerceIn(STAGE_POINT_BONUS_END_MULTIPLIER, STAGE_POINT_BONUS_START_MULTIPLIER)
    }

    @Synchronized
    private fun pauseStageTimer() {
        if (stageStartedAtMillis == 0L || stagePausedStartedAtMillis != 0L) {
            return
        }
        stageDurationMillis = currentStageDurationMillis()
        stagePausedStartedAtMillis = SystemClock.elapsedRealtime()
    }

    @Synchronized
    private fun resumeStageTimer() {
        if (stageStartedAtMillis == 0L || stagePausedStartedAtMillis == 0L) {
            return
        }
        stageAccumulatedPausedMillis += SystemClock.elapsedRealtime() - stagePausedStartedAtMillis
        stagePausedStartedAtMillis = 0L
    }

    @Synchronized
    private fun stopStageTimer() {
        stageDurationMillis = currentStageDurationMillis()
        stageStartedAtMillis = 0L
        stagePausedStartedAtMillis = 0L
        stageAccumulatedPausedMillis = 0L
    }

    @Synchronized
    fun currentGameDurationMillis(): Long {
        if (gameStartedAtMillis == 0L) {
            return gameDurationMillis.coerceAtLeast(0L)
        }
        val now = if (pausedStartedAtMillis == 0L) {
            SystemClock.elapsedRealtime()
        } else {
            pausedStartedAtMillis
        }
        return (now - gameStartedAtMillis - accumulatedPausedMillis).coerceAtLeast(0L)
    }

    fun updateDurationText(activity: Activity) {
        val displayText = activity.getString(
            R.string.text_duration,
            formatDuration(currentGameDurationMillis())
        )
        activity.runOnUiThread {
            val durationView = activity.findViewById<TextView>(R.id.text_duration)
            durationView?.text = displayText
        }
    }

    @Synchronized
    private fun resetGameTimer() {
        gameStartedAtMillis = 0L
        pausedStartedAtMillis = 0L
        accumulatedPausedMillis = 0L
        gameDurationMillis = 0L
        stageStartedAtMillis = 0L
        stagePausedStartedAtMillis = 0L
        stageAccumulatedPausedMillis = 0L
        stageDurationMillis = 0L
    }

    private fun formatDuration(durationMillis: Long): String {
        val totalSeconds = durationMillis / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    /**
     * Zeichnet den inneren Spielfeldhintergrund als gefuelltes Polygon.
     */
    fun drawInnerBackground(activity: Activity){
        activity.runOnUiThread {
            var layoutParams = RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                RelativeLayout.LayoutParams.MATCH_PARENT
            )
            val layout = activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)
                ?: return@runOnUiThread

            // äußere begrenzungslinie des spielfeldes
            innerGamefield?.let { previous ->
                (previous.parent as? ViewGroup)?.removeView(previous)
            }
            val innerGamefieldPoints = playableArea.map { it.deepCopy() }
            innerGamefield = GameNet(activity, innerGamefieldPoints, R.color.mamba_paper)
            innerGamefield?.elevation = elevation_background
            layout.addView(innerGamefield, layoutParams)
        }
    }

    /**
     * Zeichnet die aeussere Begrenzungslinie des Spielfeldes.
     */
    fun drawBoarder(activity: Activity){
        activity.runOnUiThread {
            var layoutParams = RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                RelativeLayout.LayoutParams.MATCH_PARENT
            )
            val layout = activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)

            // äußere begrenzungslinie des spielfeldes
            if (layout == null) {
                return@runOnUiThread
            }
            val line = outerGameLine
                ?.takeIf { it.context === activity }
                ?: GameLine(activity).also { outerGameLine = it }
            if (line.parent !== layout) {
                (line.parent as? ViewGroup)?.removeView(line)
                layout.addView(line, layoutParams)
            }
            line.setColor(R.color.black)
            line.setStrokeWidth(GameVisualTuning.borderStrokePx())
            line.elevation = elevation_border
            val outerGameLinePoints = playableArea.map { it.deepCopy() }.toMutableList().apply {
                firstOrNull()?.let { add(it.deepCopy()) }
            }
            line.setPoints(outerGameLinePoints)
            line.bringToFront()
        }
    }
    /**
     * Ermittelt Spielfeldgroesse und Randpunkte aus dem Layout und baut die Spielflaeche auf.
     */
    fun setGameArea(activity: Activity){
        displayPhysicalDensity = MambaStyle.physicalDensity(activity)
        displayPhysicalScale = MambaStyle.screenScale(activity)
        val layout = activity.findViewById<RelativeLayout>(R.id.layout_game_main_view) ?: run {
            gamerAreaInitialized = true
            return
        }
        totalWidth = (layout.width ).toInt()
        totalHeight = (layout.height ).toInt()
        minimalX = (totalWidth* boarderratio).toInt()
        maximalX = totalWidth-(totalWidth* boarderratio).toInt()
        middleX = ((maximalX-minimalX)/2).toInt()

        minimalY = minimalX
        maximalY = totalHeight-(minimalX)
        middleY = ((maximalY-minimalY)/2).toInt()

        edgeLeftUpper = Point(minimalX, minimalY)
        edgeRightUpper = Point(maximalX, minimalY)
        edgeLeftLower = Point(minimalX, maximalY)
        edgeRightLower = Point(maximalX, maximalY)

        playableArea = createPlayfieldPolygon(
            playfieldType,
            minimalX,
            maximalX,
            minimalY,
            maximalY
        )
        occupiedRegionGridCache = null
        totalArea = playableAreaSize()
        warmOccupiedRegionGridCache()

        // spielfeld
        var layoutParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.MATCH_PARENT,
            RelativeLayout.LayoutParams.MATCH_PARENT
        )
        //gamearea = GameQuadrat(activity, R.color.game_blue_bright, R.color.black)
        //gamearea.updatePosition(_left = minx.toFloat(), _right = maxx.toFloat(), _top = miny.toFloat(), _bottom = maxy.toFloat())
        //val layout = activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)
        //layout.addView(gamearea, layoutParams)

        // äußere begrenzungslinie des spielfeldes
        drawBoarder(activity)

        updateOccupiedAreaPercentage(activity)
        updateOccupiedAreaGoalText(activity)

        // innerer spielfeldbereich
        drawInnerBackground(activity)

        gamerAreaInitialized = true
    }


}

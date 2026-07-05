package com.geng.mamba.game

import com.geng.mamba.helper.Masterdata
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

data class MambaSpawn(
    val position: Point,
    val direction: Masterdata.MoveDirection
)

/**
 * Sucht Kopfposition und Blickrichtung gemeinsam, sodass die komplette anfangs gerade
 * Koerperlinie innerhalb des echten Stage-Polygons liegt.
 */
fun findMambaSpawn(
    polygon: List<Point>,
    bounds: PlayfieldBounds,
    bodyLength: Float,
    clearance: Double,
    random: Random = Random.Default
): MambaSpawn? {
    if (polygon.size < 3 || bodyLength < 0f || bounds.width <= 0 || bounds.height <= 0) {
        return null
    }
    val margin = ceil(clearance).toInt().coerceAtLeast(0)
    val minX = bounds.minX + margin
    val maxX = bounds.maxX - margin
    val minY = bounds.minY + margin
    val maxY = bounds.maxY - margin
    if (minX > maxX || minY > maxY) {
        return null
    }

    val directions = Masterdata.MoveDirection.entries
    repeat(180) {
        val candidate = Point(random.nextInt(minX, maxX + 1), random.nextInt(minY, maxY + 1))
        val offset = random.nextInt(directions.size)
        directions.indices.forEach { index ->
            val direction = directions[(index + offset) % directions.size]
            if (isMambaSpawnInside(candidate, direction, polygon, bodyLength, clearance)) {
                return MambaSpawn(candidate, direction)
            }
        }
    }

    val gridStep = max(10, (clearance / 2.0).roundToInt())
    var y = minY
    while (y <= maxY) {
        var x = minX
        while (x <= maxX) {
            val candidate = Point(x, y)
            directions.forEach { direction ->
                if (isMambaSpawnInside(candidate, direction, polygon, bodyLength, clearance)) {
                    return MambaSpawn(candidate, direction)
                }
            }
            x += gridStep
        }
        y += gridStep
    }
    return null
}

fun isMambaSpawnInside(
    head: Point,
    direction: Masterdata.MoveDirection,
    polygon: List<Point>,
    bodyLength: Float,
    clearance: Double
): Boolean {
    val (directionX, directionY) = direction.unitVector()
    val sampleStep = max(4.0, clearance / 2.0)
    var bodyDistance = 0.0
    while (bodyDistance < bodyLength) {
        if (!isSafeBodyPoint(head, directionX, directionY, bodyDistance, polygon, clearance)) {
            return false
        }
        bodyDistance += sampleStep
    }
    return isSafeBodyPoint(
        head,
        directionX,
        directionY,
        bodyLength.toDouble(),
        polygon,
        clearance
    )
}

private fun isSafeBodyPoint(
    head: Point,
    directionX: Int,
    directionY: Int,
    bodyDistance: Double,
    polygon: List<Point>,
    clearance: Double
): Boolean {
    val point = Point(
        (head.x - directionX * bodyDistance).roundToInt(),
        (head.y - directionY * bodyDistance).roundToInt()
    )
    return isPointInsidePolygon(point, polygon) &&
        distanceToPolygonEdges(point, polygon) >= clearance
}

fun Masterdata.MoveDirection.unitVector(): Pair<Int, Int> {
    return when (this) {
        Masterdata.MoveDirection.NORTH -> 0 to -1
        Masterdata.MoveDirection.SOUTH -> 0 to 1
        Masterdata.MoveDirection.EAST -> 1 to 0
        Masterdata.MoveDirection.WEST -> -1 to 0
    }
}

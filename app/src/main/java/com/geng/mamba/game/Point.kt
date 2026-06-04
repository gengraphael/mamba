package com.geng.mamba.game


class Point(x:Int, y:Int) {
    var x: Int = x
    var y: Int = y

    /**
     * Erstellt eine unabhaengige Kopie dieses Punktes.
     */
    fun deepCopy(): Point = Point(x, y)

    /**
     * Berechnet die kuerzeste Distanz dieses Punktes zu einer Strecke.
     */
    fun distanceToSegment(p1: Point, p2: Point): Double {
        val dx = p2.x - p1.x
        val dy = p2.y - p1.y

        if (dx == 0 && dy == 0) {
            // p1 and p2 are the same point
            return distanceTo(p1)
        }

        val t = ((x - p1.x) * dx + (y - p1.y) * dy).toDouble() / (dx * dx + dy * dy)
        val tClamped = t.coerceIn(0.0, 1.0)

        val closestX = p1.x + tClamped * dx
        val closestY = p1.y + tClamped * dy

        return Math.hypot(x - closestX, y - closestY)
    }

    /**
     * Berechnet die euklidische Distanz zu einem anderen Punkt.
     */
    fun distanceTo(other: Point): Double {
        return Math.hypot((x - other.x).toDouble(), (y - other.y).toDouble())
    }
}


/**
 * Prueft per Ray-Casting, ob ein Punkt innerhalb eines Polygons liegt.
 */
fun isPointInsidePolygon(point: Point, polygon: MutableList<Point>): Boolean {
    var intersectCount = 0
    for (i in polygon.indices) {
        val j = (i + 1) % polygon.size
        val p1 = polygon[i]
        val p2 = polygon[j]

        if (rayIntersectsSegment(point, p1, p2)) {
            intersectCount++
        }
    }
    return (intersectCount % 2 == 1)
}

/**
 * Prueft, ob ein horizontaler Strahl von einem Punkt ein Segment schneidet.
 */
private fun rayIntersectsSegment(p: Point, a: Point, b: Point): Boolean {
    val px = p.x.toDouble()
    val py = p.y.toDouble()
    val ax = a.x.toDouble()
    val ay = a.y.toDouble()
    val bx = b.x.toDouble()
    val by = b.y.toDouble()

    if (ay > by) {
        return rayIntersectsSegment(p, b, a)
    }

    if (py == ay || py == by) {
        // Punkt liegt genau auf einem horizontalen Segment
        return rayIntersectsSegment(Point(p.x, p.y + 1), a, b)
    }

    if (py > by || py < ay || px > maxOf(ax, bx)) {
        return false
    }

    if (px < minOf(ax, bx)) {
        return true
    }

    val red = if (ax != bx) (by - ay) / (bx - ax) else Double.POSITIVE_INFINITY
    val blue = if (ax != px) (py - ay) / (px - ax) else Double.POSITIVE_INFINITY
    return blue >= red
}

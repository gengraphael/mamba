package com.geng.mamba.game


class Point(x:Int, y:Int) {
    var x: Int = x
    var y: Int = y

    fun deepCopy(): Point = Point(x, y)
}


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

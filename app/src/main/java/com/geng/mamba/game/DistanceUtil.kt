package com.geng.mamba.game

import com.geng.mamba.helper.Masterdata

/**
 * Entfernt kollineare Zwischenpunkte aus einem Polygonzug.
 */
fun simplifyPoints(points: MutableList<Point>): MutableList<Point> {
    if (points.size <= 2) return points

    val simplified = mutableListOf(points.first())

    for (i in 1 until points.size - 1) {
        val a = simplified.last()
        val b = points[i]
        val c = points[i + 1]

        // Prüfe, ob a, b, c kollinear sind
        val area = (a.x * (b.y - c.y) +
                b.x * (c.y - a.y) +
                c.x * (a.y - b.y))

        if (area != 0) {
            simplified.add(b)
        }
    }

    simplified.add(points.last())
    return simplified
}

/**
 * Berechnet die kleinste Distanz eines Punktes zu allen Polygonkanten.
 */
fun distanceToPolygonEdges(point: Point, polygon: List<Point>): Double {
    if (polygon.size < 2) return Double.NaN

    var minDistance = Double.POSITIVE_INFINITY

    for (i in polygon.indices) {
        val p1 = polygon[i]
        val p2 = polygon[(i + 1) % polygon.size] // schließt die letzte Kante zum ersten Punkt ein
        val distance = point.distanceToSegment(p1, p2)
        if (distance < minDistance){
            minDistance = distance
        }
    }

    return minDistance
}


/**
 * Berechnet die Distanz der Mamba zum Spielfeldrand oder zum naechsten Spinnennetz.
 */
fun calcMambaDistance(point: Point = Masterdata.mambaPosition): Double {
    if (!Masterdata.isPointInsidePlayableArea(point)) {
        return 0.0
    }
    if (Masterdata.isPointInsideSpiderOccupiedRegion(point)) {
        return 0.0
    }

    val allNetPolygons = Masterdata.spiderNetsSnapshot()
    val allNetSegments = Masterdata.spiderNetSegmentsSnapshot()

    var smallesDistance = distanceToPolygonEdges(point, Masterdata.playableArea)
    for (segment in allNetSegments) {
        for (index in 0 until segment.size - 1) {
            val distance = point.distanceToSegment(segment[index], segment[index + 1])
            if (distance.isFinite() && distance < smallesDistance){
                smallesDistance = distance
            }
        }
    }
    for (polygon in allNetPolygons) {
        if (polygon.size < 2) {
            continue
        }
        val distance = if (isPointInsidePolygon(point, polygon)) {
            0.0

        } else {
            distanceToPolygonEdges(point, polygon)
        }
        if (distance.isFinite() && distance < smallesDistance){
            smallesDistance = distance
        }
    }
    return smallesDistance

}

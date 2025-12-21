package com.geng.mamba.game

import com.geng.mamba.helper.Masterdata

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

fun distanceToPolygonEdges(point: Point, polygon: MutableList<Point>): Double {
    if (polygon.size < 2) return Double.NaN

    var minDistance = 0.0

    for (i in polygon.indices) {
        val p1 = polygon[i]
        val p2 = polygon[(i + 1) % polygon.size] // schließt die letzte Kante zum ersten Punkt ein
        val distance = point.distanceToSegment(p1, p2)
        if (minDistance==0.0){
            minDistance = distance
        } else {
            if (distance < minDistance){
                minDistance = distance
            }
        }
    }

    return minDistance
}


fun calcMambaDistance(point: Point = Masterdata.mambaPosition): Double {
    val allNetPolygons = mutableListOf<MutableList<Point>>().apply { addAll(Masterdata.spiderNetsList) }
    //allNetPolygons.add(Masterdata.gamefieldPolygon)

    var smallesDistance = -1.0
    for (polygon in allNetPolygons) {
        val distance = if (isPointInsidePolygon(point, polygon)) {
            0.0
        } else {
            distanceToPolygonEdges(point, polygon)
        }
        //if (distance < 20){
            //print("to small distance")
            //    return distance.toInt()
        //}
        if (smallesDistance==-1.0){
            smallesDistance = distance
        } else {
            if (distance < smallesDistance){
                smallesDistance = distance
            }
        }
    }
    return smallesDistance

}
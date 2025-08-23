package com.geng.mamba.game

import com.geng.mamba.helper.Masterdata

fun distanceToPolygonEdges(point: Point, polygon: MutableList<Point>): Double {
    if (polygon.size < 2) return Double.NaN

    var minDistance = Masterdata.minimalDistanceMambaNet

    for (i in polygon.indices) {
        val p1 = polygon[i]
        val p2 = polygon[(i + 1) % polygon.size] // schließt die letzte Kante zum ersten Punkt ein
        val distance = point.distanceToSegment(p1, p2)
        if (distance < minDistance) {
            minDistance = distance
        }
    }

    return minDistance
}


fun calcMambaDistance(){
    val allNetPolygons = mutableListOf<MutableList<Point>>().apply { addAll(Masterdata.spiderNetsPolygon) }
    allNetPolygons.add(Masterdata.gamefieldPolygon)

    for (polygon in allNetPolygons) {
        val distance = distanceToPolygonEdges(Masterdata.mambaposition, polygon)
        if (distance < 20){
            print("to small distance")
        }
    }

}
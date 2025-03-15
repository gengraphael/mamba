package com.geng.mamba.game

fun speedCalculation(width: Int, height: Int, speed: Int): Pair<Long, Int> {
    val speedPercent = (speed.toFloat())/100.0
    var distanceRation = (width*speedPercent).toFloat()

    var distance = 1
    if (distanceRation>200){
        distance = 3
        distanceRation = distanceRation / 3
    }

    val speedwait = (1000.0/distanceRation).toLong()
    return Pair(speedwait, distance)
}
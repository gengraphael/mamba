package com.geng.mamba.game

val fps = 30

fun speedCalculation(width: Int, height: Int, speed: Int): Pair<Long, Int> {
//    val old=false
//    if(old){
//        val speedPercent = (speed.toFloat())/100.0
//        var distanceRation = (width*speedPercent).toFloat()
//
//        var distance = 1
//        if (distanceRation>200){
//            distance = 3
//            distanceRation = distanceRation / 3
//        }
//
//        val speedwait = (1000.0/distanceRation).toLong()
//        return Pair(speedwait, distance)
//    } else {
        val waitPerStepMS = 1000/fps
        val distancePerMS = height.toDouble() / speed.toDouble()
        val distancePerStep = distancePerMS * waitPerStepMS
        return Pair(waitPerStepMS.toLong(), distancePerStep.toInt())
//    }

}
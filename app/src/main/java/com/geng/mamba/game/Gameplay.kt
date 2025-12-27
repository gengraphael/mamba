package com.geng.mamba.game

import android.app.Activity
import com.geng.mamba.helper.Masterdata

val boarderratio = 0.025
val dotratio = 0.04

enum class Gametype {
    CATCH, TRAP
}

enum class CallbackCaller{
    Mamba, Spider
}

interface MovementCallback{
    fun movement(caller: CallbackCaller)
}

class Gameplay(
    val activity: Activity,
    val mamba: Mamba,
    val spider: Spider,
    levels: MutableList<Level>,
    val gametype: Gametype
) {
    var alllevels = levels
    var currentlevel: Int = 0
    var occupiedChecked: Boolean = false

    val movementCallback = object : MovementCallback {
        override fun movement(caller: CallbackCaller) {
            Thread {
                //if (caller == CallbackCaller.Spider) {
                //    print("spider")
                //}
                //if (caller == CallbackCaller.Mamba) {
                //    print("mamba")
                //}

                // cut the spider net if the mamba catches it
                try {
                    if (Masterdata.spiderWayLine != null && Masterdata.spiderWayPoints.isNotEmpty()) {
                        val mambaX = Masterdata.mambaPosition.x
                        val mambaY = Masterdata.mambaPosition.y
                        val thresholdSquared = 4
                        val hit = Masterdata.spiderWayPoints.any { point ->
                            val dx = point.x - mambaX
                            val dy = point.y - mambaY
                            dx * dx + dy * dy <= thresholdSquared
                        }
                        if (hit) {
                            Masterdata.spiderWayPoints.clear()
                            Masterdata.spiderWayLineUnbiten = false
                            activity.runOnUiThread {
                                Masterdata.spiderWayLine!!.setPoints(Masterdata.spiderWayPoints)
                            }
                        }
                    }
                } catch (e: Exception){
                    print("Exception cut the spider net")
                }

                if (gametype == Gametype.CATCH) {
                    val catched: Boolean = checkCatched()
                    if (catched) {
                        currentlevel += 1
                        mamba.currentLevel = alllevels[currentlevel]
                        spider.currentLevel = alllevels[currentlevel]
                    }
                }

                if (gametype == Gametype.TRAP) {
                    val catched: Boolean = checkCatched()
                    if (catched) {
                        gameover(activity)
                        mamba.stopMamba()
                        spider.stopSpider()
                    }

                    if (!occupiedChecked){
                        val occupied: Boolean = checkOccupied()
                        if(occupied){
                            occupiedChecked = true
                            Masterdata.defaults(activity) // at beginning to stop occupied again
                            Thread.sleep(100)

                            mamba.stopMamba()
                            spider.stopSpider()
                            Thread.sleep(100)

                            currentlevel += 1
                            activity.runOnUiThread(Runnable {
                                // init happend in listener of currentLevel in mamba & spider
                                mamba.currentLevel = alllevels[currentlevel]
                                spider.currentLevel = alllevels[currentlevel]
                            })
                            Masterdata.updateLevelAreaText(activity, (currentlevel+1).toString())
                            Masterdata.updateOccupiedAreaText(activity)
                            // TODO countdown

                            //mamba.startMamba()
                            //spider.startSpider()

                            Thread.sleep(100)
                            Thread {mamba.walk()}.start()
                            Thread {spider.walk()}.start()
                            occupiedChecked=false
                        }
                    }

                }
            }.start()
        }
    }

    private fun checkOccupied(): Boolean {
        if (Masterdata.occupiedAreaPercentage>Masterdata.occupiedAreaGoal ){
            //print("occupied")
            return true
        }
        return false
    }

    private fun checkCatched(): Boolean {
        val size = 50
        val positionMamba = Masterdata.mambaPosition
        val positionSpider = Masterdata.spiderPosition

        if (positionSpider.x in positionMamba.x..positionMamba.x+size && positionSpider.y in positionMamba.y..positionMamba.y+size){
            print("catched")
            return true
        }

        if (positionMamba.x in positionSpider.x..positionSpider.x+size && positionMamba.y in positionSpider.y..positionSpider.y+size){
            print("catched")
            return true
        }
        return false
    }

    fun stop() {
        mamba.stopMamba()
        spider.stopSpider()
    }
}
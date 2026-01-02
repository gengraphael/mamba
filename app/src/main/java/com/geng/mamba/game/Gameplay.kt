package com.geng.mamba.game

import android.app.Activity
import com.geng.mamba.R
import com.geng.mamba.helper.ConfigMainHelper
import com.geng.mamba.helper.Masterdata
import kotlin.math.abs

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
    private var isHighscoreRecorded: Boolean = false
    private var isAmountGamesPlayedRecorded: Boolean = false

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
                cutSpiderLineByMamba()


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
                        recordHighscore()
                        recordAmountGamesPlayed()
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
                            val currentlevelText = (currentlevel+1).toString()
                            activity.runOnUiThread(Runnable {
                                // init happend in listener of currentLevel in mamba & spider
                                mamba.currentLevel = alllevels[currentlevel]
                                spider.currentLevel = alllevels[currentlevel]
                            })
                            Masterdata.updateLevelAreaText(activity, currentlevelText)
                            Masterdata.updateOccupiedAreaText(activity)
                            // TODO countdown

                            //mamba.startMamba()
                            //spider.startSpider()

                            Thread.sleep(100)

                            wordart(activity, arrayOf("LEVEL "+currentlevelText, "IN", "3", "2", "1"), 700, 300, R.color.game_white)

                            Thread {
                                Thread.sleep(5500)
                                mamba.walk()
                            }.start()
                            Thread {
                                Thread.sleep(5500)
                                spider.walk()
                            }.start()
                            occupiedChecked=false
                        }
                    }

                }
            }.start()
        }
    }

    private fun cutSpiderLineByMamba() {
        val line = Masterdata.spiderWayLine ?: return
        val points = Masterdata.spiderWayPoints
        if (points.isEmpty()) return

        val mambaPosition = Masterdata.mambaPosition
        val mambaX = mambaPosition.x
        val mambaY = mambaPosition.y
        val thresholdSquared = 4
        for (index in 0 until points.size) {
            val point = points[index]
            val dx = point.x - mambaX
            val dy = point.y - mambaY
            if (dx * dx + dy * dy <= thresholdSquared) {
                points.clear()
                Masterdata.spiderWayLineUnbiten = false
                activity.runOnUiThread {
                    line.setPoints(points)
                }
                return
            }
        }
    }

    private fun checkOccupied(): Boolean {
        return Masterdata.occupiedAreaPercentage > Masterdata.occupiedAreaGoal
    }

    private fun recordHighscore() {
        if (isHighscoreRecorded) {
            return
        }
        if (Masterdata.totalPoints <= 0) {
            return
        }
        isHighscoreRecorded = true
        val timestamp = System.currentTimeMillis()
        ConfigMainHelper().addHighscore(activity, Masterdata.totalPoints, timestamp)
    }

    private fun recordAmountGamesPlayed() {
        if (isAmountGamesPlayedRecorded) {
            return
        }
        isAmountGamesPlayedRecorded = true
        ConfigMainHelper().incrementGamesPlayed(activity)
    }

    private fun checkCatched(): Boolean {
        val size = 50
        val positionMamba = Masterdata.mambaPosition
        val positionSpider = Masterdata.spiderPosition

        val dx = positionSpider.x - positionMamba.x
        val dy = positionSpider.y - positionMamba.y
        if (abs(dx) <= size && abs(dy) <= size) {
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

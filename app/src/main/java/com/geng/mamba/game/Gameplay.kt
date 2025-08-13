package com.geng.mamba.game

import android.app.Activity
import com.geng.mamba.helper.Masterdata
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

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

    val movementCallback = object : MovementCallback {
        override fun movement(caller: CallbackCaller) {
            Thread {
                if (caller == CallbackCaller.Spider) {
                    print("spider")
                }
                if (caller == CallbackCaller.Mamba) {
                    print("mamba")
                }

                // cut the spider net if the mamba catches it
                try {
                    if (Masterdata.spidermovementLine != null && Masterdata.spidermovement.isNotEmpty()) {
                        val mambaX = Masterdata.mambaposition.first
                        val mambaY = Masterdata.mambaposition.second
                        val thresholdSquared = 4
                        val hit = Masterdata.spidermovement.any { point ->
                            val dx = point.x - mambaX
                            val dy = point.y - mambaY
                            dx * dx + dy * dy <= thresholdSquared
                        }
                        if (hit) {
                            Masterdata.spidermovement.clear()
                            activity.runOnUiThread {
                                Masterdata.spidermovementLine!!.setPoints(Masterdata.spidermovement)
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
                        mamba.stop()
                        spider.stop()
                    }
                }
            }.start()
        }
    }

    private fun checkCatched(): Boolean {
        val size = 50
        val positionMamba = Masterdata.mambaposition.copy()
        val positionSpider = Masterdata.spiderposition.copy()

        if (positionSpider.first in positionMamba.first..positionMamba.first+size && positionSpider.second in positionMamba.second..positionMamba.second+size){
            print("catched")
            return true
        }

        if (positionMamba.first in positionSpider.first..positionSpider.first+size && positionMamba.second in positionSpider.second..positionSpider.second+size){
            print("catched")
            return true
        }
        return false
    }

    fun stop() {
        mamba.stop()
        spider.stop()
    }
}
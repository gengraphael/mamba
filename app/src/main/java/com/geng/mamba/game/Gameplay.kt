package com.geng.mamba.game

import android.app.Activity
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

interface MovementCallback {
    fun movement(caller: CallbackCaller)
}

/**
 * Coordinates the interaction between the mamba and the spider on the game board.
 *
 * @param activity host activity used for UI operations
 * @param mamba the player character
 * @param spider the enemy character
 * @param levels list of available game levels
 * @param gametype type of the game to play
 */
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
            GlobalScope.launch {
                if (caller == CallbackCaller.Spider) {
                    print("spider")
                }
                if (caller == CallbackCaller.Mamba) {
                    print("mamba")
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
                        showGameOverDialog(activity)
                        mamba.stop()
                        spider.stop()
                    }
                }
            }
        }
    }

    /**
     * Determines whether the mamba and spider currently overlap.
     *
     * @return `true` if a collision is detected
     */
    private fun checkCatched(): Boolean {
        val size = 50
        val positionMamba = mamba.currentPosition
        val positionSpider = spider.currentPosition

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

    /**
     * Stops both the mamba and the spider from moving.
     */
    fun stop() {
        mamba.stop()
        spider.stop()
    }
}
package com.geng.mamba.game

import kotlin.math.pow

class Levelconfig {
    private val baseSpeed = 10000
    private val minimumMambaSpeed = 180
    private val minimumSpiderSpeed = 260
    private val incrementsSpider = listOf(7,12,17,22,27,29,31,33,36,40,45,51,58,60,62,64,66,68,70,72,74,76,77,78,79)
    private val incrementsMamba =  listOf(5,11,17,23,29,31,34,37,41,46,52,58,65,67,69,71,73,75,77,79,81,83,84,85,86)

    /**
     * Erstellt die initiale Level-Liste mit dem Startlevel.
     */
    fun getLevels(): MutableList<Level> {
        return mutableListOf(createLevel(0))
    }

    /**
     * Stellt sicher, dass ein Level fuer den gewuenschten Index existiert.
     */
    fun ensureLevel(levels: MutableList<Level>, levelIndex: Int): Level {
        require(levelIndex >= 0) { "Level index must not be negative." }
        while (levels.size <= levelIndex) {
            levels.add(createLevel(levels.size))
        }
        return levels[levelIndex]
    }

    /**
     * Baut die Geschwindigkeitskonfiguration fuer ein einzelnes Level.
     */
    private fun createLevel(levelIndex: Int): Level {
        if (levelIndex == 0) {
            return Level(mambaspeed = baseSpeed, mambaamount = 1, spiderspeed = baseSpeed + 300)
        }

        return Level(
            mambaspeed = speedFromIncrement(levelIndex, incrementsMamba, minimumMambaSpeed),
            mambaamount = 1,
            spiderspeed = speedFromIncrement(levelIndex, incrementsSpider, minimumSpiderSpeed)
        )
    }

    /**
     * Berechnet aus einem prozentualen Fortschritt die Bewegungszeit pro Level.
     */
    private fun speedFromIncrement(levelIndex: Int, increments: List<Int>, minimumSpeed: Int): Int {
        val increment = if (levelIndex <= increments.size) {
            increments[levelIndex - 1].toDouble()
        } else {
            val extraLevels = levelIndex - increments.size
            100.0 - ((100.0 - increments.last()) * 0.90.pow(extraLevels.toDouble()))
        }

        return ((1.0 - (increment / 100.0)) * baseSpeed).toInt().coerceAtLeast(minimumSpeed)
    }
}

class Level(val mambaspeed: Int, val mambaamount: Int, val spiderspeed: Int) {

}

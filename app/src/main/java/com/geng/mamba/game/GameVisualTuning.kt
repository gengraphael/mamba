package com.geng.mamba.game

import com.geng.mamba.helper.Masterdata
import kotlin.math.min

object GameVisualTuning {
    const val spiderNetPatternAlpha = 30
    const val spiderVisualScale = 1.0f
    const val mambaVisualScale = 1.0f

    private const val creatureSizeRatioOfShortSide = 0.04f
    private const val minimumCreatureSizePx = 24f
    private const val spawnSafetyDistanceRatioOfShortSide = 0.20f
    private const val spawnSafetyCollisionMultiplier = 4f

    fun spiderSizePx(): Float {
        return creatureBaseSizePx() * spiderVisualScale
    }

    fun mambaSizePx(): Float {
        return creatureBaseSizePx() * mambaVisualScale
    }

    fun collisionBoxPx(): Float {
        return maxOf(spiderSizePx(), mambaSizePx()) * 1.15f
    }

    /**
     * Mindestabstand eines Spinnen-Spawns zur gesamten Mamba-Koerperlinie.
     */
    fun spawnSafetyDistancePx(): Float {
        return maxOf(
            playfieldShortSidePx() * spawnSafetyDistanceRatioOfShortSide,
            collisionBoxPx() * spawnSafetyCollisionMultiplier
        )
    }

    private fun creatureBaseSizePx(): Float {
        return (playfieldShortSidePx() * creatureSizeRatioOfShortSide)
            .coerceAtLeast(minimumCreatureSizePx)
    }

    private fun playfieldShortSidePx(): Float {
        val playableWidth = (Masterdata.maximalX - Masterdata.minimalX).toFloat()
        val playableHeight = (Masterdata.maximalY - Masterdata.minimalY).toFloat()
        if (playableWidth > 0f && playableHeight > 0f) {
            return min(playableWidth, playableHeight)
        }

        val totalWidth = Masterdata.totalWidth.toFloat()
        val totalHeight = Masterdata.totalHeight.toFloat()
        if (totalWidth > 0f && totalHeight > 0f) {
            return min(totalWidth, totalHeight)
        }

        return minimumCreatureSizePx / creatureSizeRatioOfShortSide
    }
}

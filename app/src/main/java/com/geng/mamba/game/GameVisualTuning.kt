package com.geng.mamba.game

import com.geng.mamba.helper.Masterdata
import kotlin.math.roundToInt

object GameVisualTuning {
    const val spiderNetPatternAlpha = 30
    const val spiderVisualScale = 1.0f
    const val mambaVisualScale = 1.0f

    private const val creatureReferenceSizeDp = 16f
    private const val minimumCreatureSizeDp = 12f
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

    fun lineStrokePx(): Float {
        return scaledDpPx(4f).coerceAtLeast(2f)
    }

    fun borderStrokePx(): Float {
        return scaledDpPx(5f).coerceAtLeast(2.5f)
    }

    fun netSegmentStrokePx(): Float {
        return scaledDpPx(2.4f).coerceAtLeast(1.2f)
    }

    fun netPatternStrokePx(smallerSidePx: Float): Float {
        return (smallerSidePx * 0.006f).coerceIn(
            scaledDpPx(1f).coerceAtLeast(1f),
            scaledDpPx(3f).coerceAtLeast(2f)
        )
    }

    fun notebookGridSizePx(): Float {
        return scaledDpPx(32f).coerceAtLeast(18f)
    }

    fun notebookGridStrokePx(): Float {
        return scaledDpPx(1.4f).coerceAtLeast(1f)
    }

    fun notebookMarginStrokePx(): Float {
        return scaledDpPx(2.2f).coerceAtLeast(1.4f)
    }

    fun notebookMarginOffsetPx(fieldWidthPx: Float): Float {
        return minOf(scaledDpPx(44f), fieldWidthPx * 0.12f)
    }

    fun movementSpeedReferencePx(): Int {
        return scaledDpPx(760f).roundToInt().coerceAtLeast(320)
    }

    fun mambaMinimumTravelPx(): Int {
        return maxOf(
            scaledDpPx(84f).roundToInt(),
            (mambaSizePx() * 2.4f).roundToInt()
        ).coerceAtLeast(40)
    }

    fun mambaMovementClearancePx(): Double {
        return maxOf(
            scaledDpPx(12f),
            mambaSizePx() * 0.42f,
            borderStrokePx() * 2f
        ).toDouble()
    }

    private fun creatureBaseSizePx(): Float {
        return scaledDpPx(creatureReferenceSizeDp)
            .coerceAtLeast(physicalDpPx(minimumCreatureSizeDp))
    }

    private fun scaledDpPx(dp: Float): Float {
        return physicalDpPx(dp) * Masterdata.displayPhysicalScale.coerceIn(0.78f, 1.80f)
    }

    private fun physicalDpPx(dp: Float): Float {
        return dp * Masterdata.displayPhysicalDensity.coerceIn(0.75f, 5.5f)
    }

    private fun playfieldShortSidePx(): Float {
        val playableWidth = (Masterdata.maximalX - Masterdata.minimalX).toFloat()
        val playableHeight = (Masterdata.maximalY - Masterdata.minimalY).toFloat()
        if (playableWidth > 0f && playableHeight > 0f) {
            return minOf(playableWidth, playableHeight)
        }

        val totalWidth = Masterdata.totalWidth.toFloat()
        val totalHeight = Masterdata.totalHeight.toFloat()
        if (totalWidth > 0f && totalHeight > 0f) {
            return minOf(totalWidth, totalHeight)
        }

        return scaledDpPx(390f)
    }
}

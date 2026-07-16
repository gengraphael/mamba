package com.geng.mamba.game

import com.geng.mamba.R
import kotlin.math.roundToInt
import kotlin.random.Random

data class PlayfieldBounds(
    val minX: Int,
    val maxX: Int,
    val minY: Int,
    val maxY: Int
) {
    val width: Int get() = maxX - minX
    val height: Int get() = maxY - minY
}

/**
 * Zentraler Katalog aller Spielfeldformen.
 *
 * Eine neue Form wird als weiterer Enum-Eintrag mit stabiler ID, Textressource und eigener
 * Polygonfunktion hinzugefuegt. Settings, Highscore und Persistenz uebernehmen sie automatisch.
 */
enum class PlayfieldType(
    val storageValue: String,
    val labelResId: Int
) {
    SQUARE("square", R.string.playfield_square) {
        override fun createPolygon(bounds: PlayfieldBounds): MutableList<Point> {
            return rectangle(bounds)
        }
    },
    U_SHAPE("u-shape", R.string.playfield_u_shape) {
        override fun createPolygon(bounds: PlayfieldBounds): MutableList<Point> {
            return centeredNotchPolygon(bounds, topDepthRatio = 0.30f)
        }
    },
    H_SHAPE("h-shape", R.string.playfield_h_shape) {
        override fun createPolygon(bounds: PlayfieldBounds): MutableList<Point> {
            return centeredNotchPolygon(
                bounds,
                topDepthRatio = 0.30f,
                bottomDepthRatio = 0.30f
            )
        }
    },
    PLUS_SHAPE("plus-shape", R.string.playfield_plus_shape) {
        override fun createPolygon(bounds: PlayfieldBounds): MutableList<Point> = plusPolygon(bounds)
    },
    E_SHAPE("e-shape", R.string.playfield_e_shape) {
        override fun createPolygon(bounds: PlayfieldBounds): MutableList<Point> = ePolygon(bounds)
    },
    ZIGZAG_SHAPE("zigzag-shape", R.string.playfield_zigzag_shape) {
        override fun createPolygon(bounds: PlayfieldBounds): MutableList<Point> = zigzagPolygon(bounds)
    },
    MIXED("mixed", R.string.playfield_mixed) {
        override fun createPolygon(bounds: PlayfieldBounds): MutableList<Point> = rectangle(bounds)
    };

    abstract fun createPolygon(bounds: PlayfieldBounds): MutableList<Point>

    companion object {
        fun fromStorageValue(value: String?): PlayfieldType {
            val normalizedValue = value?.lowercase()
            return entries.firstOrNull { it.storageValue == normalizedValue }
                ?: when (normalizedValue) {
                    "u", "ushape" -> U_SHAPE
                    "h", "hshape" -> H_SHAPE
                    "plus", "plusshape" -> PLUS_SHAPE
                    "e", "eshape" -> E_SHAPE
                    "zigzag", "zigzagshape", "zshape" -> ZIGZAG_SHAPE
                    "random" -> MIXED
                    else -> SQUARE
                }
        }

        fun randomConcrete(excluding: PlayfieldType? = null, random: Random = Random.Default): PlayfieldType {
            val concreteTypes = entries.filter { it != MIXED && it != excluding }
            return concreteTypes[random.nextInt(concreteTypes.size)]
        }

        fun indexOf(value: PlayfieldType): Int {
            return entries.indexOf(value).coerceAtLeast(0)
        }

        fun atIndex(index: Int): PlayfieldType {
            return entries.getOrElse(index) { SQUARE }
        }

        fun labels(labelProvider: (Int) -> CharSequence): List<CharSequence> {
            return entries.map { type -> labelProvider(type.labelResId) }
        }
    }
}

private fun rectangle(bounds: PlayfieldBounds): MutableList<Point> {
    return mutableListOf(
        Point(bounds.minX, bounds.minY),
        Point(bounds.maxX, bounds.minY),
        Point(bounds.maxX, bounds.maxY),
        Point(bounds.minX, bounds.maxY)
    )
}

private fun centeredNotchPolygon(
    bounds: PlayfieldBounds,
    topDepthRatio: Float = 0f,
    bottomDepthRatio: Float = 0f,
    notchWidthRatio: Float = 0.20f
): MutableList<Point> {
    val halfNotchRatio = notchWidthRatio / 2f
    val notchLeft = bounds.minX + (bounds.width * (0.5f - halfNotchRatio)).roundToInt()
    val notchRight = bounds.minX + (bounds.width * (0.5f + halfNotchRatio)).roundToInt()
    val points = mutableListOf(Point(bounds.minX, bounds.minY))

    if (topDepthRatio > 0f) {
        val notchTopDepth = bounds.minY + (bounds.height * topDepthRatio).roundToInt()
        points.add(Point(notchLeft, bounds.minY))
        points.add(Point(notchLeft, notchTopDepth))
        points.add(Point(notchRight, notchTopDepth))
        points.add(Point(notchRight, bounds.minY))
    }
    points.add(Point(bounds.maxX, bounds.minY))
    points.add(Point(bounds.maxX, bounds.maxY))

    if (bottomDepthRatio > 0f) {
        val notchBottomDepth = bounds.maxY - (bounds.height * bottomDepthRatio).roundToInt()
        points.add(Point(notchRight, bounds.maxY))
        points.add(Point(notchRight, notchBottomDepth))
        points.add(Point(notchLeft, notchBottomDepth))
        points.add(Point(notchLeft, bounds.maxY))
    }
    points.add(Point(bounds.minX, bounds.maxY))
    return points
}

private fun plusPolygon(bounds: PlayfieldBounds): MutableList<Point> {
    val left = bounds.xAt(0.35f)
    val right = bounds.xAt(0.65f)
    val top = bounds.yAt(0.35f)
    val bottom = bounds.yAt(0.65f)
    return mutableListOf(
        Point(left, bounds.minY), Point(right, bounds.minY), Point(right, top),
        Point(bounds.maxX, top), Point(bounds.maxX, bottom), Point(right, bottom),
        Point(right, bounds.maxY), Point(left, bounds.maxY), Point(left, bottom),
        Point(bounds.minX, bottom), Point(bounds.minX, top), Point(left, top)
    )
}

private fun ePolygon(bounds: PlayfieldBounds): MutableList<Point> {
    val spineRight = bounds.xAt(0.35f)
    val middleRight = bounds.xAt(0.80f)
    val topBarBottom = bounds.yAt(0.20f)
    val middleBarTop = bounds.yAt(0.40f)
    val middleBarBottom = bounds.yAt(0.60f)
    val bottomBarTop = bounds.yAt(0.80f)
    return mutableListOf(
        Point(bounds.minX, bounds.minY), Point(bounds.maxX, bounds.minY),
        Point(bounds.maxX, topBarBottom), Point(spineRight, topBarBottom),
        Point(spineRight, middleBarTop), Point(middleRight, middleBarTop),
        Point(middleRight, middleBarBottom), Point(spineRight, middleBarBottom),
        Point(spineRight, bottomBarTop), Point(bounds.maxX, bottomBarTop),
        Point(bounds.maxX, bounds.maxY), Point(bounds.minX, bounds.maxY)
    )
}

private fun zigzagPolygon(bounds: PlayfieldBounds): MutableList<Point> {
    val topRight = bounds.xAt(0.75f)
    val bottomLeft = bounds.xAt(0.20f)
    val topBarBottom = bounds.yAt(0.35f)
    val bottomBarTop = bounds.yAt(0.65f)
    return mutableListOf(
        Point(bounds.minX, bounds.minY), Point(topRight, bounds.minY),
        Point(topRight, bottomBarTop), Point(bounds.maxX, bottomBarTop),
        Point(bounds.maxX, bounds.maxY), Point(bottomLeft, bounds.maxY),
        Point(bottomLeft, topBarBottom), Point(bounds.minX, topBarBottom)
    )
}

private fun PlayfieldBounds.xAt(ratio: Float): Int = minX + (width * ratio).roundToInt()

private fun PlayfieldBounds.yAt(ratio: Float): Int = minY + (height * ratio).roundToInt()

fun createPlayfieldPolygon(
    type: PlayfieldType,
    minX: Int,
    maxX: Int,
    minY: Int,
    maxY: Int
): MutableList<Point> {
    require(minX < maxX && minY < maxY) { "Playfield bounds must have a positive size." }
    return type.createPolygon(PlayfieldBounds(minX, maxX, minY, maxY))
}

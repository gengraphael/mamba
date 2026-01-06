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
    private var lastMambaPosition: Point? = null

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

                            Thread {
                                wordart(
                                    activity,
                                    arrayOf(
                                        activity.getString(R.string.wordart_level, currentlevelText),
                                        activity.getString(R.string.wordart_in),
                                        "3",
                                        "2",
                                        "1",
                                    ),
                                    700,
                                    300,
                                    R.color.purple_700,
                                )
                                Thread {mamba.walk()}.start()
                                Thread {spider.walk()}.start()
                            }.start()
                            occupiedChecked=false
                        }
                    }

                }
            }.start()
        }
    }

    private fun cutSpiderLineByMamba() {
        val mambaPosition = Masterdata.mambaPosition
        val previousMambaPosition = lastMambaPosition
        lastMambaPosition = mambaPosition.deepCopy()

        val line = Masterdata.spiderWayLine ?: return
        val points = Masterdata.spiderWayPoints
        if (points.isEmpty() || previousMambaPosition == null) return

        val ax = previousMambaPosition.x.toDouble()
        val ay = previousMambaPosition.y.toDouble()
        val bx = mambaPosition.x.toDouble()
        val by = mambaPosition.y.toDouble()
        val mambaRadius = (Masterdata.totalWidth * dotratio) / 2.0 + 2.0
        val radiusSquared = mambaRadius * mambaRadius
        val pointCount = points.size

        val hit = if (pointCount == 1) {
            val point = points[0]
            distanceSquaredPointToSegment(
                point.x.toDouble(),
                point.y.toDouble(),
                ax,
                ay,
                bx,
                by,
            ) <= radiusSquared
        } else {
            (0 until pointCount - 1).any { index ->
                val start = points[index]
                val end = points[index + 1]
                val cx = start.x.toDouble()
                val cy = start.y.toDouble()
                val dx = end.x.toDouble()
                val dy = end.y.toDouble()

                if (!segmentsBoundsOverlap(ax, ay, bx, by, cx, cy, dx, dy, mambaRadius)) {
                    return@any false
                }

                if (segmentsIntersect(ax, ay, bx, by, cx, cy, dx, dy)) {
                    return@any true
                }

                val d1 = distanceSquaredPointToSegment(ax, ay, cx, cy, dx, dy)
                val d2 = distanceSquaredPointToSegment(bx, by, cx, cy, dx, dy)
                val d3 = distanceSquaredPointToSegment(cx, cy, ax, ay, bx, by)
                val d4 = distanceSquaredPointToSegment(dx, dy, ax, ay, bx, by)
                minOf(d1, d2, d3, d4) <= radiusSquared
            }
        }

        if (hit) {
            points.clear()
            Masterdata.spiderWayLineUnbiten = false
            activity.runOnUiThread {
                line.setPoints(points)
            }
        }
    }

    private fun distanceSquaredPointToSegment(
        px: Double,
        py: Double,
        ax: Double,
        ay: Double,
        bx: Double,
        by: Double,
    ): Double {
        val abx = bx - ax
        val aby = by - ay
        if (abx == 0.0 && aby == 0.0) {
            val dx = px - ax
            val dy = py - ay
            return dx * dx + dy * dy
        }
        val apx = px - ax
        val apy = py - ay
        val abLenSquared = abx * abx + aby * aby
        val t = (apx * abx + apy * aby) / abLenSquared
        val clampedT = t.coerceIn(0.0, 1.0)
        val closestX = ax + abx * clampedT
        val closestY = ay + aby * clampedT
        val dx = px - closestX
        val dy = py - closestY
        return dx * dx + dy * dy
    }

    private fun segmentsBoundsOverlap(
        ax: Double,
        ay: Double,
        bx: Double,
        by: Double,
        cx: Double,
        cy: Double,
        dx: Double,
        dy: Double,
        padding: Double,
    ): Boolean {
        val minAx = minOf(ax, bx) - padding
        val maxAx = maxOf(ax, bx) + padding
        val minAy = minOf(ay, by) - padding
        val maxAy = maxOf(ay, by) + padding
        val minCx = minOf(cx, dx)
        val maxCx = maxOf(cx, dx)
        val minCy = minOf(cy, dy)
        val maxCy = maxOf(cy, dy)

        return !(maxAx < minCx || maxCx < minAx || maxAy < minCy || maxCy < minAy)
    }

    private fun segmentsIntersect(
        ax: Double,
        ay: Double,
        bx: Double,
        by: Double,
        cx: Double,
        cy: Double,
        dx: Double,
        dy: Double,
    ): Boolean {
        val o1 = orientation(ax, ay, bx, by, cx, cy)
        val o2 = orientation(ax, ay, bx, by, dx, dy)
        val o3 = orientation(cx, cy, dx, dy, ax, ay)
        val o4 = orientation(cx, cy, dx, dy, bx, by)
        val eps = 1e-9

        if (kotlin.math.abs(o1) < eps && onSegment(ax, ay, bx, by, cx, cy)) return true
        if (kotlin.math.abs(o2) < eps && onSegment(ax, ay, bx, by, dx, dy)) return true
        if (kotlin.math.abs(o3) < eps && onSegment(cx, cy, dx, dy, ax, ay)) return true
        if (kotlin.math.abs(o4) < eps && onSegment(cx, cy, dx, dy, bx, by)) return true

        return (o1 > 0) != (o2 > 0) && (o3 > 0) != (o4 > 0)
    }

    private fun orientation(
        ax: Double,
        ay: Double,
        bx: Double,
        by: Double,
        cx: Double,
        cy: Double,
    ): Double {
        return (bx - ax) * (cy - ay) - (by - ay) * (cx - ax)
    }

    private fun onSegment(
        ax: Double,
        ay: Double,
        bx: Double,
        by: Double,
        px: Double,
        py: Double,
    ): Boolean {
        return px in minOf(ax, bx)..maxOf(ax, bx) && py in minOf(ay, by)..maxOf(ay, by)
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

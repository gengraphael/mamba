package com.geng.mamba.helper

import com.geng.mamba.game.Point
import com.geng.mamba.game.PolygonLine

object Masterdata {
    var spiderposition: Pair<Int, Int> = Pair(0,0)
    var spidermovement = mutableListOf<Point>()
    var spidermovementLine: PolygonLine? = null
    var mambaposition: Pair<Int, Int> = Pair(0,0)
}
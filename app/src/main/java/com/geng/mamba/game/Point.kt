package com.geng.mamba.game


class Point(x:Int, y:Int) {
    var x: Int = x
    var y: Int = y

    fun deepCopy(): Point = Point(x, y)
}
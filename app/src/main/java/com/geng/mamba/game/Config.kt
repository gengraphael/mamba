package com.geng.mamba.game

class Levelconfig {
    fun getLevel(gametype: Gametype): MutableList<Level> {
        var levels = mutableListOf<Level>()
        levels.add(Level(mambaspeed = 1, mambaamount = 1, spiderspeed = 1))

        if (gametype==Gametype.CATCH){
            levels = mutableListOf()
            levels.add(Level(mambaspeed = 10, mambaamount = 1, spiderspeed = 15))
            levels.add(Level(mambaspeed = 20, mambaamount = 1, spiderspeed = 20))
            levels.add(Level(mambaspeed = 25, mambaamount = 1, spiderspeed = 20))
            levels.add(Level(mambaspeed = 20, mambaamount = 2, spiderspeed = 20))
            levels.add(Level(mambaspeed = 30, mambaamount = 2, spiderspeed = 30))
            levels.add(Level(mambaspeed = 40, mambaamount = 2, spiderspeed = 35))
            levels.add(Level(mambaspeed = 40, mambaamount = 1, spiderspeed = 35))
            levels.add(Level(mambaspeed = 50, mambaamount = 1, spiderspeed = 40))
            levels.add(Level(mambaspeed = 30, mambaamount = 2, spiderspeed = 20))
            levels.add(Level(mambaspeed = 40, mambaamount = 2, spiderspeed = 25))
            levels.add(Level(mambaspeed = 50, mambaamount = 2, spiderspeed = 30))
            levels.add(Level(mambaspeed = 15, mambaamount = 3, spiderspeed = 20))
            levels.add(Level(mambaspeed = 25, mambaamount = 3, spiderspeed = 25))
            levels.add(Level(mambaspeed = 35, mambaamount = 3, spiderspeed = 30))
            levels.add(Level(mambaspeed = 25, mambaamount = 4, spiderspeed = 25))
            levels.add(Level(mambaspeed = 25, mambaamount = 4, spiderspeed = 35))
            levels.add(Level(mambaspeed = 45, mambaamount = 4, spiderspeed = 40))
        }

        if (gametype==Gametype.TRAP){
            levels = mutableListOf()
            val baseSpeed = 10000
            val incrementerSpider = 5
            val incrementerMamba = 7
            levels.add(Level(mambaspeed = baseSpeed, mambaamount = 1, spiderspeed = baseSpeed))
            for (i in 1..12){
                val mambaspeed = ((1-((incrementerMamba.toDouble()/100)*i))*baseSpeed).toInt()
                val spiderspeed = ((1-((incrementerSpider.toDouble()/100)*i))*baseSpeed).toInt()
                levels.add(Level(mambaspeed = mambaspeed, mambaamount = 1, spiderspeed = spiderspeed))
            }
        }
        return levels
    }
}

class Level(val mambaspeed: Int, val mambaamount: Int, val spiderspeed: Int) {

}
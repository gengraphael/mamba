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
            //val incrementerSpider = 5
            //val incrementerMamba = 7
            levels.add(Level(mambaspeed = baseSpeed, mambaamount = 1, spiderspeed = baseSpeed+300))

            var incrementsSpider = listOf(7,12,17,22,27,29,31,33,36,40,45,51,58,60,62,64,66,68,70,72,74,76,77,78,79)
            //incrementsSpider = listOf(7,12,17,22)
            var incrementsMamba =  listOf(5,11,17,23,29,31,34,37,41,46,52,58,65,67,69,71,73,75,77,79,81,83,84,85,86)
            //incrementsMamba =  listOf(20,40,60,80)

            for ((incrementSpider, incrementMamba) in incrementsSpider.zip(incrementsMamba)){
                val mambaspeed = ((1-((incrementMamba.toDouble()/100)))*baseSpeed).toInt()
                val spiderspeed = ((1-((incrementSpider.toDouble()/100)))*baseSpeed).toInt()
                levels.add(Level(mambaspeed = mambaspeed, mambaamount = 1, spiderspeed = spiderspeed))
            }

        //for (i in 1..12){
                //val mambaspeed = ((1-((incrementerMamba.toDouble()/100)*i))*baseSpeed).toInt()
                //val spiderspeed = ((1-((incrementerSpider.toDouble()/100)*i))*baseSpeed).toInt()
                //    levels.add(Level(mambaspeed = mambaspeed, mambaamount = 1, spiderspeed = spiderspeed))
            //}
        }
        return levels
    }
}

class Level(val mambaspeed: Int, val mambaamount: Int, val spiderspeed: Int) {

}
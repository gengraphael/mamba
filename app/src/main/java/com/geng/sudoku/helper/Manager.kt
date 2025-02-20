package com.geng.sudoku.helper

import android.app.Activity
import com.geng.sudoku.R
import com.geng.sudoku.game.SudokuGenerator
import com.geng.sudoku.isAdfree
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class Manager(private val activity: Activity) {
    lateinit var adView: AdView
    private var adJob: Job? = null
    private val adInterval: Long = 15000

    fun mainPage(){
        ManagerMainPage(activity).mainPage(this)

        // adds banner
        if (!isAdfree) {
            MobileAds.initialize(activity)
            adView = activity.findViewById(R.id.adView)
            adJob = CoroutineScope(Dispatchers.Main).launch {
                val adRequest = AdRequest.Builder().build()
                adView.loadAd(adRequest)
                while (isActive) {
                    delay(adInterval)
                    loadAd()
                }
            }
        }
    }

    fun newGamePage(){
        ManagerNewGame(activity).newGamePage(this)
    }

    fun settingsPage(){
        ManagerSettings(activity).settingsPage(this)
    }

    fun noaddsPage(){
        ManagerNoAdds(activity).noaddsPage(this)
    }

    fun gamePage(difficulty: SudokuGenerator.Difficulty) {
        ManagerGame(activity).gamePage(this, difficulty)
    }

    fun gamePageContinue() {
        ManagerGame(activity).gamePageContinue(this)
    }

    fun howtoPage() {
        ManagerHowto(activity).howtoPage(this)
    }

    private fun loadAd() {
        val adRequest = AdRequest.Builder().build()
        adView.loadAd(adRequest)
    }

    //override fun onDestroy() {
        //super.onDestroy()
        //    adJob?.cancel()
    //}
}
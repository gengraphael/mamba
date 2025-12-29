package com.geng.mamba.helper

import android.app.Activity
import com.geng.mamba.R
import com.geng.mamba.game.Gametype
import com.geng.mamba.isAdfree
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class Manager(private val activity: Activity) {
    lateinit var adView: AdView
    private var adJob: Job? = null
    private val adInterval: Long = 120000
    private var isActiveAdd: Boolean = true

    fun mainPage(){
        ManagerMainPage(activity).mainPage(this)

        // adds banner
        if (!isAdfree) {
            MobileAds.initialize(activity)
            adView = activity.findViewById(R.id.addMainPageView)
            adJob = CoroutineScope(Dispatchers.Main).launch {
                val adRequest = AdRequest.Builder().build()
                adView.loadAd(adRequest)
                isActiveAdd = true
                while (isActiveAdd) {
                    delay(adInterval)
                    loadAd()
                }
            }
        }
    }



    fun settingsPage(){
        ManagerSettings(activity).settingsPage(this)
        isActiveAdd = false
    }

    fun gamePage() {
        ManagerGame(activity).gamePage(this, Gametype.TRAP)
        isActiveAdd = false
    }

    fun gamePageContinue() {
        ManagerGame(activity).gamePageContinue(this)
        isActiveAdd = false
    }

    fun howtoPage() {
        ManagerHowto(activity).howtoPage(this)
        isActiveAdd = false
    }

    fun highscorePage() {
        ManagerHighscore(activity).highscorePage(this)
        isActiveAdd = false
    }

    private fun loadAd() {
        val adRequest = AdRequest.Builder().build()
        adView.loadAd(adRequest)
    }
}

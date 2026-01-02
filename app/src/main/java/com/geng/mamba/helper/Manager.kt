package com.geng.mamba.helper

import android.app.Activity
import android.util.Log
import com.geng.mamba.R
import com.geng.mamba.game.Gametype
import com.geng.mamba.isAdfree
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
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

    //private var tagGameoverAd: String = "ca-app-pub-5813141346456864/6063738010" //real
    private var tagGameoverAd: String = "ca-app-pub-5813141346456864/8923026687" //fake
    private var interstitialGameoverAd: InterstitialAd? = null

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


        loadGameoverAd()
        if(Masterdata.isFullScreenAfterGameover){
            Masterdata.isFullScreenAfterGameover=false
            showGameoverAd()
        }
    }

    private fun showGameoverAd() {
        if (interstitialGameoverAd != null) {
            interstitialGameoverAd?.fullScreenContentCallback =
                object : FullScreenContentCallback() {
                    override fun onAdDismissedFullScreenContent() {
                        Log.d(tagGameoverAd, "Ad was dismissed.")
                        interstitialGameoverAd = null
                    }
                    override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                        Log.d(tagGameoverAd, "Ad failed to show.")
                        interstitialGameoverAd = null
                    }
                    override fun onAdShowedFullScreenContent() {
                        Log.d(tagGameoverAd, "Ad showed fullscreen content.")
                    }
                    override fun onAdImpression() {
                        Log.d(tagGameoverAd, "Ad recorded an impression.")
                    }
                    override fun onAdClicked() {
                        Log.d(tagGameoverAd, "Ad was clicked.")
                    }
                }
            interstitialGameoverAd?.show(activity)
        } else{
            loadGameoverAd()
        }
    }

    private fun loadGameoverAd() {
        if (interstitialGameoverAd != null) {
            return
        }

        InterstitialAd.load(
            activity,
            tagGameoverAd,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    println("gameover ad loaded")
                    interstitialGameoverAd = ad
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    println(tagGameoverAd + adError.message)
                    interstitialGameoverAd = null
                }
            },
        )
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

package com.geng.mamba.helper

import android.app.Activity
import android.widget.ImageButton
import com.geng.mamba.R
import com.geng.mamba.game.Mamba
import com.geng.mamba.game.Spider
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.*
import com.geng.mamba.isAdfree


class ManagerGame(private val activity: Activity) {
    lateinit var adView: AdView
    private var adJob: Job? = null
    private val adInterval: Long = 60000
    private var isActiveAdd: Boolean = true

    private  var mamba: Mamba = Mamba(activity)
    private  var spider: Spider = Spider(activity)


    fun general(manager: Manager) {
        // init Language
        ConfigMainHelper().readLanguage(activity)?.let { LanguageHelper().changeLanguage(it) }

        // game page
        activity.setContentView(R.layout.game_page)

        // listener back button
        val btn_back: ImageButton = activity.findViewById(R.id.btn_back)
        btn_back.setOnClickListener {
            manager.mainPage()
        }


        // adds banner
        if (!isAdfree){
            MobileAds.initialize(activity)
            adView = activity.findViewById(R.id.addGamePageView)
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

    fun waitBothReady() {
        while(mamba.initialized==false){
            Thread.sleep(25)
        }
        while(spider.initialized==false){
            Thread.sleep(25)
        }
    }


    @OptIn(DelicateCoroutinesApi::class)
    fun gamePage(manager: Manager){
        general(manager)

        // setup Game
        mamba.init()
        spider.init()

        GlobalScope.launch {
            waitBothReady()
            GlobalScope.launch {
                mamba.walk()
            }
            GlobalScope.launch {
                spider.walk()
            }
        }
    }

    @OptIn(DelicateCoroutinesApi::class)
    fun gamePageContinue(manager: Manager){
        general(manager)

        // continue Game
        GlobalScope.launch{
            // nothing
        }
    }

    fun loadAd() {
        val adRequest = AdRequest.Builder().build()
        adView.loadAd(adRequest)
    }
}
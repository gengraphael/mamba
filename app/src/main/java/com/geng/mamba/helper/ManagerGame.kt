package com.geng.mamba.helper

import android.app.Activity
import android.widget.ImageButton
import com.geng.mamba.R
import com.geng.mamba.game.Gameplay
import com.geng.mamba.game.Gametype
import com.geng.mamba.game.Levelconfig
import com.geng.mamba.game.Mamba
import com.geng.mamba.game.Spider
import com.geng.mamba.game.wordart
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

    private lateinit var mamba: Mamba
    private lateinit var spider: Spider
    private lateinit var gp: Gameplay

    private var stringSTART:String = activity.getString(R.string.wordart_start)
    private var stringIN:String = activity.getString(R.string.wordart_in)
    private var stringCONTINUE:String = activity.getString(R.string.wordart_continue)


    fun general(manager: Manager) {
        // init Language
        ConfigMainHelper().readLanguage(activity)?.let { LanguageHelper().changeLanguage(it) }

        // game page
        activity.setContentView(R.layout.game_page)

        // listener back button
        val btn_back: ImageButton = activity.findViewById(R.id.btn_back)
        btn_back.setOnClickListener {
            if (this::gp.isInitialized) {
                gp.stop()
                Continue().onBackPressed(activity, gp)
            }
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

    fun waitGameAreaInitialized() {
        while(Masterdata.gamerAreaInitialized==false){
            Thread.sleep(25)
        }
    }

    fun waitBothReady() {
        while(mamba.initialized==false){
            Thread.sleep(25)
        }
        while(spider.isSpiderInitialized==false){
            Thread.sleep(25)
        }
    }

    fun gamePageCreated(gametype: Gametype){
        val levels = Levelconfig().getLevel(gametype)

        Masterdata.reset(activity)
        mamba = Mamba(activity, levels[0])
        spider = Spider(activity, levels[0])
        gp = Gameplay(activity, mamba, spider, levels, gametype)
        Continue().allowSavingOnBack()

        // setup Game
        activity.runOnUiThread(kotlinx.coroutines.Runnable {
            Masterdata.setGameArea(activity)
        })
        waitGameAreaInitialized()

        // init both mamba and spider
        mamba.initMamba()
        spider.initSpider()

        // callbacks
        mamba.callback = gp.movementCallback
        spider.callback = gp.movementCallback

        waitBothReady()

        Thread {
            wordart(
                activity,
                arrayOf(
                    stringSTART,
                    stringIN,
                ),
                600,
                200,
                R.color.purple_700,
            )
            wordart(activity, arrayOf("3", "2", "1"), 300, 50, R.color.purple_700)
            Thread {mamba.walk()}.start()
            Thread {spider.walk()}.start()
        }.start()


    }

    fun gamePage(manager: Manager, gametype: Gametype){
        general(manager)

        val btn_back: ImageButton = activity.findViewById(R.id.btn_back)
        btn_back.post {
            gamePageCreated(gametype)
        }
    }

    fun gamePageContinue(manager: Manager){
        general(manager)

        // continue Game
        val btn_back: ImageButton = activity.findViewById(R.id.btn_back)
        btn_back.post {
            val state = Continue().readState(activity)
            if (state == null) {
                Continue().clear(activity)
                manager.mainPage()
                return@post
            }
            val levels = Levelconfig().getLevel(Gametype.TRAP)
            val validatedState = Continue().readStateForLevels(activity, levels)
            if (validatedState == null) {
                Continue().clear(activity)
                manager.mainPage()
                return@post
            }

            Masterdata.reset(activity)
            mamba = Mamba(activity, levels[validatedState.levelIndex])
            spider = Spider(activity, levels[validatedState.levelIndex])
            gp = Gameplay(activity, mamba, spider, levels, Gametype.TRAP)
            gp.currentlevel = validatedState.levelIndex
            Continue().allowSavingOnBack()

            activity.runOnUiThread(kotlinx.coroutines.Runnable {
                Masterdata.setGameArea(activity)
            })
            waitGameAreaInitialized()

            mamba.initMamba()
            spider.initSpider()

            mamba.callback = gp.movementCallback
            spider.callback = gp.movementCallback

            waitBothReady()

            Continue().applyState(activity, spider, validatedState, levels)
            mamba.setPosition(Masterdata.mambaPosition)
            spider.setPosition(Masterdata.spiderPosition)

            Thread {
                wordart(
                    activity,
                    arrayOf(stringCONTINUE,stringIN,),
                    600,
                    200,
                    R.color.purple_700,
                )
                wordart(activity, arrayOf("3", "2", "1"), 300, 50, R.color.purple_700)
                Thread { mamba.walk() }.start()
                Thread { spider.walk() }.start()
            }.start()
        }
    }

    fun loadAd() {
        val adRequest = AdRequest.Builder().build()
        adView.loadAd(adRequest)
    }
}

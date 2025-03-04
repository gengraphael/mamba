package com.geng.sudoku.helper

import android.app.Activity
import android.widget.ImageButton
import com.geng.sudoku.R
import com.geng.sudoku.game.Playfield
import com.geng.sudoku.game.Sudoku
import com.geng.sudoku.game.SudokuGenerator
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.*
import com.geng.sudoku.isAdfree


class ManagerGame(private val activity: Activity) {
    lateinit var adView: AdView
    private var adJob: Job? = null
    private val adInterval: Long = 60000
    private var isActiveAdd: Boolean = true

    val playfield: Playfield = Playfield(activity)
    val sudoku: Sudoku = Sudoku(activity, playfield)

    fun general(manager: Manager) {
        // init Language
        ConfigMainHelper().readLanguage(activity)?.let { LanguageHelper().changeLanguage(it) }

        activity.setContentView(R.layout.game_page)

        // listener back button
        val btn_back: ImageButton = activity.findViewById(R.id.btn_back)
        btn_back.setOnClickListener {
            manager.mainPage()
            sudoku.saveAndStop()
            isActiveAdd = false
        }

        // setup Buttons
        playfield.setupButtons()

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



    @OptIn(DelicateCoroutinesApi::class)
    fun gamePage(manager: Manager, difficulty: SudokuGenerator.Difficulty){
        general(manager)

        // setup Game
        GlobalScope.launch{
            sudoku.setupGame(difficulty)
        }
    }

    @OptIn(DelicateCoroutinesApi::class)
    fun gamePageContinue(manager: Manager){
        general(manager)

        // continue Game
        GlobalScope.launch{
            sudoku.continueGame()
        }
    }

    fun loadAd() {
        val adRequest = AdRequest.Builder().build()
        adView.loadAd(adRequest)
    }
}
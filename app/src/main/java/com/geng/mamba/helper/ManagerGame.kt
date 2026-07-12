package com.geng.mamba.helper

import android.app.Activity
import android.os.Looper
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.widget.TextViewCompat
import com.geng.mamba.R
import com.geng.mamba.game.Gameplay
import com.geng.mamba.game.StageConfig
import com.geng.mamba.game.Mamba
import com.geng.mamba.game.Spider
import com.geng.mamba.game.wordart
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.*
import com.geng.mamba.isAdfree
import kotlin.math.roundToInt


class ManagerGame(private val activity: Activity) {
    lateinit var adView: AdView
    private var adJob: Job? = null
    private val adInterval: Long = 60000
    private var isActiveAdd: Boolean = true
    private var startupThread: Thread? = null
    private val initializationTimeoutMillis = 2_000L
    private val initializationPollMillis = 10L

    private lateinit var mamba: Mamba
    private lateinit var spider: Spider
    private lateinit var gp: Gameplay
    @Volatile
    private var timerPausedForBackground: Boolean = false

    private var stringSTART:String = activity.getString(R.string.wordart_start)
    private var stringIN:String = activity.getString(R.string.wordart_in)
    private var stringCONTINUE:String = activity.getString(R.string.wordart_continue)


    /**
     * Initialisiert die Spielseite, Back-Handling und optionale Bannerwerbung.
     */
    fun general(manager: Manager) {
        // init Language
        ConfigMainHelper().readLanguage(activity)?.let { LanguageHelper().changeLanguage(it) }

        // game page
        activity.setContentView(R.layout.game_page)
        MambaStyle.applyToTree(activity.window.decorView)
        configureResponsiveGameChrome()

        // listener back button
        val btn_back: ImageButton = activity.findViewById(R.id.btn_back)
        btn_back.setOnClickListener {
            cancelStartupThread()
            stopAds()
            if (this::gp.isInitialized) {
                gp.stop()
                Continue().onBackPressed(activity, gp)
            }
            manager.clearActiveGame(this@ManagerGame)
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

    private fun configureResponsiveGameChrome() {
        val scale = MambaStyle.screenScale(activity)
        val statsPanel: LinearLayout = activity.findViewById(R.id.stats_panel)
        statsPanel.layoutParams = statsPanel.layoutParams.apply {
            height = MambaStyle.dp(activity, 76f, scale)
                .coerceAtLeast(MambaStyle.dp(activity, 64f, 1f))
        }

        val minTextSizeSp = MambaStyle.sp(9f, scale).roundToInt().coerceAtLeast(8)
        val maxTextSizeSp = MambaStyle.sp(16f, scale).roundToInt().coerceAtLeast(minTextSizeSp + 1)
        val horizontalPadding = MambaStyle.dp(activity, 6f, scale)
        val statMargin = MambaStyle.dp(activity, 3f, scale).coerceAtLeast(2)
        listOf(
            R.id.text_occupied_area_percentage,
            R.id.text_goal,
            R.id.text_stage,
            R.id.text_points,
            R.id.text_lives,
            R.id.text_duration,
        ).forEach { id ->
            val textView: TextView = activity.findViewById(id)
            TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                textView,
                minTextSizeSp,
                maxTextSizeSp,
                1,
                TypedValue.COMPLEX_UNIT_SP
            )
            textView.setPadding(horizontalPadding, 0, horizontalPadding, 0)
            val params = textView.layoutParams as? ViewGroup.MarginLayoutParams
            if (params != null) {
                params.setMargins(statMargin, statMargin, statMargin, statMargin)
                textView.layoutParams = params
            }
        }
    }

    /**
     * Wartet, bis Masterdata die Spielfeldmasse aus dem Layout ermittelt hat.
     */
    fun waitGameAreaInitialized(): Boolean {
        return waitUntilInitialized {
            Masterdata.gamerAreaInitialized
        }
    }

    /**
     * Wartet, bis Mamba und Spinne ihre Views vollstaendig initialisiert haben.
     */
    fun waitBothReady(): Boolean {
        return waitUntilInitialized {
            this::mamba.isInitialized && mamba.initialized
        } && waitUntilInitialized {
            this::spider.isInitialized && spider.isSpiderInitialized
        }
    }

    /**
     * Wartet begrenzt auf Initialisierung und blockiert dabei niemals den Main Thread.
     */
    private fun waitUntilInitialized(condition: () -> Boolean): Boolean {
        if (condition()) {
            return true
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return false
        }

        val deadline = System.currentTimeMillis() + initializationTimeoutMillis
        while (!condition() && System.currentTimeMillis() < deadline && !Thread.currentThread().isInterrupted) {
            try {
                Thread.sleep(initializationPollMillis)
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                return false
            }
        }
        return condition()
    }

    /**
     * Erstellt einen neuen Spielzustand, initialisiert Figuren und startet den Countdown.
     */
    fun gamePageCreated(){
        cancelStartupThread()
        val stages = StageConfig().getStages()

        Masterdata.reset(activity)
        Masterdata.playfieldType = ConfigMainHelper().readPlayfieldType(activity)
        Masterdata.initializeLives(activity, ConfigMainHelper().extraLivesForDifficulty(ConfigMainHelper().readDifficulty(activity)))
        mamba = Mamba(activity, stages[0])
        spider = Spider(activity, stages[0], mamba)
        gp = Gameplay(activity, mamba, spider, stages)
        Continue().allowSavingOnBack()

        // setup Game
        activity.runOnUiThread(kotlinx.coroutines.Runnable {
            Masterdata.setGameArea(activity)
        })
        if (!waitGameAreaInitialized()) {
            gp.stop()
            return
        }

        // init both mamba and spider
        mamba.initMamba()
        spider.initSpider()

        // callbacks
        mamba.callback = gp.movementCallback
        spider.callback = gp.movementCallback
        spider.pauseGameCallback = { gp.pauseGame() }
        spider.linkedMambaPauseCallback = { isPaused ->
            if (isPaused) {
                mamba.pauseForSpider()
            } else {
                mamba.resumeAfterSpiderPause()
                resumeTimerAfterBackgroundPause()
            }
        }

        if (!waitBothReady()) {
            gp.stop()
            return
        }

        startupThread = Thread {
            wordart(
                activity,
                arrayOf(
                    stringSTART,
                    stringIN,
                ),
                600,
                200,
                R.color.mamba_green_dark,
            ) { gp.active }
            if (!gp.active || Thread.currentThread().isInterrupted) {
                return@Thread
            }
            wordart(activity, arrayOf("3", "2", "1"), 300, 50, R.color.mamba_green_dark) { gp.active }
            if (!gp.active || Thread.currentThread().isInterrupted) {
                return@Thread
            }
            Masterdata.startStageTimer()
            gp.startStageSystems()
            Thread { if (gp.active) mamba.walk() }.start()
            Thread { if (gp.active) spider.walk() }.start()
        }.also { it.start() }


    }

    /**
     * Oeffnet die Spielseite fuer ein neues Spiel.
     */
    fun gamePage(manager: Manager){
        general(manager)

        val btn_back: ImageButton = activity.findViewById(R.id.btn_back)
        btn_back.post {
            gamePageCreated()
        }
    }

    /**
     * Oeffnet die Spielseite und stellt einen gespeicherten Continue-Spielstand wieder her.
     */
    fun gamePageContinue(manager: Manager){
        cancelStartupThread()
        general(manager)

        // continue Game
        val btn_back: ImageButton = activity.findViewById(R.id.btn_back)
        btn_back.post {
            val state = Continue().readState(activity)
            if (state == null) {
                Continue().clear(activity)
                stopAds()
                manager.mainPage()
                return@post
            }
            val stageConfig = StageConfig()
            val stages = stageConfig.getStages()
            val validatedState = Continue().readValidState(activity)
            if (validatedState == null) {
                Continue().clear(activity)
                stopAds()
                manager.mainPage()
                return@post
            }
            val currentStage = stageConfig.ensureStage(stages, validatedState.stageIndex)

            Masterdata.reset(activity)
            Masterdata.playfieldType = validatedState.playfieldType
            mamba = Mamba(activity, currentStage)
            spider = Spider(activity, currentStage, mamba)
            gp = Gameplay(activity, mamba, spider, stages)
            gp.currentStageIndex = validatedState.stageIndex
            Continue().allowSavingOnBack()

            activity.runOnUiThread(kotlinx.coroutines.Runnable {
                Masterdata.setGameArea(activity)
            })
            if (!waitGameAreaInitialized()) {
                gp.stop()
                stopAds()
                manager.mainPage()
                return@post
            }

            mamba.initMamba()
            spider.initSpider()

            mamba.callback = gp.movementCallback
            spider.callback = gp.movementCallback
            spider.pauseGameCallback = { gp.pauseGame() }
            spider.linkedMambaPauseCallback = { isPaused ->
                if (isPaused) {
                    mamba.pauseForSpider()
                } else {
                    mamba.resumeAfterSpiderPause()
                    resumeTimerAfterBackgroundPause()
                }
            }

            if (!waitBothReady()) {
                gp.stop()
                stopAds()
                manager.mainPage()
                return@post
            }

            Continue().applyState(activity, spider, validatedState)
            mamba.setPosition(Masterdata.mambaPosition)
            spider.setPosition(Masterdata.spiderPosition)
            spider.ensureSafeDistanceFromMamba()

            startupThread = Thread {
                wordart(
                    activity,
                    arrayOf(stringCONTINUE,stringIN,),
                    600,
                    200,
                    R.color.mamba_green_dark,
                ) { gp.active }
                if (!gp.active || Thread.currentThread().isInterrupted) {
                    return@Thread
                }
                wordart(activity, arrayOf("3", "2", "1"), 300, 50, R.color.mamba_green_dark) { gp.active }
                if (!gp.active || Thread.currentThread().isInterrupted) {
                return@Thread
            }
            Masterdata.startStageTimer(validatedState.stageElapsedDurationMillis)
            gp.startStageSystems()
            Thread { if (gp.active) mamba.walk() }.start()
            Thread { if (gp.active) spider.walk() }.start()
        }.also { it.start() }
        }
    }

    fun isGameActive(): Boolean {
        return this::gp.isInitialized && gp.active
    }

    /**
     * Pausiert das Spiel nur im Arbeitsspeicher, wie beim Doppeltipp auf die Spinne.
     */
    fun pauseForBackground() {
        if (!isGameActive()) {
            return
        }
        pauseTimerForBackground()
        if (!this::spider.isInitialized) {
            return
        }
        spider.pauseLikeDoubleTap()
    }

    private fun pauseTimerForBackground() {
        if (!this::gp.isInitialized || !gp.active || gp.paused || timerPausedForBackground) {
            return
        }
        Masterdata.pauseGameTimer(activity)
        timerPausedForBackground = true
    }

    private fun resumeTimerAfterBackgroundPause() {
        if (!timerPausedForBackground) {
            return
        }
        Masterdata.resumeGameTimer(activity)
        timerPausedForBackground = false
    }

    /**
     * Laedt die Bannerwerbung der Spielseite erneut, falls sie aktiv ist.
     */
    fun loadAd() {
        if (!isActiveAdd || !this::adView.isInitialized) {
            return
        }
        val adRequest = AdRequest.Builder().build()
        adView.loadAd(adRequest)
    }

    /**
     * Unterbricht einen laufenden Start-Countdown-Thread.
     */
    private fun cancelStartupThread() {
        startupThread?.interrupt()
        startupThread = null
    }

    /**
     * Stoppt Banner-Aktualisierungen und gibt den Coroutine-Job frei.
     */
    private fun stopAds() {
        isActiveAdd = false
        adJob?.cancel()
        adJob = null
    }
}

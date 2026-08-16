package com.geng.mamba.helper

import android.app.Activity
import android.os.Looper
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.widget.TextViewCompat
import com.geng.mamba.MainActivity
import com.geng.mamba.R
import com.geng.mamba.game.Gameplay
import com.geng.mamba.game.StageConfig
import com.geng.mamba.game.PlayfieldType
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
    private var systemBackCallback: OnBackPressedCallback? = null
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
        ConfigMainHelper().readLanguage(activity)?.let { LanguageHelper().changeLanguage(it, activity) }

        // game page
        (activity as? MainActivity)?.enterGameImmersiveMode()
        activity.setContentView(R.layout.game_page)
        MambaStyle.applyToTree(activity.window.decorView)
        configureResponsiveGameChrome()

        // Both back buttons leave and save the running game in exactly the same way.
        fun leaveGame() {
            systemBackCallback?.remove()
            systemBackCallback = null
            cancelStartupThread()
            stopAds()
            if (this::gp.isInitialized) {
                gp.stop()
                Continue().onBackPressed(activity, gp)
            }
            manager.clearActiveGame(this@ManagerGame)
            manager.mainPage()
        }
        val btn_back: ImageButton = activity.findViewById(R.id.btn_back)
        btn_back.setOnClickListener { leaveGame() }
        val btnPause: ImageButton = activity.findViewById(R.id.btn_pause)
        btnPause.setOnClickListener {
            if (this::gp.isInitialized) {
                gp.pauseGame()
            }
        }
        (activity as? AppCompatActivity)?.let { appCompatActivity ->
            systemBackCallback?.remove()
            systemBackCallback = object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    leaveGame()
                }
            }
            appCompatActivity.onBackPressedDispatcher.addCallback(
                appCompatActivity,
                systemBackCallback!!
            )
        }


        // Reserve the fixed FULL_BANNER height before the playfield is measured.
        adView = activity.findViewById(R.id.addGamePageView)
        adView.visibility = if (isAdfree) View.GONE else View.VISIBLE
        if (!isAdfree){
            MobileAds.initialize(activity)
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
        val statsPanel: ConstraintLayout = activity.findViewById(R.id.stats_panel)
        val headerHeight = MambaStyle.dp(activity, 88f, scale)
            .coerceAtLeast(MambaStyle.dp(activity, 76f, 1f))
        val statMargin = MambaStyle.dp(activity, 2f, scale).coerceAtLeast(1)
        val chipHeight = ((headerHeight - statMargin * 8) / 3)
            .coerceAtLeast(MambaStyle.dp(activity, 20f, 1f))
        statsPanel.layoutParams = statsPanel.layoutParams.apply {
            height = headerHeight
        }

        val minTextSizeSp = MambaStyle.sp(8f, scale).roundToInt().coerceAtLeast(7)
        val maxTextSizeSp = MambaStyle.sp(15f, scale).roundToInt().coerceAtLeast(minTextSizeSp + 1)
        val horizontalPadding = MambaStyle.dp(activity, 4f, scale).coerceAtLeast(3)
        listOf(
            R.id.text_occupied_area_percentage,
            R.id.text_goal,
            R.id.text_stage,
            R.id.text_points,
            R.id.text_lives,
            R.id.text_duration,
            R.id.text_mission,
        ).forEach { id ->
            val textView: TextView = activity.findViewById(id)
            val maxSize = if (id == R.id.text_mission) {
                MambaStyle.sp(13f, scale).roundToInt().coerceAtLeast(minTextSizeSp + 1)
            } else {
                maxTextSizeSp
            }
            TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                textView,
                minTextSizeSp,
                maxSize,
                1,
                TypedValue.COMPLEX_UNIT_SP
            )
            textView.setPadding(horizontalPadding, 0, horizontalPadding, 0)
            val params = textView.layoutParams as? ViewGroup.MarginLayoutParams
            if (params != null) {
                params.height = chipHeight
                params.setMargins(statMargin, statMargin, statMargin, statMargin)
                textView.layoutParams = params
            }
        }
        val pauseButton: ImageButton = activity.findViewById(R.id.btn_pause)
        val pauseVerticalPadding = MambaStyle.dp(activity, 3f, scale).coerceAtLeast(2)
        pauseButton.setPadding(horizontalPadding, pauseVerticalPadding, horizontalPadding, pauseVerticalPadding)
        (pauseButton.layoutParams as? ViewGroup.MarginLayoutParams)?.let { params ->
            params.height = chipHeight
            params.setMargins(statMargin, statMargin, statMargin, statMargin)
            pauseButton.layoutParams = params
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
        val configuredPlayfieldType = ConfigMainHelper().readPlayfieldType(activity)
        Masterdata.playfieldType = if (configuredPlayfieldType == PlayfieldType.MIXED) {
            PlayfieldType.randomConcrete()
        } else {
            configuredPlayfieldType
        }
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
     * Pausiert das Spiel und speichert einen Continue-Zustand fuer Activity-Neustarts.
     */
    fun pauseForBackground() {
        if (!isGameActive()) {
            return
        }
        pauseTimerForBackground()
        gp.clearEffectsForBackground()
        if (!this::spider.isInitialized || !this::mamba.isInitialized) {
            return
        }
        spider.pauseLikeDoubleTap()
        Continue().saveRunningGame(activity, gp)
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

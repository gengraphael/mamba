package com.geng.mamba.helper

import android.app.Activity
import android.util.Log
import com.geng.mamba.MainActivity
import com.geng.mamba.R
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
    private var activeGameManager: ManagerGame? = null

    private var tagGameoverAd: String = "ca-app-pub-5813141346456864/6063738010" //real
    //private var tagGameoverAd: String = "ca-app-pub-5813141346456864/8923026687" //fake
    private var interstitialGameoverAd: InterstitialAd? = null

    /**
     * Oeffnet die Hauptseite, startet Bannerwerbung und zeigt optional eine Gameover-Werbung.
     */
    fun mainPage(){
        (activity as? MainActivity)?.exitGameImmersiveMode()
        if (activeGameManager?.isGameActive() != true) {
            activeGameManager = null
        }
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

    /**
     * Zeigt eine geladene Gameover-Interstitial-Werbung oder laedt sie neu.
     */
    private fun showGameoverAd() {
        if (interstitialGameoverAd != null) {
            interstitialGameoverAd?.fullScreenContentCallback =
                object : FullScreenContentCallback() {
                    /**
                     * Raeumt die Interstitial-Referenz nach dem Schliessen auf.
                     */
                    override fun onAdDismissedFullScreenContent() {
                        Log.d(tagGameoverAd, "Ad was dismissed.")
                        interstitialGameoverAd = null
                    }
                    /**
                     * Raeumt die Interstitial-Referenz auf, wenn die Anzeige fehlschlaegt.
                     */
                    override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                        Log.d(tagGameoverAd, "Ad failed to show.")
                        interstitialGameoverAd = null
                    }
                    /**
                     * Protokolliert, dass die Interstitial-Werbung angezeigt wurde.
                     */
                    override fun onAdShowedFullScreenContent() {
                        Log.d(tagGameoverAd, "Ad showed fullscreen content.")
                    }
                    /**
                     * Protokolliert eine Anzeigen-Impression.
                     */
                    override fun onAdImpression() {
                        Log.d(tagGameoverAd, "Ad recorded an impression.")
                    }
                    /**
                     * Protokolliert einen Anzeigen-Klick.
                     */
                    override fun onAdClicked() {
                        Log.d(tagGameoverAd, "Ad was clicked.")
                    }
                }
            interstitialGameoverAd?.show(activity)
        } else{
            loadGameoverAd()
        }
    }

    /**
     * Laedt eine Interstitial-Werbung fuer den naechsten Gameover-Uebergang.
     */
    private fun loadGameoverAd() {
        if (interstitialGameoverAd != null) {
            return
        }

        InterstitialAd.load(
            activity,
            tagGameoverAd,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                /**
                 * Speichert die geladene Interstitial-Werbung.
                 */
                override fun onAdLoaded(ad: InterstitialAd) {
                    println("gameover ad loaded")
                    interstitialGameoverAd = ad
                }

                /**
                 * Verwirft die Interstitial-Referenz bei Ladefehlern.
                 */
                override fun onAdFailedToLoad(adError: LoadAdError) {
                    println(tagGameoverAd + adError.message)
                    interstitialGameoverAd = null
                }
            },
        )
    }


    /**
     * Navigiert zur Einstellungsseite und stoppt Banner-Aktualisierungen.
     */
    fun settingsPage(){
        ManagerSettings(activity).settingsPage(this)
        isActiveAdd = false
    }

    /**
     * Navigiert zu einem neuen Spiel und stoppt Banner-Aktualisierungen.
     */
    fun gamePage() {
        activeGameManager = ManagerGame(activity).also { it.gamePage(this) }
        isActiveAdd = false
    }

    /**
     * Navigiert zu einem fortgesetzten Spiel und stoppt Banner-Aktualisierungen.
     */
    fun gamePageContinue() {
        activeGameManager = ManagerGame(activity).also { it.gamePageContinue(this) }
        isActiveAdd = false
    }

    /**
     * Friert ein laufendes Spiel ein, wenn die Activity in den Hintergrund geht.
     */
    fun pauseActiveGameForBackground() {
        val gameManager = activeGameManager
        if (gameManager?.isGameActive() == true) {
            gameManager.pauseForBackground()
        } else {
            activeGameManager = null
        }
    }

    fun clearActiveGame(gameManager: ManagerGame) {
        if (activeGameManager === gameManager) {
            activeGameManager = null
        }
    }

    /**
     * Navigiert zur Anleitung und stoppt Banner-Aktualisierungen.
     */
    fun howtoPage() {
        ManagerHowto(activity).howtoPage(this)
        isActiveAdd = false
    }

    /**
     * Navigiert zur Highscore-Seite und stoppt Banner-Aktualisierungen.
     */
    fun highscorePage() {
        ManagerHighscore(activity).highscorePage(this)
        isActiveAdd = false
    }

    /**
     * Laedt die Bannerwerbung der Hauptseite erneut.
     */
    private fun loadAd() {
        val adRequest = AdRequest.Builder().build()
        adView.loadAd(adRequest)
    }
}

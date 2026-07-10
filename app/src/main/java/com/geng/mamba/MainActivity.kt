package com.geng.mamba

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.geng.mamba.helper.ConfigMainHelper
import com.geng.mamba.helper.LanguageHelper
import com.geng.mamba.helper.Manager
import com.geng.mamba.helper.Masterdata
import kotlinx.coroutines.DelicateCoroutinesApi

var isAdfree: Boolean = false

class MainActivity : AppCompatActivity() {

    val manager: Manager = Manager(this)

    /**
     * Initialisiert App-Kontext, Sprache, Schwierigkeit und die Hauptseite.
     */
    @OptIn(DelicateCoroutinesApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        ConfigMainHelper().readLanguage(this)?.let { LanguageHelper().changeLanguage(it) }
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

        enterFullscreen()

        (SystemApplication.instance as SystemApplication).context = this
        (SystemApplication.instance as SystemApplication).density = resources.displayMetrics.density

        val difficulty = ConfigMainHelper().readDifficulty(this)
        Masterdata.occupiedAreaGoal = ConfigMainHelper().occupiedAreaGoalForDifficulty(difficulty)


        manager.mainPage()

        // https://archive.org/details/mamba_spiel
    }

    /**
     * Pausiert ein laufendes Spiel im RAM, wenn die App z.B. per Home-Button verlassen wird.
     */
    override fun onPause() {
        manager.pauseActiveGameForBackground()
        super.onPause()
    }

    /**
     * Stellt die immersive Anzeige wieder her, wenn Android Systemleisten kurz eingeblendet hat.
     */
    override fun onResume() {
        super.onResume()
        enterFullscreen()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enterFullscreen()
        }
    }

    /**
     * Verbirgt die obere Systemleiste mit Uhr, Akku, Netz und Benachrichtigungen.
     */
    private fun enterFullscreen(){
        supportActionBar?.hide()
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.statusBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

}

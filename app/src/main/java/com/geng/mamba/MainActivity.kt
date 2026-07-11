package com.geng.mamba

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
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

        keepLayoutBelowSystemBars()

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
     * Stellt sicher, dass die Inhalte nicht unter transparente Systemleisten rutschen.
     */
    override fun onResume() {
        super.onResume()
        keepLayoutBelowSystemBars()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            keepLayoutBelowSystemBars()
        }
    }

    /**
     * Laesst Android Platz fuer Status- und Navigationsleiste reservieren, damit Buttons frei bleiben.
     */
    private fun keepLayoutBelowSystemBars(){
        supportActionBar?.hide()
        WindowCompat.setDecorFitsSystemWindows(window, true)
    }

}

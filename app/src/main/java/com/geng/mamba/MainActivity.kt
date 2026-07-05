package com.geng.mamba

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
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
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

        hideStatusBar()

        (SystemApplication.instance as SystemApplication).context = this
        (SystemApplication.instance as SystemApplication).density = resources.displayMetrics.density

        // init Language
        ConfigMainHelper().readLanguage(this)?.let { LanguageHelper().changeLanguage(it) }
        val difficulty = ConfigMainHelper().readDifficulty(this)
        Masterdata.occupiedAreaGoal = ConfigMainHelper().occupiedAreaGoalForDifficulty(difficulty)


        manager.mainPage()

        // https://archive.org/details/mamba_spiel
    }

    /**
     * Verbirgt die ActionBar fuer eine vollflaechigere Spieloberflaeche.
     */
    private fun hideStatusBar(){
        supportActionBar?.hide()
    }

}

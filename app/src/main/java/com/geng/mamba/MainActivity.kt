package com.geng.mamba

import android.content.Context
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.geng.mamba.helper.ConfigMainHelper
import com.geng.mamba.helper.LanguageHelper
import com.geng.mamba.helper.Manager
import com.geng.mamba.helper.Masterdata
import com.geng.mamba.helper.contextWithLanguage
import kotlinx.coroutines.DelicateCoroutinesApi

var isAdfree: Boolean = false

class MainActivity : AppCompatActivity() {

    val manager: Manager = Manager(this)

    private var gameImmersiveMode: Boolean = false

    /**
     * Initialisiert App-Kontext, Sprache, Schwierigkeit und die Hauptseite.
     */
    override fun attachBaseContext(newBase: Context) {
        val language = ConfigMainHelper().readLanguage(newBase) ?: "undefined"
        super.attachBaseContext(contextWithLanguage(newBase, language))
    }

    @OptIn(DelicateCoroutinesApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        LanguageHelper().changeLanguage(ConfigMainHelper().initializeLanguage(this), this)
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

        applySystemBarMode()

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
        applySystemBarMode()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applySystemBarMode()
        }
    }

    fun enterGameImmersiveMode() {
        gameImmersiveMode = true
        applySystemBarMode()
    }

    fun exitGameImmersiveMode() {
        gameImmersiveMode = false
        applySystemBarMode()
    }

    private fun applySystemBarMode() {
        supportActionBar?.hide()
        WindowCompat.setDecorFitsSystemWindows(window, true)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (gameImmersiveMode) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.navigationBars())
        } else {
            controller.show(WindowInsetsCompat.Type.navigationBars())
        }
    }

}

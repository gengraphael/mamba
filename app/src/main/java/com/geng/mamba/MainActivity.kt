package com.geng.mamba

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

    @OptIn(DelicateCoroutinesApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        hideStatusBar()

        (SystemApplication.instance as SystemApplication).context = this
        (SystemApplication.instance as SystemApplication).density = resources.displayMetrics.density

        // init Language
        ConfigMainHelper().readLanguage(this)?.let { LanguageHelper().changeLanguage(it) }
        val difficulty = ConfigMainHelper().readDifficulty(this)
        Masterdata.occupiedAreaGoal = ConfigMainHelper().occupiedAreaGoalForDifficulty(difficulty)


        manager.mainPage()
        showHowtoOnFirstLaunch()

        // https://archive.org/details/mamba_spiel
    }

    private fun hideStatusBar(){
        supportActionBar?.hide()
    }

    private fun showHowtoOnFirstLaunch() {
        val preferences = getSharedPreferences("mamba_prefs", MODE_PRIVATE)
        val hasShownHowto = preferences.getBoolean("has_shown_howto", false)
        if (!hasShownHowto) {
            preferences.edit().putBoolean("has_shown_howto", true).apply()
            manager.howtoPage()
        }
    }

}

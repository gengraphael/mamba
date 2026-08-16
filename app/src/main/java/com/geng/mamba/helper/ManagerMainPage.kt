package com.geng.mamba.helper

import android.app.Activity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Space
import com.geng.mamba.R
import com.geng.mamba.SystemApplication
import kotlin.math.roundToInt

class ManagerMainPage(private val activity: Activity){

    /**
     * Baut die Hauptseite auf und verdrahtet Navigation, Continue-Button und responsive Textgroessen.
     */
    fun mainPage(manager: Manager){
        ConfigMainHelper().readLanguage(activity)?.let { LanguageHelper().changeLanguage(it, activity) }

        activity.setContentView(R.layout.main_page)

        val btnSettings: Button = activity.findViewById(R.id.btn_settings)
        btnSettings.setOnClickListener {
            manager.settingsPage()
        }

        val btnHighscore: Button = activity.findViewById(R.id.btn_highscore)
        btnHighscore.setOnClickListener {
            manager.highscorePage()
        }

        val btnNewGame: Button = activity.findViewById((R.id.btn_new_game))
        btnNewGame.setOnClickListener{
            Continue().onNewGameStart(activity)
            manager.gamePage()
        }

        val btnContinueGame: Button = activity.findViewById((R.id.btn_continue))
        btnContinueGame.setOnClickListener{
            manager.gamePageContinue()
        }
        val continueGame = Continue().hasValidContinue(activity)
        if(!continueGame){
            val layout: LinearLayout = activity.findViewById(R.id.button_container)
            val spacer: Space = activity.findViewById(R.id.spacer_continue)
            layout.removeView(spacer)
            layout.removeView(btnContinueGame)
        }

        val btnHowto: Button = activity.findViewById((R.id.btn_howto))
        btnHowto.setOnClickListener{
            manager.howtoPage()
        }

        MambaStyle.applyToTree(activity.window.decorView)
        configureResponsiveMenu(listOf(btnNewGame, btnContinueGame, btnSettings, btnHighscore, btnHowto))
    }

    private fun configureResponsiveMenu(buttons: List<Button>) {
        val metrics = activity.resources.displayMetrics
        val scale = MambaStyle.screenScale(activity)
        val menuScroll: ScrollView = activity.findViewById(R.id.main_menu_scroll)
        val buttonContainer: LinearLayout = activity.findViewById(R.id.button_container)

        val menuParams = menuScroll.layoutParams
        menuParams.width = (metrics.widthPixels * 0.8f).roundToInt()
        menuScroll.layoutParams = menuParams

        val language = ConfigMainHelper().readLanguage(activity)
        val localOfLanguage = language?.let { languageToLocale(it) }
        val baseTextSize = (SystemApplication.instance as SystemApplication).textsizes
            .getOrDefault(localOfLanguage + "_" + "mainpage", 37f)
        val textSize = MambaStyle.sp(baseTextSize, scale).coerceIn(20f, 60f)
        val buttonHeight = MambaStyle.dp(activity, 54f, scale).coerceAtLeast(MambaStyle.dp(activity, 44f, 1f))
        val horizontalPadding = MambaStyle.dp(activity, 12f, scale)
        val verticalPadding = MambaStyle.dp(activity, 4f, scale)
        val gapHeight = MambaStyle.dp(activity, 10f, scale).coerceAtLeast(MambaStyle.dp(activity, 6f, 1f))
        val panelPadding = MambaStyle.dp(activity, 8f, scale).coerceAtLeast(MambaStyle.dp(activity, 6f, 1f))

        menuScroll.setPadding(panelPadding, 0, panelPadding, 0)
        buttonContainer.setPadding(0, panelPadding, 0, panelPadding)
        buttons.forEach { button ->
            val params = button.layoutParams
            params.height = buttonHeight
            button.layoutParams = params
            MambaStyle.applyTextSize(button, textSize)
            button.setPadding(horizontalPadding, verticalPadding, horizontalPadding, verticalPadding)
        }

        for (index in 0 until buttonContainer.childCount) {
            val child = buttonContainer.getChildAt(index)
            if (child is Space) {
                val params = child.layoutParams as ViewGroup.LayoutParams
                params.height = gapHeight
                child.layoutParams = params
            }
        }
    }

}

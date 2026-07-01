package com.geng.mamba.helper

import android.app.Activity
import android.graphics.Typeface
import android.view.Gravity
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.geng.mamba.R
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ManagerHighscore(private val activity: Activity) {
    private val config = ConfigMainHelper()
    private lateinit var listContainer: LinearLayout
    private lateinit var tabButtons: Map<String, Button>

    /**
     * Baut die Highscore-Seite mit einem Tab je Schwierigkeitslevel auf.
     */
    fun highscorePage(manager: Manager) {
        config.readLanguage(activity)?.let { LanguageHelper().changeLanguage(it) }

        activity.setContentView(R.layout.highscore_page)
        MambaStyle.applyToTree(activity.window.decorView)

        activity.findViewById<ImageButton>(R.id.btn_back).setOnClickListener {
            manager.mainPage()
        }

        listContainer = activity.findViewById(R.id.highscore_list_container)
        tabButtons = mapOf(
            "easy" to activity.findViewById(R.id.highscore_tab_easy),
            "medium" to activity.findViewById(R.id.highscore_tab_medium),
            "hard" to activity.findViewById(R.id.highscore_tab_difficult)
        )
        tabButtons.forEach { (difficulty, button) ->
            button.setOnClickListener { selectTab(difficulty) }
        }

        selectTab(config.normalizeDifficulty(config.readDifficulty(activity)))
    }

    private fun selectTab(difficulty: String) {
        val selectedDifficulty = config.normalizeDifficulty(difficulty)
        tabButtons.forEach { (tabDifficulty, button) ->
            val selected = tabDifficulty == selectedDifficulty
            button.alpha = if (selected) 1f else 0.58f
            button.scaleX = if (selected) 1f else 0.96f
            button.scaleY = if (selected) 1f else 0.96f
            button.isSelected = selected
        }
        renderScores(selectedDifficulty)
    }

    private fun renderScores(difficulty: String) {
        listContainer.removeAllViews()
        addHeader()

        val highscores = config.readHighscores(activity)
            .filter { config.normalizeDifficulty(it.difficulty) == difficulty }
            .sortedWith(
                compareByDescending<HighscoreEntry> { it.points }
                    .thenByDescending { it.timestamp }
            )
        if (highscores.isEmpty()) {
            listContainer.addView(TextView(activity).apply {
                text = activity.getString(R.string.text_highscore_empty)
                gravity = Gravity.CENTER
                setTextColor(ContextCompat.getColor(activity, R.color.mamba_ink))
                textSize = 18f
                setPadding(0, MambaStyle.dp(activity, 24f), 0, MambaStyle.dp(activity, 24f))
                MambaStyle.applyToView(this)
            })
            return
        }

        val dateFormat = SimpleDateFormat("dd.MM.yy HH:mm", Locale.getDefault())
        val pointsFormat = NumberFormat.getIntegerInstance(Locale.getDefault())
        highscores.forEachIndexed { index, entry ->
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = ContextCompat.getDrawable(activity, R.drawable.mamba_stat_chip)
                setPadding(
                    MambaStyle.dp(activity, 8f),
                    MambaStyle.dp(activity, 5f),
                    MambaStyle.dp(activity, 8f),
                    MambaStyle.dp(activity, 5f)
                )
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = MambaStyle.dp(activity, 4f)
                }
            }
            row.addView(scoreCell("${index + 1}.", 0.28f, Gravity.CENTER))
            row.addView(scoreCell(pointsFormat.format(entry.points), 0.72f, Gravity.CENTER))
            row.addView(scoreCell(dateFormat.format(Date(entry.timestamp)), 1.25f, Gravity.END))
            listContainer.addView(row)
        }
    }

    private fun addHeader() {
        val header = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, MambaStyle.dp(activity, 5f))
        }
        header.addView(scoreCell(activity.getString(R.string.text_highscore_rank_header), 0.28f, Gravity.CENTER, true))
        header.addView(scoreCell(activity.getString(R.string.text_highscore_points_header), 0.72f, Gravity.CENTER, true))
        header.addView(scoreCell(activity.getString(R.string.text_highscore_datetime), 1.25f, Gravity.END, true))
        listContainer.addView(header)
    }

    private fun scoreCell(
        value: String,
        weight: Float,
        gravity: Int,
        bold: Boolean = false
    ): TextView {
        return TextView(activity).apply {
            text = value
            this.gravity = gravity
            setTextColor(ContextCompat.getColor(activity, R.color.mamba_ink))
            textSize = 16f
            maxLines = 1
            if (bold) {
                setTypeface(typeface, Typeface.BOLD)
            }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight)
            MambaStyle.applyToView(this)
        }
    }
}

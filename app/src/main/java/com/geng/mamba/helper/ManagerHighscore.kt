package com.geng.mamba.helper

import android.app.Activity
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.geng.mamba.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ManagerHighscore(private val activity: Activity) {

    /**
     * Baut die Highscore-Seite auf und rendert gespeicherte Eintraege sortiert nach Punkten.
     */
    fun highscorePage(manager: Manager) {
        ConfigMainHelper().readLanguage(activity)?.let { LanguageHelper().changeLanguage(it) }

        activity.setContentView(R.layout.highscore_page)
        DoodleStyle.applyToTree(activity.window.decorView)

        val btnBack: ImageButton = activity.findViewById(R.id.btn_back)
        btnBack.setOnClickListener {
            manager.mainPage()
        }

        val listContainer: LinearLayout = activity.findViewById(R.id.highscore_list_container)
        val highscores = ConfigMainHelper().readHighscores(activity).sortedWith(
            compareByDescending<HighscoreEntry> { it.points }.thenByDescending { it.timestamp }
        )
        if (highscores.isEmpty()) {
            val emptyView = TextView(activity).apply {
                text = activity.getString(R.string.text_highscore_empty)
                textAlignment = TextView.TEXT_ALIGNMENT_CENTER
                setTextColor(ContextCompat.getColor(activity, R.color.black))
                textSize = 18f
            }
            DoodleStyle.applyToView(emptyView)
            listContainer.addView(emptyView)
            return
        }

        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        highscores.forEachIndexed { index, entry ->
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            val positionView = TextView(activity).apply {
                text = "${index + 1}."
                setTextColor(ContextCompat.getColor(activity, R.color.black))
                textSize = 18f
                setPadding(0, 8, 16, 8)
            }
            val pointsView = TextView(activity).apply {
                text = entry.points.toString()
                setTextColor(ContextCompat.getColor(activity, R.color.black))
                textSize = 18f
                setPadding(0, 8, 16, 8)
            }
            val dateView = TextView(activity).apply {
                text = dateFormat.format(Date(entry.timestamp))
                setTextColor(ContextCompat.getColor(activity, R.color.black))
                textSize = 18f
                setPadding(0, 8, 0, 8)
            }
            DoodleStyle.applyToView(positionView)
            DoodleStyle.applyToView(pointsView)
            DoodleStyle.applyToView(dateView)
            row.addView(positionView)
            row.addView(pointsView)
            row.addView(dateView)
            listContainer.addView(row)
        }
    }
}

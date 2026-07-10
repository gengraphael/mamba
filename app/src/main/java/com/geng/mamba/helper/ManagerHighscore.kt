package com.geng.mamba.helper

import android.app.Activity
import android.graphics.Paint
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.widget.TextViewCompat
import com.geng.mamba.R
import com.geng.mamba.game.PlayfieldType
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ManagerHighscore(private val activity: Activity) {
    private companion object {
        const val MIN_TAB_TEXT_EDGE_PX = 8
    }

    private val config = ConfigMainHelper()
    private lateinit var listContainer: LinearLayout
    private lateinit var tabButtons: Map<String, Button>
    private var selectedDifficulty: String = "medium"
    private var selectedPlayfieldType: PlayfieldType = PlayfieldType.SQUARE

    /**
     * Baut die Highscore-Seite mit einem Tab je Schwierigkeitsstufe auf.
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
        configureUniformDifficultyTabText()

        selectedPlayfieldType = config.readPlayfieldType(activity)
        val playfieldSpinner: Spinner = activity.findViewById(R.id.highscore_playfield_spinner)
        val playfieldAdapter = object : ArrayAdapter<CharSequence>(
            activity,
            R.layout.language_spinner_item,
            PlayfieldType.labels(activity::getText)
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                return stylePlayfieldSpinnerView(super.getView(position, convertView, parent))
            }

            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                return stylePlayfieldSpinnerView(super.getDropDownView(position, convertView, parent))
            }
        }.also { it.setDropDownViewResource(R.layout.language_spinner_item) }
        playfieldSpinner.adapter = playfieldAdapter
        playfieldSpinner.setSelection(PlayfieldType.indexOf(selectedPlayfieldType), false)
        playfieldSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View, position: Int, id: Long) {
                selectedPlayfieldType = PlayfieldType.atIndex(position)
                renderScores(selectedDifficulty, selectedPlayfieldType)
            }

            override fun onNothingSelected(parent: AdapterView<*>) = Unit
        }

        selectTab(config.normalizeDifficulty(config.readDifficulty(activity)))
    }

    private fun configureUniformDifficultyTabText() {
        val buttons = tabButtons.values.toList()
        val tabs: LinearLayout = activity.findViewById(R.id.highscore_tabs)

        buttons.forEach { button ->
            TextViewCompat.setAutoSizeTextTypeWithDefaults(
                button,
                TextViewCompat.AUTO_SIZE_TEXT_TYPE_NONE
            )
            button.setSingleLine(true)
            button.ellipsize = null
        }

        fun applyCommonTextSize() {
            if (buttons.any { it.width <= 0 || it.height <= 0 }) {
                return
            }

            val maximumTextSizeSp = MambaStyle.sp(24f, MambaStyle.screenScale(activity))
            val maximumTextSizePx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                maximumTextSizeSp,
                activity.resources.displayMetrics
            )
            val paint = Paint(buttons.first().paint).apply {
                textSize = maximumTextSizePx
            }
            val widestTextPx = buttons.maxOf { button ->
                paint.measureText(button.text.toString())
            }
            val textHeightPx = paint.fontMetrics.run { descent - ascent }
            val reservedEdgeSpace = MIN_TAB_TEXT_EDGE_PX * 2
            val availableWidthPx = buttons.minOf { button ->
                button.width - button.compoundPaddingLeft - button.compoundPaddingRight - reservedEdgeSpace
            }.coerceAtLeast(1)
            val availableHeightPx = buttons.minOf { button ->
                button.height - button.compoundPaddingTop - button.compoundPaddingBottom - reservedEdgeSpace
            }.coerceAtLeast(1)
            val widthFactor = if (widestTextPx > 0f) availableWidthPx / widestTextPx else 1f
            val heightFactor = if (textHeightPx > 0f) availableHeightPx / textHeightPx else 1f
            val fitFactor = minOf(1f, widthFactor, heightFactor)
            val commonTextSizeSp = (maximumTextSizeSp * fitFactor).coerceAtLeast(1f)

            buttons.forEach { button ->
                MambaStyle.applyTextSize(button, commonTextSizeSp)
            }
        }

        tabs.addOnLayoutChangeListener { _, left, top, right, bottom,
                                         oldLeft, oldTop, oldRight, oldBottom ->
            if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) {
                applyCommonTextSize()
            }
        }
        tabs.post { applyCommonTextSize() }
    }

    private fun stylePlayfieldSpinnerView(view: View): View {
        (view as? TextView)?.let { textView ->
            MambaStyle.applyToView(textView)
            textView.includeFontPadding = true
            MambaStyle.applyTextSize(textView, MambaStyle.sp(18f, MambaStyle.screenScale(activity)))
            textView.gravity = Gravity.CENTER
            textView.maxLines = 1
            val scale = MambaStyle.screenScale(activity)
            val horizontal = MambaStyle.dp(activity, 10f, scale)
            val vertical = MambaStyle.dp(activity, 10f, scale)
            textView.setPadding(horizontal, vertical, horizontal, vertical)
            textView.minHeight = MambaStyle.dp(activity, 58f, scale).coerceAtLeast(MambaStyle.dp(activity, 52f, 1f))
        }
        return view
    }

    private fun selectTab(difficulty: String) {
        selectedDifficulty = config.normalizeDifficulty(difficulty)
        tabButtons.forEach { (tabDifficulty, button) ->
            val selected = tabDifficulty == selectedDifficulty
            button.alpha = if (selected) 1f else 0.58f
            button.scaleX = if (selected) 1f else 0.96f
            button.scaleY = if (selected) 1f else 0.96f
            button.isSelected = selected
        }
        renderScores(selectedDifficulty, selectedPlayfieldType)
    }

    private fun renderScores(difficulty: String, playfieldType: PlayfieldType) {
        listContainer.removeAllViews()
        addHeader()

        val highscores = config.readHighscores(activity)
            .filter {
                config.normalizeDifficulty(it.difficulty) == difficulty &&
                    config.normalizePlayfieldType(it.playfieldType) == playfieldType.storageValue
            }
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

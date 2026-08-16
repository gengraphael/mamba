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
        config.readLanguage(activity)?.let { LanguageHelper().changeLanguage(it, activity) }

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
        val scale = MambaStyle.screenScale(activity)
        val playfieldTextSize = MambaStyle.sp(20f, scale)
        val playfieldAdapter = PlayfieldSpinnerAdapter(
            PlayfieldType.labels(activity::getText),
            playfieldTextSize,
            scale
        ).also { it.setDropDownViewResource(R.layout.language_spinner_item) }
        playfieldSpinner.adapter = playfieldAdapter
        playfieldSpinner.setSelection(PlayfieldType.indexOf(selectedPlayfieldType), false)
        playfieldSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View, position: Int, id: Long) {
                selectedPlayfieldType = PlayfieldType.atIndex(position)
                renderScores(selectedDifficulty, selectedPlayfieldType)
            }

            override fun onNothingSelected(parent: AdapterView<*>) = Unit
        }
        configurePlayfieldSpinner(playfieldSpinner, playfieldAdapter, playfieldTextSize, scale)

        selectTab(config.normalizeDifficulty(config.readDifficulty(activity)))
    }

    private inner class PlayfieldSpinnerAdapter(
        val entries: List<CharSequence>,
        private var itemTextSize: Float,
        private val scale: Float
    ) : ArrayAdapter<CharSequence>(activity, R.layout.language_spinner_item, entries) {
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            return stylePlayfieldSpinnerView(
                super.getView(position, convertView, parent),
                itemTextSize,
                scale,
                isDropDown = false
            )
        }

        override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
            return stylePlayfieldSpinnerView(
                super.getDropDownView(position, convertView, parent),
                itemTextSize,
                scale,
                isDropDown = true
            )
        }

        fun updateTextSize(textSize: Float) {
            if (itemTextSize == textSize) {
                return
            }
            itemTextSize = textSize
            notifyDataSetChanged()
        }
    }

    private fun configurePlayfieldSpinner(
        spinner: Spinner,
        adapter: PlayfieldSpinnerAdapter,
        maximumTextSize: Float,
        scale: Float
    ) {
        val spinnerHeight = MambaStyle.dp(activity, 64f, scale)
            .coerceAtLeast(MambaStyle.dp(activity, 60f, 1f))
        spinner.layoutParams = spinner.layoutParams.apply {
            height = spinnerHeight
        }
        spinner.dropDownVerticalOffset = MambaStyle.dp(activity, 4f, scale)

        fun updateTextSize() {
            if (spinner.width <= 0 || spinner.height <= 0) {
                return
            }
            adapter.updateTextSize(
                fittedSpinnerTextSize(
                    spinner = spinner,
                    entries = adapter.entries,
                    maximumTextSize = maximumTextSize,
                    scale = scale
                )
            )
        }

        spinner.addOnLayoutChangeListener { _, left, top, right, bottom,
                                            oldLeft, oldTop, oldRight, oldBottom ->
            if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) {
                updateTextSize()
            }
        }
        spinner.post { updateTextSize() }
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

    private fun stylePlayfieldSpinnerView(
        view: View,
        textSize: Float,
        scale: Float,
        isDropDown: Boolean
    ): View {
        (view as? TextView)?.let { textView ->
            MambaStyle.applyToView(textView)
            textView.includeFontPadding = true
            MambaStyle.applyTextSize(textView, textSize)
            textView.gravity = Gravity.CENTER
            textView.maxLines = 1
            val horizontal = MambaStyle.dp(activity, if (isDropDown) 10f else 2f, scale)
            val vertical = MambaStyle.dp(activity, if (isDropDown) 10f else 2f, scale)
            textView.setPadding(horizontal, vertical, horizontal, vertical)
            textView.minHeight = if (isDropDown) {
                MambaStyle.dp(activity, 58f, scale).coerceAtLeast(MambaStyle.dp(activity, 52f, 1f))
            } else {
                0
            }
        }
        return view
    }

    private fun fittedSpinnerTextSize(
        spinner: Spinner,
        entries: List<CharSequence>,
        maximumTextSize: Float,
        scale: Float
    ): Float {
        val metrics = activity.resources.displayMetrics
        val itemHorizontalPadding = MambaStyle.dp(activity, 2f, scale) * 2
        val itemVerticalPadding = MambaStyle.dp(activity, 2f, scale) * 2
        val availableWidth = (
            spinner.width -
                spinner.paddingLeft -
                spinner.paddingRight -
                itemHorizontalPadding
            ).coerceAtLeast(1)
        val availableHeight = (
            spinner.height -
                spinner.paddingTop -
                spinner.paddingBottom -
                itemVerticalPadding
            ).coerceAtLeast(1)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("casual", Typeface.BOLD)
            textSize = maximumTextSize * metrics.scaledDensity
        }
        val widestText = entries.maxOfOrNull { paint.measureText(it.toString()) } ?: 0f
        val textHeight = paint.fontMetrics.run { descent - ascent }
        val widthFactor = if (widestText > 0f) availableWidth / widestText else 1f
        val heightFactor = if (textHeight > 0f) availableHeight / textHeight else 1f
        val fitFactor = minOf(1f, widthFactor, heightFactor)

        return (maximumTextSize * fitFactor).coerceAtLeast(1f)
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

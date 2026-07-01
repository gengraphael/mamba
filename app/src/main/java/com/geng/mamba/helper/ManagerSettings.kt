package com.geng.mamba.helper

import android.app.Activity
import android.graphics.Paint
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.ToggleButton
import com.geng.mamba.R
import com.geng.mamba.isAdfree
import kotlin.math.min

class ManagerSettings(private val activity: Activity){

    /**
     * Baut die Einstellungsseite mit Sprache, Schwierigkeit und Werbefrei-Schalter auf.
     */
    fun settingsPage(manager: Manager){
        ConfigMainHelper().readLanguage(activity)?.let { LanguageHelper().changeLanguage(it) }

        activity.setContentView(R.layout.settings_page)
        MambaStyle.applyToTree(activity.window.decorView)

        val btnBack: ImageButton = activity.findViewById(R.id.btn_back)
        btnBack.setOnClickListener {
            manager.mainPage()
        }

        val scale = MambaStyle.screenScale(activity)
        val headingTextSize = MambaStyle.sp(24f, scale)
        val bodyTextSize = MambaStyle.sp(18f, scale)
        val spinnerTextSize = MambaStyle.sp(22f, scale)

        val languageSpinner: Spinner = activity.findViewById(R.id.language_spinner)
        val languageAdapter = responsiveSpinnerAdapter(R.array.languages_array, spinnerTextSize, scale)
        languageSpinner.adapter = languageAdapter
        languageSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View, position: Int, id: Long) {
                val selectedlanguageBySpinner = parent.getItemAtPosition(position).toString()
                ConfigMainHelper().writeLanguage(activity, selectedlanguageBySpinner)
                LanguageHelper().changeLanguage(selectedlanguageBySpinner)
                ConfigMainHelper().readLanguage(activity)?.let { LanguageHelper().changeLanguage(it) }
            }

            override fun onNothingSelected(parent: AdapterView<*>) {
                println("Nichts ausgewaehlt")
            }
        }

        val selectedLanguage = ConfigMainHelper().readLanguage(activity)
        val position = languageAdapter.getPosition(selectedLanguage)
        languageSpinner.setSelection(position)

        val difficultySpinner: Spinner = activity.findViewById(R.id.difficulty_spinner)
        val difficultyAdapter = responsiveSpinnerAdapter(R.array.difficulties_array, spinnerTextSize, scale)
        difficultySpinner.adapter = difficultyAdapter
        difficultySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View, position: Int, id: Long) {
                val selectedDifficulty = parent.getItemAtPosition(position).toString()
                ConfigMainHelper().writeDifficulty(activity, selectedDifficulty)
                Masterdata.occupiedAreaGoal = ConfigMainHelper().occupiedAreaGoalForDifficulty(selectedDifficulty)
            }

            override fun onNothingSelected(parent: AdapterView<*>) {
                println("Nichts ausgewaehlt")
            }
        }

        val selectedDifficulty = ConfigMainHelper().readDifficulty(activity)
        val difficultyPosition = difficultyAdapter.getPosition(selectedDifficulty)
        if (difficultyPosition >= 0) {
            difficultySpinner.setSelection(difficultyPosition)
        }

        val addfreeButton: ToggleButton = activity.findViewById(R.id.btn_addfree)
        addfreeButton.setOnCheckedChangeListener { _, isChecked ->
            isAdfree = isChecked
        }
        addfreeButton.isChecked = isAdfree

        configureResponsiveSettings(
            headingTextSize = headingTextSize,
            bodyTextSize = bodyTextSize,
            controlTextSize = spinnerTextSize,
            scale = scale
        )

        keepSpinnerTextUniformAndFitted(languageSpinner, languageAdapter, spinnerTextSize, scale)
        keepSpinnerTextUniformAndFitted(difficultySpinner, difficultyAdapter, spinnerTextSize, scale)
    }

    private fun responsiveSpinnerAdapter(
        arrayResId: Int,
        textSize: Float,
        scale: Float
    ): ResponsiveSpinnerAdapter {
        val items = activity.resources.getTextArray(arrayResId).toList()
        return ResponsiveSpinnerAdapter(items, textSize, scale).also { adapter ->
            adapter.setDropDownViewResource(R.layout.language_spinner_item)
        }
    }

    private inner class ResponsiveSpinnerAdapter(
        val entries: List<CharSequence>,
        private var itemTextSize: Float,
        private val scale: Float
    ) : ArrayAdapter<CharSequence>(activity, R.layout.language_spinner_item, entries) {

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            return styleSpinnerText(super.getView(position, convertView, parent), itemTextSize, scale)
        }

        override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
            return styleSpinnerText(
                super.getDropDownView(position, convertView, parent),
                itemTextSize,
                scale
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

    private fun styleSpinnerText(view: View, textSize: Float, scale: Float): View {
        (view as? TextView)?.let { textView ->
            MambaStyle.applyToView(textView)
            MambaStyle.applyTextSize(textView, textSize)
            textView.gravity = Gravity.CENTER
            textView.maxLines = 1
            val horizontal = MambaStyle.dp(activity, 8f, scale)
            val vertical = MambaStyle.dp(activity, 6f, scale)
            textView.setPadding(horizontal, vertical, horizontal, vertical)
        }
        return view
    }

    private fun keepSpinnerTextUniformAndFitted(
        spinner: Spinner,
        adapter: ResponsiveSpinnerAdapter,
        maximumTextSize: Float,
        scale: Float
    ) {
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

    private fun fittedSpinnerTextSize(
        spinner: Spinner,
        entries: List<CharSequence>,
        maximumTextSize: Float,
        scale: Float
    ): Float {
        val metrics = activity.resources.displayMetrics
        val itemHorizontalPadding = MambaStyle.dp(activity, 8f, scale) * 2
        val itemVerticalPadding = MambaStyle.dp(activity, 6f, scale) * 2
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
        val fitFactor = min(1f, min(widthFactor, heightFactor))

        return (maximumTextSize * fitFactor).coerceAtLeast(1f)
    }

    private fun configureResponsiveSettings(
        headingTextSize: Float,
        bodyTextSize: Float,
        controlTextSize: Float,
        scale: Float
    ) {
        val metrics = activity.resources.displayMetrics
        val settingsScroll: ScrollView = activity.findViewById(R.id.settings_scroll)
        val settingsContent: LinearLayout = activity.findViewById(R.id.settings_content)
        val panelParams = settingsScroll.layoutParams
        panelParams.width = (metrics.widthPixels * 0.72f).toInt()
        settingsScroll.layoutParams = panelParams

        val panelPadding = MambaStyle.dp(activity, 8f, scale).coerceAtLeast(MambaStyle.dp(activity, 6f, 1f))
        settingsScroll.setPadding(panelPadding, panelPadding, panelPadding, panelPadding)

        val headingMinHeight = MambaStyle.dp(activity, 30f, scale)
        val spinnerHeight = MambaStyle.dp(activity, 50f, scale).coerceAtLeast(MambaStyle.dp(activity, 44f, 1f))
        val toggleHeight = MambaStyle.dp(activity, 42f, scale).coerceAtLeast(MambaStyle.dp(activity, 40f, 1f))
        val smallGap = MambaStyle.dp(activity, 4f, scale)
        val mediumGap = MambaStyle.dp(activity, 12f, scale)
        val largeGap = MambaStyle.dp(activity, 20f, scale)
        val dividerHeight = MambaStyle.dp(activity, 4f, scale).coerceAtLeast(2)

        listOf<TextView>(
            activity.findViewById(R.id.text_language),
            activity.findViewById(R.id.text_difficultie),
            activity.findViewById(R.id.text_addfree)
        ).forEach { textView ->
            textView.minHeight = headingMinHeight
            MambaStyle.applyTextSize(textView, headingTextSize)
        }

        MambaStyle.applyTextSize(activity.findViewById(R.id.text_addfree_sub), bodyTextSize)
        MambaStyle.applyTextSize(activity.findViewById(R.id.btn_addfree), controlTextSize)

        setViewHeight(activity.findViewById(R.id.language_spinner), spinnerHeight)
        setViewHeight(activity.findViewById(R.id.difficulty_spinner), spinnerHeight)
        setViewHeight(activity.findViewById(R.id.btn_addfree), toggleHeight)
        setViewHeight(activity.findViewById(R.id.divider_language), dividerHeight)

        updateTopMargin(activity.findViewById(R.id.language_spinner), smallGap)
        updateTopMargin(activity.findViewById(R.id.text_difficultie), mediumGap)
        updateTopMargin(activity.findViewById(R.id.difficulty_spinner), smallGap)
        updateTopMargin(activity.findViewById(R.id.divider_language), largeGap)
        updateTopMargin(activity.findViewById(R.id.text_addfree), largeGap)
        updateTopMargin(activity.findViewById(R.id.text_addfree_sub), smallGap)
        updateTopMargin(activity.findViewById(R.id.btn_addfree), smallGap)

        settingsContent.requestLayout()
    }

    private fun setViewHeight(view: View, height: Int) {
        val params = view.layoutParams
        params.height = height
        view.layoutParams = params
    }

    private fun updateTopMargin(view: View, marginTop: Int) {
        val params = view.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        params.topMargin = marginTop
        view.layoutParams = params
    }
}

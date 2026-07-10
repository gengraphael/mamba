package com.geng.mamba.helper

import android.app.Activity
import android.graphics.Paint
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.ToggleButton
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.geng.mamba.R
import com.geng.mamba.game.PlayfieldType
import com.geng.mamba.isAdfree
import kotlin.math.min
import kotlin.math.roundToInt

class ManagerSettings(private val activity: Activity){

    /**
     * Baut die Einstellungsseite mit Sprache, Schwierigkeit und Werbefrei-Schalter auf.
     */
    fun settingsPage(manager: Manager){
        ConfigMainHelper().readLanguage(activity)?.let { LanguageHelper().changeLanguage(it) }

        activity.setContentView(R.layout.settings_page)
        MambaStyle.applyToTree(activity.window.decorView)

        val config = ConfigMainHelper()
        val selectedLanguageAtOpen = normalizedLanguageName(
            config.readLanguage(activity) ?: getDefaultLanguage()
        )
        var pendingLanguage = selectedLanguageAtOpen
        var systemBackCallback: OnBackPressedCallback? = null
        fun leaveSettings() {
            systemBackCallback?.remove()
            config.writeLanguage(activity, pendingLanguage)
            if (!LanguageHelper().changeLanguage(pendingLanguage)) {
                manager.mainPage()
            }
        }
        val btnBack: ImageButton = activity.findViewById(R.id.btn_back)
        btnBack.setOnClickListener {
            leaveSettings()
        }
        (activity as? AppCompatActivity)?.let { appCompatActivity ->
            systemBackCallback = object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    leaveSettings()
                }
            }
            appCompatActivity.onBackPressedDispatcher.addCallback(
                appCompatActivity,
                systemBackCallback!!
            )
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
                pendingLanguage = parent.getItemAtPosition(position).toString()
            }

            override fun onNothingSelected(parent: AdapterView<*>) {
                println("Nichts ausgewaehlt")
            }
        }

        val position = languageAdapter.getPosition(selectedLanguageAtOpen)
        if (position >= 0) {
            languageSpinner.setSelection(position)
        }

        val difficultySpinner: Spinner = activity.findViewById(R.id.difficulty_spinner)
        val difficultyAdapter = responsiveSpinnerAdapter(R.array.difficulties_array, spinnerTextSize, scale)
        val difficultyIds = listOf("easy", "medium", "hard")
        difficultySpinner.adapter = difficultyAdapter
        difficultySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View, position: Int, id: Long) {
                val selectedDifficulty = difficultyIds.getOrElse(position) { "medium" }
                ConfigMainHelper().writeDifficulty(activity, selectedDifficulty)
                Masterdata.occupiedAreaGoal = ConfigMainHelper().occupiedAreaGoalForDifficulty(selectedDifficulty)
            }

            override fun onNothingSelected(parent: AdapterView<*>) {
                println("Nichts ausgewaehlt")
            }
        }

        val selectedDifficulty = ConfigMainHelper().normalizeDifficulty(
            ConfigMainHelper().readDifficulty(activity)
        )
        val difficultyPosition = difficultyIds.indexOf(selectedDifficulty)
        if (difficultyPosition >= 0) {
            difficultySpinner.setSelection(difficultyPosition)
        }

        configurePlayfieldGallery(scale)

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

    private fun configurePlayfieldGallery(scale: Float) {
        val gallery: GridLayout = activity.findViewById(R.id.playfield_gallery)
        val config = ConfigMainHelper()
        val previews = mutableMapOf<PlayfieldType, PlayfieldPreviewView>()
        val itemMargin = MambaStyle.dp(activity, 4f, scale)
        val previewHeight = MambaStyle.dp(activity, 104f, scale)
        val labelTextSize = MambaStyle.sp(17f, scale)

        fun showSelection(selectedType: PlayfieldType) {
            previews.forEach { (type, preview) ->
                preview.isSelected = type == selectedType
            }
        }

        PlayfieldType.entries.forEachIndexed { index, type ->
            val preview = PlayfieldPreviewView(activity, type).apply {
                contentDescription = activity.getText(type.labelResId)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    previewHeight
                )
            }
            previews[type] = preview

            val label = TextView(activity).apply {
                text = activity.getText(type.labelResId)
                gravity = Gravity.CENTER
                maxLines = 1
                MambaStyle.applyToView(this)
                MambaStyle.applyTextSize(this, labelTextSize)
            }
            val item = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                addView(preview)
                addView(label)
                setOnClickListener {
                    if (config.readPlayfieldType(activity) != type) {
                        config.writePlayfieldType(activity, type)
                    }
                    showSelection(type)
                }
            }
            item.layoutParams = GridLayout.LayoutParams(
                GridLayout.spec(index / 2),
                GridLayout.spec(index % 2, 1f)
            ).apply {
                width = 0
                height = GridLayout.LayoutParams.WRAP_CONTENT
                setMargins(itemMargin, itemMargin, itemMargin, itemMargin)
                setGravity(Gravity.FILL_HORIZONTAL)
            }
            gallery.addView(item)
        }
        showSelection(config.readPlayfieldType(activity))
    }

    private fun responsiveSpinnerAdapter(
        arrayResId: Int,
        textSize: Float,
        scale: Float
    ): ResponsiveSpinnerAdapter {
        val items = activity.resources.getTextArray(arrayResId).toList()
        return responsiveSpinnerAdapter(items, textSize, scale)
    }

    private fun responsiveSpinnerAdapter(
        items: List<CharSequence>,
        textSize: Float,
        scale: Float
    ): ResponsiveSpinnerAdapter {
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
            return styleSpinnerText(
                super.getView(position, convertView, parent),
                itemTextSize,
                scale,
                isDropDown = false
            )
        }

        override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
            return styleSpinnerText(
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

    private fun styleSpinnerText(view: View, textSize: Float, scale: Float, isDropDown: Boolean): View {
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
        val spinnerHeight = MambaStyle.dp(activity, 64f, scale).coerceAtLeast(MambaStyle.dp(activity, 60f, 1f))
        val toggleHeight = MambaStyle.dp(activity, 42f, scale).coerceAtLeast(MambaStyle.dp(activity, 40f, 1f))
        val smallGap = MambaStyle.dp(activity, 4f, scale)
        val mediumGap = MambaStyle.dp(activity, 12f, scale)
        val largeGap = MambaStyle.dp(activity, 20f, scale)
        val dividerHeight = (1.5f * metrics.density).roundToInt().coerceAtLeast(1)
        val dividerWidth = ((panelParams.width - panelPadding * 2) * 0.75f)
            .roundToInt()
            .coerceAtLeast(1)
        val settingDividers = listOf<View>(
            activity.findViewById(R.id.divider_language_difficulty),
            activity.findViewById(R.id.divider_difficulty_type),
            activity.findViewById(R.id.divider_type_addfree)
        )

        listOf<TextView>(
            activity.findViewById(R.id.text_language),
            activity.findViewById(R.id.text_difficultie),
            activity.findViewById(R.id.text_playfield_type),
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
        settingDividers.forEach { divider ->
            setDividerSize(divider, dividerWidth, dividerHeight)
        }

        updateTopMargin(activity.findViewById(R.id.language_spinner), smallGap)
        updateTopMargin(activity.findViewById(R.id.divider_language_difficulty), mediumGap)
        updateTopMargin(activity.findViewById(R.id.text_difficultie), mediumGap)
        updateTopMargin(activity.findViewById(R.id.difficulty_spinner), smallGap)
        updateTopMargin(activity.findViewById(R.id.divider_difficulty_type), mediumGap)
        updateTopMargin(activity.findViewById(R.id.text_playfield_type), mediumGap)
        updateTopMargin(activity.findViewById(R.id.playfield_gallery), smallGap)
        updateTopMargin(activity.findViewById(R.id.divider_type_addfree), largeGap)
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

    private fun setDividerSize(view: View, width: Int, height: Int) {
        val params = view.layoutParams as? LinearLayout.LayoutParams ?: return
        params.width = width
        params.height = height
        params.gravity = Gravity.CENTER_HORIZONTAL
        view.layoutParams = params
    }

    private fun updateTopMargin(view: View, marginTop: Int) {
        val params = view.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        params.topMargin = marginTop
        view.layoutParams = params
    }
}

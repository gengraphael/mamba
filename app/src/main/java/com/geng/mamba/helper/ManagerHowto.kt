package com.geng.mamba.helper

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import com.geng.mamba.R
import kotlin.math.min

class ManagerHowto(private val activity: Activity) {

    private data class HowToSection(
        @StringRes val title: Int,
        @StringRes val body: Int,
        val illustration: HowToIllustrationView.Mode,
        @ColorRes val accentColor: Int
    )

    /**
     * Baut eine scrollbare Anleitung aus klar getrennten Schritten und Skizzen auf.
     */
    fun howtoPage(manager: Manager){
        ConfigMainHelper().readLanguage(activity)?.let { LanguageHelper().changeLanguage(it) }

        activity.setContentView(R.layout.howto_page)
        activity.findViewById<ImageButton>(R.id.btn_back).setOnClickListener {
            manager.mainPage()
        }

        val scale = MambaStyle.screenScale(activity)
        configureResponsiveWidth(scale)
        MambaStyle.applyTextSize(
            activity.findViewById(R.id.howto_title),
            MambaStyle.sp(28f, scale)
        )

        val content: LinearLayout = activity.findViewById(R.id.howto_content)
        content.removeAllViews()
        content.addView(createIntro(scale))

        sections().forEachIndexed { index, section ->
            content.addView(createSectionCard(index + 1, section, scale))
        }
        content.addView(createFooter(scale))

        MambaStyle.applyToTree(activity.window.decorView)
    }

    private fun sections(): List<HowToSection> {
        return listOf(
            HowToSection(
                R.string.howto_goal_title,
                R.string.howto_goal_body,
                HowToIllustrationView.Mode.GOAL,
                R.color.mamba_green
            ),
            HowToSection(
                R.string.howto_difficulty_title,
                R.string.howto_difficulty_body,
                HowToIllustrationView.Mode.DIFFICULTY,
                R.color.mamba_yellow
            ),
            HowToSection(
                R.string.howto_controls_title,
                R.string.howto_controls_body,
                HowToIllustrationView.Mode.CONTROLS,
                R.color.mamba_blue
            ),
            HowToSection(
                R.string.howto_danger_title,
                R.string.howto_danger_body,
                HowToIllustrationView.Mode.DANGER,
                R.color.mamba_pink
            ),
            HowToSection(
                R.string.howto_traps_title,
                R.string.howto_traps_body,
                HowToIllustrationView.Mode.TRAPS,
                R.color.mamba_orange
            ),
            HowToSection(
                R.string.howto_bonus_title,
                R.string.howto_bonus_body,
                HowToIllustrationView.Mode.BONUS,
                R.color.mamba_yellow
            ),
            HowToSection(
                R.string.howto_pause_title,
                R.string.howto_pause_body,
                HowToIllustrationView.Mode.PAUSE,
                R.color.mamba_orange
            ),
            HowToSection(
                R.string.howto_stages_title,
                R.string.howto_stages_body,
                HowToIllustrationView.Mode.STAGES,
                R.color.mamba_green
            ),
            HowToSection(
                R.string.howto_continue_title,
                R.string.howto_continue_body,
                HowToIllustrationView.Mode.CONTINUE_GAME,
                R.color.mamba_yellow
            ),
            HowToSection(
                R.string.howto_highscore_title,
                R.string.howto_highscore_body,
                HowToIllustrationView.Mode.HIGHSCORE,
                R.color.mamba_blue
            )
        )
    }

    private fun createIntro(scale: Float): TextView {
        return TextView(activity).apply {
            text = activity.getString(R.string.howto_intro)
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(activity, R.color.mamba_ink))
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, MambaStyle.sp(17f, scale))
            setLineSpacing(MambaStyle.dp(activity, 3f, scale).toFloat(), 1f)
            setBackgroundResource(R.drawable.mamba_howto_intro)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = MambaStyle.dp(activity, 14f, scale)
            }
        }
    }

    private fun createSectionCard(
        step: Int,
        section: HowToSection,
        scale: Float
    ): LinearLayout {
        val cardPadding = MambaStyle.dp(activity, 12f, scale)
        val card = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(cardPadding, cardPadding, cardPadding, cardPadding)
            setBackgroundResource(R.drawable.mamba_howto_card)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = MambaStyle.dp(activity, 14f, scale)
            }
        }

        val header = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        val badgeSize = MambaStyle.dp(activity, 38f, scale)
        header.addView(TextView(activity).apply {
            text = step.toString()
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(activity, R.color.mamba_ink))
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, MambaStyle.sp(19f, scale))
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(ContextCompat.getColor(activity, section.accentColor))
                setStroke(MambaStyle.dp(activity, 2f, scale), ContextCompat.getColor(activity, R.color.mamba_ink))
            }
            layoutParams = LinearLayout.LayoutParams(badgeSize, badgeSize).apply {
                marginEnd = MambaStyle.dp(activity, 10f, scale)
            }
        })
        header.addView(TextView(activity).apply {
            text = activity.getString(section.title)
            gravity = Gravity.CENTER_VERTICAL
            setTextColor(ContextCompat.getColor(activity, R.color.mamba_ink))
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, MambaStyle.sp(21f, scale))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        card.addView(header)

        card.addView(HowToIllustrationView(activity, section.illustration).apply {
            contentDescription = activity.getString(section.title)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                MambaStyle.dp(activity, 154f, scale)
            ).apply {
                topMargin = MambaStyle.dp(activity, 8f, scale)
                bottomMargin = MambaStyle.dp(activity, 8f, scale)
            }
        })

        card.addView(TextView(activity).apply {
            text = activity.getString(section.body)
            setTextColor(ContextCompat.getColor(activity, R.color.mamba_ink))
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, MambaStyle.sp(16f, scale))
            setLineSpacing(MambaStyle.dp(activity, 3f, scale).toFloat(), 1f)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        })
        return card
    }

    private fun createFooter(scale: Float): TextView {
        return TextView(activity).apply {
            text = activity.getString(R.string.howto_footer)
            gravity = Gravity.START
            setTextColor(ContextCompat.getColor(activity, R.color.mamba_ink))
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, MambaStyle.sp(16f, scale))
            setLineSpacing(MambaStyle.dp(activity, 4f, scale).toFloat(), 1f)
            setBackgroundResource(R.drawable.mamba_howto_intro)
            val padding = MambaStyle.dp(activity, 12f, scale)
            setPadding(padding, padding, padding, padding)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = MambaStyle.dp(activity, 8f, scale)
            }
        }
    }

    private fun configureResponsiveWidth(scale: Float) {
        val scroll: ScrollView = activity.findViewById(R.id.howto_scroll)
        val metrics = activity.resources.displayMetrics
        val desiredWidth = (metrics.widthPixels * 0.90f).toInt()
        val maximumWidth = MambaStyle.dp(activity, 720f, 1f)
        scroll.layoutParams = scroll.layoutParams.apply {
            width = min(desiredWidth, maximumWidth)
        }

        val horizontalPadding = MambaStyle.dp(activity, 8f, scale)
        val bottomPadding = horizontalPadding + MambaStyle.dp(activity, 32f, scale)
        scroll.clipToPadding = true
        scroll.setPadding(horizontalPadding, horizontalPadding, horizontalPadding, bottomPadding)
    }
}

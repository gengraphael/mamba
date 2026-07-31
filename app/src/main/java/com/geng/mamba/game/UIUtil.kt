package com.geng.mamba.game

import android.app.Activity
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.graphics.drawable.Drawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.app.AlertDialog
import androidx.core.content.ContextCompat
import android.graphics.Color
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.animation.DecelerateInterpolator
import com.geng.mamba.R
import com.geng.mamba.helper.Continue
import com.geng.mamba.helper.ConfigMainHelper
import com.geng.mamba.helper.MambaStyle
import com.geng.mamba.helper.Masterdata
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

var gameoverShown = false
private var hitFeedbackView: TextView? = null

/**
 * Zeigt eine kurze, klare Rueckmeldung direkt ueber dem Spielfeld.
 */
fun showHitFeedback(
    activity: Activity,
    messageResId: Int,
    colorResId: Int = R.color.mamba_pink,
) {
    val message = activity.getString(messageResId)
    activity.runOnUiThread {
        val rootView = activity.findViewById<ViewGroup>(android.R.id.content) ?: return@runOnUiThread
        val scale = MambaStyle.screenScale(activity)
        val oldView = hitFeedbackView
        if (oldView != null) {
            (oldView.parent as? ViewGroup)?.removeView(oldView)
        }

        val gameArea = activity.findViewById<ViewGroup>(R.id.layout_game_main_view)
        val topMargin = (gameArea?.top ?: MambaStyle.dp(activity, 112f, scale)) + MambaStyle.dp(activity, 14f, scale)
        val horizontalPadding = MambaStyle.dp(activity, 16f, scale)
        val verticalPadding = MambaStyle.dp(activity, 8f, scale)
        val cornerRadius = MambaStyle.dp(activity, 16f, scale).toFloat()
        val strokeWidth = MambaStyle.dp(activity, 2f, scale)
        val shadowOffset = MambaStyle.dp(activity, 3f, scale).toFloat()
        val maxFeedbackWidth = (activity.resources.displayMetrics.widthPixels * 0.88f).toInt()

        val feedbackView = TextView(activity).apply {
            text = message
            gravity = Gravity.CENTER
            setMaxWidth(maxFeedbackWidth)
            setPadding(horizontalPadding, verticalPadding, horizontalPadding, verticalPadding)
            setTextColor(ContextCompat.getColor(activity, R.color.mamba_ink))
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, MambaStyle.sp(18f, scale))
            typeface = Typeface.create("casual", Typeface.BOLD)
            includeFontPadding = false
            background = GradientDrawable().apply {
                setColor(ContextCompat.getColor(activity, colorResId))
                setStroke(strokeWidth, ContextCompat.getColor(activity, R.color.mamba_ink))
                this.cornerRadius = cornerRadius
            }
            elevation = Masterdata.elevation_mamba + 220f
            alpha = 0f
            translationY = -shadowOffset
        }
        hitFeedbackView = feedbackView

        val params = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            this.topMargin = topMargin
        }
        rootView.addView(feedbackView, params)

        feedbackView.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(120L)
            .setInterpolator(DecelerateInterpolator())
            .start()

        feedbackView.postDelayed({
            if (hitFeedbackView != feedbackView) {
                return@postDelayed
            }
            feedbackView.animate()
                .alpha(0f)
                .translationY(-shadowOffset)
                .setDuration(260L)
                .withEndAction {
                    if (hitFeedbackView == feedbackView) {
                        (feedbackView.parent as? ViewGroup)?.removeView(feedbackView)
                        hitFeedbackView = null
                    }
                }
                .start()
        }, 1_500L)
    }
}

/**
 * Zeigt nacheinander animierte Text-Overlays und blockiert bis die Sequenz beendet ist.
 */
fun wordart(
    activity: Activity,
    texts: Array<String>,
    millsIncrease: Long,
    millsVisible: Long,
    textColorRes: Int,
    shouldContinue: () -> Boolean = { true },
){
    if (Looper.myLooper() == Looper.getMainLooper()) {
        Thread {
            wordart(activity, texts, millsIncrease, millsVisible, textColorRes, shouldContinue)
        }.start()
        return
    }

    val metrics = activity.resources.displayMetrics
    val handler = Handler(Looper.getMainLooper())
    val reducedMotion = shouldReduceGameMotion(activity)

    for(text in texts){
        if (!shouldContinue() || Thread.currentThread().isInterrupted) {
            break
        }

        val latch = CountDownLatch(1)
        val rootRef = AtomicReference<ViewGroup?>()
        val textRef = AtomicReference<TextView?>()

        val finishOnUiThread = {
            val rootView = rootRef.get()
            val textView = textRef.get()
            if (rootView != null && textView != null && textView.parent != null) {
                rootView.removeView(textView)
            }
            latch.countDown()
        }

        handler.post {
            if (!shouldContinue()) {
                latch.countDown()
                return@post
            }
            val rootView = activity.findViewById<ViewGroup>(android.R.id.content)
                ?: run {
                    latch.countDown()
                    return@post
                }
            val textView = TextView(activity).apply {
                this.text = text
                gravity = Gravity.CENTER
                setTextColor(ContextCompat.getColor(activity, textColorRes))
                typeface = Typeface.create("casual", Typeface.BOLD)
                textSize = MambaStyle.sp(40f, MambaStyle.screenScale(activity))
                includeFontPadding = false
            }
            rootRef.set(rootView)
            textRef.set(textView)

            val width = (metrics.widthPixels * 0.7f).toInt()
            val height = (metrics.heightPixels * 0.7f).toInt()
            val params = FrameLayout.LayoutParams(width, height).apply {
                gravity = Gravity.CENTER
            }
            rootView.addView(textView, params)

            val revealAnimator = textView.animate()
                .setInterpolator(DecelerateInterpolator())
            if (reducedMotion) {
                textView.alpha = 0f
                revealAnimator
                    .alpha(1f)
                    .setDuration(millsIncrease.coerceAtMost(120L))
            } else {
                textView.scaleX = 1f
                textView.scaleY = 1f
                revealAnimator
                    .scaleX(1.5f)
                    .scaleY(1.5f)
                    .setDuration(millsIncrease)
            }
            revealAnimator.withEndAction {
                    if (!shouldContinue()) {
                        finishOnUiThread()
                    } else {
                        handler.postDelayed({
                            if (!shouldContinue()) {
                                finishOnUiThread()
                            } else {
                                textView.animate()
                                    .alpha(0f)
                                    .setDuration(200L)
                                    .withEndAction {
                                        finishOnUiThread()
                                    }
                            }
                        }, millsVisible)
                    }
                }
                .start()
        }

        val waitDeadline = SystemClock.elapsedRealtime() + millsIncrease + millsVisible + 1_000L
        var timedOut = false
        try {
            while (
                latch.count > 0 &&
                shouldContinue() &&
                !Thread.currentThread().isInterrupted &&
                SystemClock.elapsedRealtime() < waitDeadline
            ) {
                latch.await(100L, TimeUnit.MILLISECONDS)
            }
            timedOut = latch.count > 0 && SystemClock.elapsedRealtime() >= waitDeadline
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
        }

        if (latch.count > 0) {
            handler.post { finishOnUiThread() }
        }
        if (timedOut || !shouldContinue() || Thread.currentThread().isInterrupted) {
            break
        }
    }
}

/**
 * Zeigt den Gameover-Dialog mit Punkten, Stage und Highscore-Platzierung.
 */
fun gameover(
    activity: Activity,
    points: Int,
    stage: Int,
    highscorePlace: Int,
    deathReasonResId: Int? = null,
) {
    if (gameoverShown){
        return
    } else {
        gameoverShown = true
        activity.runOnUiThread(Runnable {
            val builder = AlertDialog.Builder(activity)
            var dialog: AlertDialog? = null

            val scale = MambaStyle.screenScale(activity)
            val metrics = activity.resources.displayMetrics
            val dialogWidthPx = (metrics.widthPixels * 0.76f).toInt()
            val dialogPaddingDp = 24f
            val dialogMinWidthDp = 260f
            // Editable setting: heading text resource
            val headingTextResId = R.string.text_dialog_gameover_heading
            // Editable setting: heading text size in sp
            val headingTextSizeSp = MambaStyle.sp(28f, scale)
            // Editable setting: heading text color
            val headingTextColor = ContextCompat.getColor(activity, R.color.mamba_ink)
            // Editable setting: body text size in sp
            val bodyTextSizeSp = MambaStyle.sp(16f, scale)
            // Editable setting: body text color
            val bodyTextColor = ContextCompat.getColor(activity, R.color.mamba_ink)
            // Editable setting: vertical gap height in dp (roughly one row of text)
            val gapHeightDp = 18f
            // Editable setting: exit button icon resource
            val exitIconResId = R.drawable.ic_exit_door
            // Editable setting: exit button icon tint
            val exitIconTint = Color.WHITE
            // Editable setting: exit button size in dp
            val exitButtonSizeDp = 52f
            // Editable setting: exit button width in dp
            val exitButtonWidthDp = 92f
            val paddingPx = MambaStyle.dp(activity, dialogPaddingDp, scale)
            val minWidthPx = MambaStyle.dp(activity, dialogMinWidthDp, scale)
            val gapHeightPx = MambaStyle.dp(activity, gapHeightDp, scale)
            val exitButtonSizePx = MambaStyle.dp(activity, exitButtonSizeDp, scale)
            val exitButtonWidthPx = MambaStyle.dp(activity, exitButtonWidthDp, scale)
            val exitButtonPaddingPx = MambaStyle.dp(activity, 12f, scale)

            val layout = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = ViewGroup.LayoutParams(
                    dialogWidthPx,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                gravity = Gravity.CENTER
                minimumWidth = minWidthPx
                setPadding(paddingPx, paddingPx, paddingPx, paddingPx)
            }
            val background: Drawable? =
                ContextCompat.getDrawable(activity, R.drawable.finish_dialog_background)
            layout.background = background

            val headingView = TextView(activity).apply {
                text = activity.getString(headingTextResId)
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                textSize = headingTextSizeSp
                typeface = Typeface.create("casual", Typeface.BOLD)
                includeFontPadding = false
            }
            headingView.setTextColor(headingTextColor)
            layout.addView(headingView)

            val firstSpacer = TextView(activity).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    gapHeightPx
                )
            }
            layout.addView(firstSpacer)

            val summaryText1 = activity.getString(
                R.string.text_dialog_gameover_summary1,
                points,
                stage
            )
            val summaryView1 = TextView(activity).apply {
                text = summaryText1
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                textSize = bodyTextSizeSp
                typeface = Typeface.create("casual", Typeface.BOLD)
                includeFontPadding = false
                gravity = Gravity.CENTER
            }
            summaryView1.setTextColor(bodyTextColor)
            layout.addView(summaryView1)

            if (deathReasonResId != null) {
                val reasonText = activity.getString(
                    R.string.text_dialog_gameover_reason,
                    activity.getString(deathReasonResId)
                )
                val reasonView = TextView(activity).apply {
                    text = reasonText
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                    textSize = bodyTextSizeSp
                    typeface = Typeface.create("casual", Typeface.BOLD)
                    includeFontPadding = false
                    gravity = Gravity.CENTER
                }
                reasonView.setTextColor(bodyTextColor)
                layout.addView(reasonView)
            }

            val summaryText2 = activity.getString(
                R.string.text_dialog_gameover_summary2,
                highscorePlace
            )
            val summaryView2 = TextView(activity).apply {
                text = summaryText2
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                textSize = bodyTextSizeSp
                typeface = Typeface.create("casual", Typeface.BOLD)
                includeFontPadding = false
                gravity = Gravity.CENTER
            }
            summaryView2.setTextColor(bodyTextColor)
            layout.addView(summaryView2)

            val secondSpacer = TextView(activity).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    gapHeightPx
                )
            }
            layout.addView(secondSpacer)

            val exitButton = ImageButton(activity).apply {
                setImageDrawable(ContextCompat.getDrawable(activity, exitIconResId))
                setColorFilter(exitIconTint)
                contentDescription = activity.getString(R.string.text_btn_finish)
                layoutParams = ViewGroup.LayoutParams(
                    exitButtonWidthPx,
                    exitButtonSizePx
                )
                setPadding(exitButtonPaddingPx, exitButtonPaddingPx, exitButtonPaddingPx, exitButtonPaddingPx)
            }
            exitButton.setOnClickListener {
                val backButton: ImageButton = activity.findViewById(R.id.btn_back)
                gameoverShown = false
                dialog?.dismiss()
                Continue().onGameOver(activity)
                val stats = ConfigMainHelper().readGameStats(activity)

                // check if a fullscreen ad shoul dbe shown after this gameover action
                var shouldShowAd = false
                if(stats.gamesPlayed > 0){
                    if(stats.gamesPlayed > 45){
                        shouldShowAd = stats.gamesPlayed % 7 == 0
                    }
                }
                //val shouldShowAd = stats.gamesPlayed > 0 && stats.gamesPlayed % 2 == 0
                if (shouldShowAd) {
                    Masterdata.isFullScreenAfterGameover=true
                    backButton.performClick()
                } else {
                    backButton.performClick()
                }
            }
            exitButton.background = ContextCompat.getDrawable(activity, R.drawable.mamba_button_green)
            layout.addView(exitButton)

            builder.setView(layout)
            dialog = builder.create()
            dialog?.setCanceledOnTouchOutside(false)
            dialog?.setCancelable(false)
            dialog.show()
            dialog?.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        })
    }
}

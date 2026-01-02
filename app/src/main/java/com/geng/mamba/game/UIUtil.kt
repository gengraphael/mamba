package com.geng.mamba.game

import android.app.Activity
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.app.AlertDialog
import androidx.core.content.ContextCompat
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.animation.DecelerateInterpolator
import com.geng.mamba.R
import com.geng.mamba.helper.ConfigMainHelper
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds

var gameoverShown = false

fun wordart(
    activity: Activity,
    texts: Array<String>,
    millsIncrease: Long,
    millsVisible: Long,
    textColorRes: Int,
){
    val waitBuffer:Long=50
    val showWordart = {
        val rootView = activity.findViewById<ViewGroup>(android.R.id.content)
        val metrics = DisplayMetrics()
        activity.windowManager.defaultDisplay.getMetrics(metrics)

        for(text in texts){
            var finished = false
            activity.runOnUiThread(kotlinx.coroutines.Runnable {
                val textView = TextView(activity).apply {
                    this.text = text
                    gravity = Gravity.CENTER
                    setTextColor(ContextCompat.getColor(activity, textColorRes))
                    textSize = 40f
                }

                val width = (metrics.widthPixels * 0.7f).toInt()
                val height = (metrics.heightPixels * 0.7f).toInt()
                val params = FrameLayout.LayoutParams(width, height).apply {
                    gravity = Gravity.CENTER
                }
                rootView.addView(textView, params)

                textView.scaleX = 1f
                textView.scaleY = 1f
                textView.animate()
                    .scaleX(1.5f)
                    .scaleY(1.5f)
                    .setInterpolator(DecelerateInterpolator())
                    .setDuration(millsIncrease)
                    .withEndAction {
                        Handler(Looper.getMainLooper()).postDelayed({
                            textView.animate()
                                .alpha(0f)
                                .setDuration(200L)
                                .withEndAction {
                                    rootView.removeView(textView)
                                    finished=true
                                }
                        }, millsVisible)
                    }
            })
            while(!finished){
                Thread.sleep(25)
            }
            //Thread.sleep(waitBuffer)
            //Thread.sleep(millsIncrease+millsVisible+waitBuffer)
        }
    }


    Thread {showWordart()}.start()
}

fun gameover(activity: Activity) {
    if (gameoverShown){
        return
    } else {
        gameoverShown = true
        activity.runOnUiThread(Runnable {
            val builder = AlertDialog.Builder(activity)
            var dialog: AlertDialog? = null

            val layout = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = ViewGroup.LayoutParams(200, 100)
                gravity = Gravity.CENTER
            }
            val background: Drawable? =
                ContextCompat.getDrawable(activity, R.drawable.finish_dialog_background)
            layout.background = background

            val textView = TextView(activity).apply {
                text = activity.getString(R.string.text_dialog_gameover)
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            textView.setTextColor(Color.BLACK)
            layout.addView(textView)

            val okButton = Button(activity).apply {
                text = activity.getString(R.string.text_btn_finish)
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            okButton.setOnClickListener {
                val backButton: ImageButton = activity.findViewById(R.id.btn_back)
                gameoverShown = false
                dialog?.dismiss()
                val stats = ConfigMainHelper().readGameStats(activity)
                val shouldShowAd = stats.gamesPlayed > 0 && stats.gamesPlayed % 5 == 0
                if (shouldShowAd) {
                    showGameoverInterstitialAd(activity) {
                        backButton.performClick()
                    }
                } else {
                    backButton.performClick()
                }
            }
            val okButtonLayout = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(ContextCompat.getColor(activity, R.color.game_green_dark))
                setStroke(0, Color.BLACK)
                cornerRadius = 16f // Corner radius
            }
            okButton.background = okButtonLayout
            layout.addView(okButton)

            builder.setView(layout)
            dialog = builder.create()
            dialog.show()
        })
    }
}

private fun showGameoverInterstitialAd(activity: Activity, onDismiss: () -> Unit) {
    MobileAds.initialize(activity)
    val adDialog = AlertDialog.Builder(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        .setCancelable(true)
        .create()

    val container = FrameLayout(activity).apply {
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
    }

    val adView = AdView(activity).apply {
        adUnitId = "ca-app-pub-5813141346456864/7095805662"
        setAdSize(AdSize.FLUID)
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
    }

    val closeButton = Button(activity).apply {
        text = activity.getString(R.string.text_btn_finish)
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            topMargin = 24
            rightMargin = 24
        }
        setOnClickListener {
            adDialog.dismiss()
        }
    }

    container.addView(adView)
    container.addView(closeButton)
    adDialog.setView(container)
    adDialog.setOnDismissListener {
        adView.destroy()
        onDismiss()
    }
    adDialog.show()

    val adRequest = AdRequest.Builder().build()
    adView.loadAd(adRequest)
}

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
import java.util.concurrent.CountDownLatch
import com.geng.mamba.R

var gameoverShown = false

fun wordart(
    activity: Activity,
    text: String,
    millsIncrease: Int,
    millsVisible: Int,
    textColorRes: Int,
){
    wordart(activity, listOf(text), millsIncrease, millsVisible, textColorRes)
}

fun wordart(
    activity: Activity,
    texts: List<String>,
    millsIncrease: Int,
    millsVisible: Int,
    textColorRes: Int,
){
    val completionLatch = CountDownLatch(1)

    val showWordart = {
        val rootView = activity.findViewById<ViewGroup>(android.R.id.content)
        val metrics = DisplayMetrics()
        activity.windowManager.defaultDisplay.getMetrics(metrics)

        fun showNext(index: Int) {
            if (index >= texts.size) {
                completionLatch.countDown()
                return
            }

            val textView = TextView(activity).apply {
                text = texts[index]
                gravity = Gravity.CENTER
                setTextColor(ContextCompat.getColor(activity, textColorRes))
                textSize = 32f
            }

            val width = (metrics.widthPixels * 0.5f).toInt()
            val height = (metrics.heightPixels * 0.5f).toInt()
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
                .setDuration(millsIncrease.toLong())
                .withEndAction {
                    Handler(Looper.getMainLooper()).postDelayed({
                        textView.animate()
                            .alpha(0f)
                            .setDuration(200L)
                            .withEndAction {
                                rootView.removeView(textView)
                                showNext(index + 1)
                            }
                    }, millsVisible.toLong())
                }
        }

        showNext(0)
    }

    if (Looper.myLooper() == Looper.getMainLooper()) {
        showWordart()
        return
    }

    Handler(Looper.getMainLooper()).runWithScissors(
        {
            showWordart()
        },
        0
    )

    completionLatch.await()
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
                backButton.performClick()
                dialog?.dismiss()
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

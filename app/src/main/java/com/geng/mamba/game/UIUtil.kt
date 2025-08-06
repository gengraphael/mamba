package com.geng.mamba.game

import android.app.Activity
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.view.Gravity
import android.view.ViewGroup
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.app.AlertDialog
import androidx.core.content.ContextCompat
import android.graphics.Color
import com.geng.mamba.R

private var isGameOverDialogShown = false

/**
 * Displays a dialog informing the user that the game has ended. The dialog is shown only once
 * until the user acknowledges it, after which the back button is triggered to exit the game.
 *
 * @param activity the activity used to create and display the dialog
 */
fun showGameOverDialog(activity: Activity) {
    if (isGameOverDialogShown) return

    isGameOverDialogShown = true
    activity.runOnUiThread {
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
            isGameOverDialogShown = false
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
    }
}

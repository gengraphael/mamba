package com.geng.sudoku.game

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView


fun textfieldUpdateText(textview: TextView, updatetext:String){
    textview.text = updatetext
}

fun createTextfield(activity: Activity, textfieldText: String, isBold: Boolean, width: Int, textsize: Float = 12f): TextView {
    val textView = TextView(activity).apply {
        text = textfieldText
        textSize = textsize
        gravity = Gravity.CENTER
        setTextColor(Color.BLACK)
        //setPadding(2, 2, 2, 2)
        setTypeface(null, if(isBold) Typeface.BOLD else Typeface.NORMAL)
        layoutParams = LinearLayout.LayoutParams(width, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            setMargins(1, 1, 1, 1)
        }
    }
    return textView
}

fun createVerticalSpacer(activity: Activity, heigth:Int): View {
    val spacer = View(activity).apply {
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            heigth
        )
    }
    return spacer
}
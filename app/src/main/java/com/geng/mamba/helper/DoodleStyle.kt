package com.geng.mamba.helper

import android.graphics.Typeface
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.widget.TextViewCompat
import com.geng.mamba.R

object DoodleStyle {
    private val typeface: Typeface = Typeface.create("casual", Typeface.BOLD)

    fun applyToTree(root: View?) {
        if (root == null) {
            return
        }
        applyToView(root)
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) {
                applyToTree(root.getChildAt(index))
            }
        }
    }

    fun applyToView(view: View?) {
        if (view is TextView) {
            view.typeface = typeface
            view.includeFontPadding = false
            view.letterSpacing = 0f
            TextViewCompat.setTextAppearance(view, R.style.DoodleText)
        }
    }
}

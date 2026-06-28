package com.geng.mamba.helper

import android.app.Activity
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.widget.TextViewCompat
import com.geng.mamba.R
import kotlin.math.roundToInt

object MambaStyle {
    private const val referenceScreenWidthDp = 411f
    private val typeface: Typeface = Typeface.create("casual", Typeface.BOLD)

    fun screenScale(activity: Activity): Float {
        val metrics = activity.resources.displayMetrics
        val screenWidthDp = metrics.widthPixels / metrics.density
        return (screenWidthDp / referenceScreenWidthDp).coerceIn(0.75f, 1.55f)
    }

    fun dp(activity: Activity, value: Float, scale: Float = screenScale(activity)): Int {
        return (value * activity.resources.displayMetrics.density * scale).roundToInt()
    }

    fun sp(baseSize: Float, scale: Float): Float {
        return (baseSize * scale).coerceIn(12f, 64f)
    }

    fun applyTextSize(textView: TextView?, sizeSp: Float) {
        textView?.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
    }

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
            TextViewCompat.setTextAppearance(view, R.style.MambaText)
        }
    }
}

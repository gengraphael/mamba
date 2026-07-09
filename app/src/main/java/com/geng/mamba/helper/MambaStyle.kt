package com.geng.mamba.helper

import android.content.Context
import android.graphics.Typeface
import android.util.DisplayMetrics
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.core.widget.TextViewCompat
import com.geng.mamba.R
import kotlin.math.hypot
import kotlin.math.roundToInt

object MambaStyle {
    private const val referenceScreenWidthDp = 411f
    private const val referenceScreenDiagonalInches = 6.1f
    private val typeface: Typeface = Typeface.create("casual", Typeface.BOLD)

    fun screenScale(context: Context): Float {
        val metrics = context.resources.displayMetrics
        val diagonalInches = physicalDiagonalInches(metrics)
        if (diagonalInches != null) {
            return (diagonalInches / referenceScreenDiagonalInches).coerceIn(0.78f, 1.80f)
        }

        val screenWidthDp = metrics.widthPixels / metrics.density
        return (screenWidthDp / referenceScreenWidthDp).coerceIn(0.75f, 1.55f)
    }

    fun physicalDensity(context: Context): Float {
        return physicalDensity(context.resources.displayMetrics)
    }

    fun dp(context: Context, value: Float, scale: Float = screenScale(context)): Int {
        return (value * physicalDensity(context) * scale).roundToInt()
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
        if (view is ImageButton && view.id == R.id.btn_back) {
            applyBackButtonSize(view)
        }
    }

    private fun applyBackButtonSize(button: ImageButton) {
        val scale = screenScale(button.context)
        val size = dp(button.context, 52f, scale)
        val padding = dp(button.context, 13f, scale)
        val params = button.layoutParams
        if (params != null) {
            params.width = size
            params.height = size
            button.layoutParams = params
        }
        button.setPadding(padding, padding, padding, padding)
    }

    private fun physicalDiagonalInches(metrics: DisplayMetrics): Float? {
        val xdpi = metrics.xdpi.takeIf { it in 120f..900f } ?: return null
        val ydpi = metrics.ydpi.takeIf { it in 120f..900f } ?: return null
        val widthInches = metrics.widthPixels / xdpi
        val heightInches = metrics.heightPixels / ydpi
        val diagonal = hypot(widthInches.toDouble(), heightInches.toDouble()).toFloat()
        return diagonal.takeIf { it in 3.0f..20.0f }
    }

    private fun physicalDensity(metrics: DisplayMetrics): Float {
        val xdpi = metrics.xdpi.takeIf { it in 120f..900f }
        val ydpi = metrics.ydpi.takeIf { it in 120f..900f }
        val averageDpi = when {
            xdpi != null && ydpi != null -> (xdpi + ydpi) / 2f
            xdpi != null -> xdpi
            ydpi != null -> ydpi
            else -> return metrics.density
        }
        return (averageDpi / 160f).coerceIn(0.75f, 5.5f)
    }
}

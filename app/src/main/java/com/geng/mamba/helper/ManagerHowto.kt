package com.geng.mamba.helper

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.geng.mamba.R
import kotlin.math.min

class ManagerHowto(private val activity: Activity) {

    fun howtoPage(manager: Manager){
        // init Language
        ConfigMainHelper().readLanguage(activity)?.let { LanguageHelper().changeLanguage(it) }
        showHowToDialog()
    }

    private data class HowToItem(
        val headingResId: Int,
        val bodyResId: Int,
        val imageFactory: (Context) -> Bitmap
    )

    private fun showHowToDialog() {
        activity.runOnUiThread {
            val dialog = AlertDialog.Builder(activity).create()
            val metrics = DisplayMetrics()
            activity.windowManager.defaultDisplay.getMetrics(metrics)
            val density = metrics.density
            val smallestWidthDp = min(metrics.widthPixels, metrics.heightPixels) / density
            val fontScale = when {
                smallestWidthDp < 360f -> 0.85f
                smallestWidthDp < 600f -> 1.0f
                else -> 1.15f
            }

            val rootPadding = (16 * density).toInt()
            val headerPadding = (12 * density).toInt()
            val sectionSpacing = (12 * density).toInt()
            val imageSpacing = (10 * density).toInt()
            val headingTextSizeSp = 22f * fontScale
            val subHeadingTextSizeSp = 18f * fontScale
            val bodyTextSizeSp = 14f * fontScale

            val rootLayout = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setPadding(rootPadding, rootPadding, rootPadding, rootPadding)
            }

            val headerLayout = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setPadding(headerPadding, headerPadding, headerPadding, headerPadding)
                gravity = Gravity.CENTER_VERTICAL
            }

            val headerText = TextView(activity).apply {
                text = activity.getString(R.string.text_howto_title)
                textSize = headingTextSizeSp
                setTextColor(Color.BLACK)
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    0.6f
                )
            }

            val closeButton = Button(activity).apply {
                text = activity.getString(R.string.text_howto_close)
                textSize = bodyTextSizeSp
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    0.4f
                ).apply {
                    gravity = Gravity.END
                }
                setOnClickListener {
                    dialog.dismiss()
                }
            }

            headerLayout.addView(headerText)
            headerLayout.addView(closeButton)
            rootLayout.addView(headerLayout)

            val scrollView = ScrollView(activity).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    0,
                    1f
                )
                isFillViewport = true
            }

            val contentLayout = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }

            val items = listOf(
                HowToItem(
                    R.string.text_howto_section1_heading,
                    R.string.text_howto_section1_body
                ) { context -> createPatternBitmap(context, true) },
                HowToItem(
                    R.string.text_howto_section2_heading,
                    R.string.text_howto_section2_body
                ) { context -> createPatternBitmap(context, false) }
            )

            items.forEachIndexed { index, item ->
                val sectionHeading = TextView(activity).apply {
                    text = activity.getString(item.headingResId)
                    textSize = subHeadingTextSizeSp
                    setTextColor(Color.BLACK)
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }
                contentLayout.addView(sectionHeading)

                val sectionBody = TextView(activity).apply {
                    text = activity.getString(item.bodyResId)
                    textSize = bodyTextSizeSp
                    setTextColor(Color.DKGRAY)
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }
                contentLayout.addView(sectionBody)

                val imageView = ImageView(activity).apply {
                    setImageBitmap(item.imageFactory(activity))
                    adjustViewBounds = true
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        topMargin = imageSpacing
                    }
                }
                contentLayout.addView(imageView)

                if (index != items.lastIndex) {
                    val spacer = TextView(activity).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            sectionSpacing
                        )
                    }
                    contentLayout.addView(spacer)
                }
            }

            scrollView.addView(contentLayout)
            rootLayout.addView(scrollView)

            dialog.setView(rootLayout)
            dialog.show()
            dialog.window?.setLayout(
                (metrics.widthPixels * 0.9f).toInt(),
                (metrics.heightPixels * 0.9f).toInt()
            )
        }
    }

    private fun createPatternBitmap(context: Context, diagonal: Boolean): Bitmap {
        val density = context.resources.displayMetrics.density
        val width = (280 * density).toInt()
        val height = (160 * density).toInt()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.color = Color.parseColor("#E0F7FA")
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)

        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#26A69A")
            strokeWidth = 6f * density
        }

        if (diagonal) {
            var x = -height.toFloat()
            while (x < width + height) {
                canvas.drawLine(x, 0f, x + height, height.toFloat(), stripePaint)
                x += 24f * density
            }
        } else {
            var y = 0f
            while (y < height) {
                canvas.drawLine(0f, y, width.toFloat(), y, stripePaint)
                y += 22f * density
            }
        }

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00796B")
        }
        val dotRadius = 4f * density
        for (i in 0..5) {
            val cx = width * (0.1f + i * 0.15f)
            val cy = height * (0.2f + (i % 2) * 0.3f)
            canvas.drawCircle(cx, cy, dotRadius, dotPaint)
        }

        return bitmap
    }
}

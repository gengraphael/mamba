package com.geng.mamba.game

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color
import android.view.MotionEvent
import android.view.View
import android.view.ViewTreeObserver
import android.widget.RelativeLayout
import com.geng.mamba.R

class Mamba(val activity: Activity) {
    private var layoutwidth:Int = 0
    private var layoutheight:Int = 0



    private fun getLayout(): RelativeLayout? {
        return activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)
    }

    fun walk() {
        val layout = getLayout()
        layout?.viewTreeObserver?.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
            override fun onGlobalLayout() {
                layout.viewTreeObserver?.removeOnGlobalLayoutListener(this)

                layoutwidth =  (layout.width ).toInt()
                layoutheight =  (layout.height ).toInt()

                startMamba()
            }
        })
    }


    @SuppressLint("ClickableViewAccessibility")
    fun startMamba(){
        val dot = View(activity).apply {
            layoutParams = RelativeLayout.LayoutParams(20, 20).apply {
                leftMargin = (layoutwidth/2).toInt()  // X coordinate
                topMargin = (layoutheight/2).toInt()   // Y coordinate
            }
            setBackgroundColor(Color.RED)
        }
        getLayout()?.addView(dot)

        reactGestures(dot)

    }

    @SuppressLint("ClickableViewAccessibility")
    fun reactGestures(dot: View) {
        // Set an OnTouchListener on the RelativeLayout
        getLayout()?.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    // Handle touch down event
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    // Handle touch move event
                    true
                }
                MotionEvent.ACTION_UP -> {
                    // Handle touch up event
                    val params = dot.layoutParams as RelativeLayout.LayoutParams
                    params.topMargin -= 60
                    dot.layoutParams = params
                    true
                }
                else -> false
            }
        }
    }
}
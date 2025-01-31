package com.geng.sudoku.game

import android.app.Activity
import android.content.Context
import android.view.ViewTreeObserver
import android.widget.Button
import android.widget.RelativeLayout
import androidx.compose.runtime.Composable
import com.geng.sudoku.R
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.geng.sudoku.SystemApplication
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.CountDownLatch

class Buttons (private val activity: Activity) {

    private var width: Int = 0
    private var height: Int = 0
    private var button_gap: Int = 4
    private var block_gap: Int = 10
    private var button_gap_total = (button_gap*8)+(block_gap+2)
    private var button_width: Int = 0
    private var button_height: Int = 0

    private fun getLayout(): RelativeLayout? {
        return activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)
    }

    fun createButtons(){
        // create buttons
        for (x in 1..9){
            for (y in 1..9){
                val x_position = (button_gap*x) + ((x-1)*button_width)
                val y_position = (button_gap*y) + ((y-1)*button_height)
                this.createButton(x_position,y_position, button_width, button_height , x.toString())
            }
        }
    }

    private fun setDimensionsAndGaps(){
        val density: Float? = (SystemApplication.instance as SystemApplication).density
        val layout = this.getLayout()
        layout?.viewTreeObserver?.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
            override fun onGlobalLayout() {
                // Remove the listener to prevent multiple calls
                layout.viewTreeObserver.removeOnGlobalLayoutListener(this)

                // Get the width of the RelativeLayout
                if (density != null){
                    //height = (layout.height / density).toInt()
                    //width = (layout.width / density).toInt()
                    height = (layout.height ).toInt()
                    width = (layout.width ).toInt()

                    // remaining size for buttons
                    var remaining = width - button_gap_total
                    button_width = (remaining / 9).toInt()
                    button_height = button_width

                    createButtons()
                }

            }
        })
    }

    fun createButton(x: Int, y:Int, width:Int, height:Int, value:String){
        val button = Button(activity).apply {
            text = value
            layoutParams = RelativeLayout.LayoutParams(
                width,
                height
            ).apply {
                addRule(RelativeLayout.CENTER_IN_PARENT, RelativeLayout.TRUE)
            }
        }

        val params = RelativeLayout.LayoutParams(width, height).apply {
            leftMargin = x // x position
            topMargin = y  // y position
        }

        this.getLayout()?.addView(button, params)
    }



    fun setupButtons(){
        this.setDimensionsAndGaps()
    }
}
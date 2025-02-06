package com.geng.sudoku.game

import EasyLineView
import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.SpannableString
import android.text.style.StyleSpan
import android.view.ViewTreeObserver
import android.widget.Button
import android.widget.RelativeLayout
import com.geng.sudoku.R
import com.geng.sudoku.SystemApplication

enum class  ButtonType{
    FIELD, NUMPAD
}


class PlayfieldAction(val buttonType: String, val row:Int, val col:Int)

class Playfield (private val activity: Activity) {

    private val color_sudokue_field = "#B2B8AA"
    private val color_sudokue_numpad = "#898C71"
    val color_sudokue_field_highligh_border = "#A8876A"

    private var width: Int = 0
    private var height: Int = 0
    private var button_gap: Int = 0
    private var block_gap: Int = 4
    private var button_gap_total = (button_gap*8)+(block_gap*2)
    private var button_width: Int = 0
    private var button_height: Int = 0

    private var line_vertical_1 = mutableListOf(0,0,0,0)
    private var line_vertical_2 = mutableListOf(0,0,0,0)
    private var line_horizontal_1 = mutableListOf(0,0,0,0)
    private var line_horizontal_2 = mutableListOf(0,0,0,0)

    private var max_y_sudoku_buttons = 0

    private fun getLayout(): RelativeLayout? {
        return activity.findViewById<RelativeLayout>(R.id.layout_game_main_view)
    }

    var highlighted: Pair<Int,Int> = Pair(-1,-1)
    var buttons: MutableList<MutableList<Button>> = mutableListOf()
    var numpad: MutableList<MutableList<Button>> = mutableListOf()
    var actions: MutableList<PlayfieldAction> = mutableListOf()
    var initialized:Boolean = false

    fun createSudokuLines(){
        val lineVertical1 = EasyLineView(activity).apply {
            coords = line_vertical_1
        }
        activity.findViewById<RelativeLayout>(R.id.game_line_vertical_1)
            .addView(lineVertical1, lineVertical1.layoutParams)


        val lineVertical2 = EasyLineView(activity).apply {
            coords = line_vertical_2
        }
        activity.findViewById<RelativeLayout>(R.id.game_line_vertical_2)
            .addView(lineVertical2, lineVertical2.layoutParams)

        val lineHorizontal1 = EasyLineView(activity).apply {
            coords = line_horizontal_1
        }
        activity.findViewById<RelativeLayout>(R.id.game_line_horizontal_1)
            .addView(lineHorizontal1, lineHorizontal1.layoutParams)

        val lineHorizontal2 = EasyLineView(activity).apply {
            coords = line_horizontal_2
        }
        activity.findViewById<RelativeLayout>(R.id.game_line_horizontal_2)
            .addView(lineHorizontal2, lineHorizontal2.layoutParams)



    }

    fun createButtons(){
        // create buttons
        var xGap = 0
        var yGap = 0
        for (x in 1..9){
            val buttonsOfLine:MutableList<Button> = mutableListOf()
            if (x==4){
                line_vertical_1[0] = (xGap + ((x-1)*button_width)) + (block_gap/2)
                line_vertical_1[2] = (xGap + ((x-1)*button_width)) + (block_gap/2)
            }
            if (x==7){
                line_vertical_2[0] = (xGap + ((x-1)*button_width)) + (block_gap/2)
                line_vertical_2[2] = (xGap + ((x-1)*button_width)) + (block_gap/2)
            }
            if (x in listOf(4,7)){
                xGap += block_gap
            } else {
                xGap += button_gap
            }
            if (x==9){
                line_horizontal_1[2] = (xGap + ((x)*button_width))
                line_horizontal_2[2] = (xGap + ((x)*button_width))
            }
            yGap = 0
            for (y in 1..9){
                if (y==4){
                    line_horizontal_1[1] = (yGap + ((y-1)*button_height)) + (block_gap/2)
                    line_horizontal_1[3] = (yGap + ((y-1)*button_height)) + (block_gap/2)
                }
                if (y==7){
                    line_horizontal_2[1] = (yGap + ((y-1)*button_height)) + (block_gap/2)
                    line_horizontal_2[3] = (yGap + ((y-1)*button_height)) + (block_gap/2)
                }

                if (y in listOf(4,7)){
                    yGap += block_gap
                } else {
                    yGap += button_gap
                }

                if (y==9){
                    line_vertical_1[3] = (yGap + ((y)*button_height))
                    line_vertical_2[3] = (yGap + ((y)*button_height))
                    max_y_sudoku_buttons = (yGap + ((y)*button_height))
                }
                val xPosition = xGap + ((x-1)*button_width)
                val yPosition = yGap + ((y-1)*button_height)
                val button = this.createButton(xPosition,yPosition, button_width, button_height , "", color_sudokue_field, ButtonType.FIELD, x-1, y-1)
                buttonsOfLine.add(button)
            }
            buttons.add(buttonsOfLine)
        }
    }

    fun createNumpad(){
        val start_y = max_y_sudoku_buttons + 40 //todo dynamically
        val numpad_button_width = ((height-start_y)/3) //todo max value
        val numpad_button_height = ((height-start_y)/3)
        val start_x = (width / 2) - ((numpad_button_width*3)/2)
        for (x in 1..3){
            val buttonsOfLine:MutableList<Button> = mutableListOf()
            for (y in 1..3){
                val x_position = start_x + ((x-1)*numpad_button_width)
                val y_position = start_y + ((y-1)*numpad_button_height)
                val text = (x+((y-1)*3)).toString()
                val button = this.createButton(x_position,y_position, numpad_button_width, numpad_button_height, text, color_sudokue_numpad ,ButtonType.NUMPAD, x-1, y-1)
                buttonsOfLine.add(button)
            }
            numpad.add(buttonsOfLine)
        }
    }


    private fun setDimensionsAndGaps(){
        val density: Float? = (SystemApplication.instance as SystemApplication).density
        val layout = this.getLayout()
        layout?.viewTreeObserver?.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
            override fun onGlobalLayout() {
                // Remove the listener to prevent multiple calls
                layout.viewTreeObserver.removeOnGlobalLayoutListener(this)

                if (density != null){
                    //height = (layout.height / density).toInt()
                    //width = (layout.width / density).toInt()
                    height = (layout.height ).toInt()
                    width = (layout.width ).toInt()

                    // remaining size for buttons
                    val remaining = width - button_gap_total
                    button_width = (remaining / 9).toInt()
                    button_height = button_width

                    createButtons()
                    createSudokuLines()
                    createNumpad()
                    initialized = true
                }

            }
        })
    }

    private fun createButton(
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        value: String,
        backgroundColor: String,
        buttonType: ButtonType,
        row: Int,
        col: Int
    ): Button {
        val buttonBackground = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(Color.parseColor(backgroundColor))
            setStroke(3, Color.BLACK)
            cornerRadius = 0f
        }

        val button = Button(activity).apply {
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 0, 0, 0)
            background = buttonBackground
            text = value
            layoutParams = RelativeLayout.LayoutParams(
                width,
                height
            ).apply {
                addRule(RelativeLayout.CENTER_IN_PARENT, RelativeLayout.TRUE)
            }
        }
        button.setTextColor(Color.parseColor("#000000"))
        button.textSize = 34f // todo dynamic


        val params = RelativeLayout.LayoutParams(width, height).apply {
            leftMargin = x // x position
            topMargin = y  // y position
        }

        button.setOnClickListener {
            actions.add(PlayfieldAction(buttonType.toString(), row, col))
            if ((SystemApplication.instance as SystemApplication).verbose) println("action.add: buttonType:$buttonType row:$row col:$col ")
        }

        this.getLayout()?.addView(button, params)
        return button
    }

    fun makeButtonStatic(button: Button, text:String){
        // remove on click listener
        button.setOnClickListener(null)
        button.textSize = 34f
        val spannableString = SpannableString(text)
        spannableString.setSpan(StyleSpan(Typeface.BOLD), 0, text.length, 0)
        spannableString.setSpan(StyleSpan(Typeface.ITALIC), 0, text.length, 0)
        button.text = spannableString
        button.setTextColor(Color.BLUE)
    }

    fun highlightButton(button: Button, row:Int, col:Int){
        // check if other field is highlighted and remove highlight firs
        val (hrow, hcol) = highlighted
        if (hrow!=-1 && hcol!=-1){
            val hButton = buttons[hrow][hcol]
            val hBorderStroke = 3
            val hCurrentBackground = hButton.background as GradientDrawable
            hCurrentBackground.setStroke(hBorderStroke, Color.BLACK)
            highlighted = Pair(-1,-1)

            // a already highlighted field is clicked
            if (hrow==row && hcol==col){
                return
            }
        }

        val borderStroke = 8
        val currentBackground = button.background as GradientDrawable
        currentBackground.setStroke(borderStroke, Color.RED)
        highlighted = Pair(row,col)

    }

    fun setupButtons(){
        this.setDimensionsAndGaps()
    }

    fun setNumber2HighlightedButton(value: String): Boolean {
        val (hrow, hcol) = highlighted
        if (hrow!=-1 && hcol!=-1){
            val hButton = buttons[hrow][hcol]
            hButton.text = value
            highlightButton(hButton, hrow, hcol)
            return true
        }
        return false
    }
}
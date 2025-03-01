package com.geng.sudoku.game

import EasyLineView
import android.R.attr.buttonStyle
import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.SpannableString
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.geng.sudoku.R
import com.geng.sudoku.SystemApplication


enum class ButtonType{
    FIELD, NUMPAD, REVERT, WIZARD
}

enum class AdditionalButtonType{
    REVERT, WIZARD
}


class PlayfieldAction(val buttonType: String, val row:Int, val col:Int)

class Playfield (val activity: Activity) {

    private val color_sudokue_numpad = "#898C71"
    val color_sudokue_field_highligh_border = "#A8876A"

    //private val styledContextFieldButton = ContextThemeWrapper(activity, R.style.FieldButton)
    //private val styledContextNumpadButton = ContextThemeWrapper(activity, R.style.NumpadButton)

    private var border_field_size: Int = 4

    private var width_offset: Int = 0
    private var width: Int = 0
    private var height: Int = 0
    private var button_gap: Int = 0
    private var block_gap: Int = 25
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
    private var revert: Button? = null
    private var wizard: Button? = null
    var actions: MutableList<PlayfieldAction> = mutableListOf()
    var initialized:Boolean = false
    var textFieldLevel: TextView? = null
    var textFieldMistakes: TextView? = null
    var textFieldTime: TextView? = null
    var textFieldOpen: TextView? = null

    fun setupButtons(){
        activity.runOnUiThread(Runnable {
            this.setDimensionsAndGaps()
        })
    }
    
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

                    var factor = 5f/8f
                    var calc_width = (height * factor).toInt()
                    var calc_height = (width / factor).toInt()

                    if (calc_width>width){
                        height = calc_height
                    } else {
                        width_offset = ((width-calc_width)/2).toInt()
                        width = calc_width

                    }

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

    fun createButtons(){
        // create buttons
        var xGap = 0
        var yGap = 0
        for (x in 1..9){
            val buttonsOfLine:MutableList<Button> = mutableListOf()
            if (x==4){
                line_vertical_1[0] = width_offset + (xGap + ((x-1)*button_width)) + (block_gap/2)
                line_vertical_1[2] = width_offset + (xGap + ((x-1)*button_width)) + (block_gap/2)
            }
            if (x==7){
                line_vertical_2[0] = width_offset + (xGap + ((x-1)*button_width)) + (block_gap/2)
                line_vertical_2[2] = width_offset + (xGap + ((x-1)*button_width)) + (block_gap/2)
            }
            if (x in listOf(4,7)){
                xGap += block_gap
            } else {
                xGap += button_gap
            }
            if (x==9){
                line_horizontal_1[0] = width_offset
                line_horizontal_2[0] = width_offset
                line_horizontal_1[2] = width_offset + (xGap + ((x)*button_width))
                line_horizontal_2[2] = width_offset + (xGap + ((x)*button_width))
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
                val xPosition = width_offset + (xGap + ((x-1)*button_width))
                val yPosition = yGap + ((y-1)*button_height)
                val button = this.createButton(xPosition,yPosition, button_width, button_height , "", R.color.sudoku_field, ButtonType.FIELD, x-1, y-1, borderSize = 3)
                buttonsOfLine.add(button)
            }
            buttons.add(buttonsOfLine)
        }
    }


    fun createNumpad(){
        val color = R.color.sudoku_field
        val wizardcolor = R.color.sudoku_wizard
        val start_y = max_y_sudoku_buttons + 40 //todo dynamically
        val numpad_button_width = ((height-start_y)/3) //todo max value
        val numpad_button_height = ((height-start_y)/3)
        val gap = (numpad_button_width/20).toInt()
        val gapped_numpad_button_width = numpad_button_width - (gap*2)
        val gapped_numpad_button_height = numpad_button_height - (gap*2)
        val start_x = width_offset + ((width / 2) - ((numpad_button_width*3)/2))
        for (x in 1..3){
            val buttonsOfLine:MutableList<Button> = mutableListOf()
            for (y in 1..3){
                val x_position = start_x + ((x-1)*numpad_button_width) + gap
                val y_position = start_y + ((y-1)*numpad_button_height) + gap
                

                if (y==1 && x==1){
                    val end_x = x_position
                    createAdditionlButton(AdditionalButtonType.REVERT, color, y_position, width_offset, end_x, gapped_numpad_button_height )
                }

                if (y==3 && x==1){
                    val end_x = x_position
                    createAdditionlButton(AdditionalButtonType.WIZARD, color, y_position, width_offset, end_x, gapped_numpad_button_height )
                }

                if (y==3 && x==3){
                    val meta_start_x = x_position + gapped_numpad_button_width + gap
                    val meta_start_y = start_y + gap
                    val meta_end_x = width_offset + width + width_offset
                    val meta_height = (y_position+gapped_numpad_button_height)-meta_start_y
                    createMetadataField(meta_start_x, meta_start_y, meta_end_x, meta_height, color)
                }

                val text = (x+((y-1)*3)).toString()
                val button = this.createButton(x_position,y_position, gapped_numpad_button_width, gapped_numpad_button_height, text, color ,ButtonType.NUMPAD, x-1, y-1, 10f, borderSize = 0)
                buttonsOfLine.add(button)
            }
            numpad.add(buttonsOfLine)
        }


    }

    fun updateMetadata(durationFormatted: String, totalOpenFields: String, errorCounter: String) {
        textFieldTime?.let { textfieldUpdateText(it, durationFormatted) }
        textFieldOpen?.let { textfieldUpdateText(it, totalOpenFields) }
        textFieldMistakes?.let { textfieldUpdateText(it, errorCounter) }
    }

    private fun createMetadataField(
        metaStartX: Int,
        metaStartY: Int,
        metaEndX: Int,
        height: Int,
        backgroundColor: Int
    ) {
        var width = metaEndX-metaStartX
        width = ((width)*0.8f).toInt()

        val linearLayout = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                RelativeLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 16f // Rounded edges
            setColor(ContextCompat.getColor(activity, backgroundColor))
        }
        linearLayout.background = background

        val params = RelativeLayout.LayoutParams(width, height).apply {
            leftMargin = metaEndX-width // x position
            topMargin = metaStartY  // y position
        }

        var spacerSize = 15
        var textSizeLabel = 10f
        var textsizeValue = 12f
        var withSpacer = true
        if (height < 300){
            textSizeLabel = 0f
            textsizeValue = 0f
            withSpacer = false
            spacerSize = 3
        }

        // Schwierigkeit
        linearLayout.addView(createVerticalSpacer(activity, 2))
        linearLayout.addView(createTextfield(activity, activity.getString(R.string.text_meta_level), false, width, 10f))
        textFieldLevel = createTextfield(activity, "", true, width)
        linearLayout.addView(textFieldLevel)
        linearLayout.addView(createVerticalSpacer(activity, spacerSize))
        // Fehler
        linearLayout.addView(createTextfield(activity, activity.getString(R.string.text_meta_mistakes), false, width, 10f))
        textFieldMistakes = createTextfield(activity, "0", true, width)
        linearLayout.addView(textFieldMistakes)
        linearLayout.addView(createVerticalSpacer(activity, spacerSize))


        // Remaining
        linearLayout.addView(createTextfield(activity, activity.getString(R.string.text_meta_open), false, width, textSizeLabel))
        textFieldOpen = createTextfield(activity, "0", true, width, textsizeValue)
        linearLayout.addView(textFieldOpen)
        if (withSpacer){
            linearLayout.addView(createVerticalSpacer(activity, spacerSize))
        }

        // Time
        linearLayout.addView(createTextfield(activity, activity.getString(R.string.text_meta_time), false, width, 10f))
        textFieldTime = createTextfield(activity, "00:00", true, width)
        linearLayout.addView(textFieldTime)

        this.getLayout()?.addView(linearLayout, params)
    }

    fun createAdditionlButton(type: AdditionalButtonType, color:Int, start_y: Int, start_x: Int, end_x: Int, height: Int) {
        val width = end_x-start_x
        val button_width = ((width)*0.8f).toInt()
        val button_height = height
        val x_position = start_x //((width-button_width)/2).toInt()
        val y_position = start_y

        var icon = R.drawable.revert
        var button = revert
        var buttonType = ButtonType.REVERT

        if (type.compareTo(AdditionalButtonType.WIZARD)==0){
            icon = R.drawable.wizard
            button = wizard
            buttonType = ButtonType.WIZARD
        }

        val newButton = this.createButton(x_position,y_position, button_width, button_height, "", color ,buttonType, 0, 0, 10f, borderSize = 0)
        val drawable: Drawable? = ContextCompat.getDrawable(activity, icon)
        drawable?.setBounds(0, 0, button_width, button_height)
        newButton.setCompoundDrawables(drawable, null, null, null)
        newButton.compoundDrawablePadding = 0
        newButton.setPadding(0, 0, 0, 0)
        newButton.gravity = Gravity.CENTER
        // newButton.apply{context.setTheme(R.style.NumpadButton)}
        // newButton.setTextAppearance(R.style.FieldButton)
        button = newButton
    }




    private fun createButton(
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        value: String,
        backgroundColor: Int,
        buttonType: ButtonType,
        row: Int,
        col: Int,
        radius: Float=0f,
        borderSize: Int=3
    ): Button {
        val buttonBackground = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(ContextCompat.getColor(activity, backgroundColor))
            setStroke(borderSize, ContextCompat.getColor(activity, R.color.border_field))
            cornerRadius = radius
        }

        val button = Button(ContextThemeWrapper(activity, R.style.FieldButton)).apply {
            //setTypeface(null, Typeface.BOLD)
            setPadding(0, -10, 0, 0)
            background = buttonBackground
            text = value
            gravity = Gravity.CENTER
            minHeight = 0
            minWidth = 0
            //gravity = Gravity.CENTER_VERTICAL or Gravity.CENTER_HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.CENTER
                setMargins(0, 0, 0, 0)
            }
        }
        button.setTextColor(ContextCompat.getColor(activity, R.color.text_set))
        //button.textSize = 34f // todo dynamic


        // button.apply{context.setTheme(R.style.FieldButton)}
        //button.setTextAppearance(R.style.FieldButton)

        //setTypeface(null, if(isBold) Typeface.BOLD else Typeface.NORMAL)
        //layoutParams = LinearLayout.LayoutParams(width, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
        //    setMargins(2, 2, 2, 2)
        //}


        val params = RelativeLayout.LayoutParams(width, height).apply {
            leftMargin = x // x position
            topMargin = y  // y position
        }

        button.setOnClickListener {
            if((buttonType.compareTo(ButtonType.NUMPAD)==0 && isHighlighted()) ){
                actions.add(PlayfieldAction(buttonType.toString(), row, col))
                if ((SystemApplication.instance as SystemApplication).verbose) println("action.add: buttonType:$buttonType row:$row col:$col ")
            }

            if(buttonType.compareTo(ButtonType.FIELD)==0 && button.text == ""){
                actions.add(PlayfieldAction(buttonType.toString(), row, col))
                if ((SystemApplication.instance as SystemApplication).verbose) println("action.add: buttonType:$buttonType row:$row col:$col ")
            }

            if(buttonType.compareTo(ButtonType.FIELD)==0 && button.text != ""){
                actions.add(PlayfieldAction(buttonType.toString(), row, col))
                if ((SystemApplication.instance as SystemApplication).verbose) println("action.add: buttonType:$buttonType row:$row col:$col ")
            }

            if(buttonType.compareTo(ButtonType.REVERT)==0){
                actions.add(PlayfieldAction(buttonType.toString(), row, col))
                if ((SystemApplication.instance as SystemApplication).verbose) println("action.add: buttonType:$buttonType row:$row col:$col ")
            }

            if(buttonType.compareTo(ButtonType.WIZARD)==0){
                actions.add(PlayfieldAction(buttonType.toString(), row, col))
                if ((SystemApplication.instance as SystemApplication).verbose) println("action.add: buttonType:$buttonType row:$row col:$col ")
            }
        }

        this.getLayout()?.addView(button, params)
        return button
    }

    fun getRowOfNumber(number:Int): Int {
        return if (number in listOf(1,4,7)) 0
        else if (number in listOf(2,5,8)) 1
        else 2
    }

    fun getColOfNumber(number:Int): Int {
        return if (number in listOf(1,2,3)) 0
        else if (number in listOf(4,5,6)) 1
        else 2
    }

    fun makeButtonStatic(button: Button, text:String){
        // remove on click listener
        button.setOnClickListener(null)
        button.textSize = 34f
        val spannableString = SpannableString(text)
        //spannableString.setSpan(StyleSpan(Typeface.BOLD), 0, text.length, 0)
        //spannableString.setSpan(StyleSpan(Typeface.ITALIC), 0, text.length, 0)
        button.text = spannableString
        button.setTextColor(ContextCompat.getColor(activity, R.color.text_inital))
    }

    fun crossColor(row:Int, col:Int, plus:Boolean){
        val groups = mapOf("1" to listOf(0, 1, 2), "2" to listOf(3, 4, 5), "3" to listOf(6, 7, 8))
        var xgroup = listOf<Int>()
        var ygroup = listOf<Int>()

        groups.forEach { key, range ->
            if (row in range){
                xgroup = range
            }
            if (col in range){
                ygroup = range
            }
        }


        val selectedCenterSettings = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(ContextCompat.getColor(activity, R.color.sudoku_highlighted_center))
            setStroke(0, ContextCompat.getColor(activity, R.color.border_field))
        }

        val selectedOtherSettings = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(ContextCompat.getColor(activity, R.color.sudoku_highlighted))
            setStroke(border_field_size, ContextCompat.getColor(activity, R.color.border_field))
        }

        val notSelectedSettings = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(ContextCompat.getColor(activity, R.color.sudoku_field))
            setStroke(border_field_size, ContextCompat.getColor(activity, R.color.border_field))
            //cornerRadius = 8f // Corner radius
        }

        var center = notSelectedSettings
        var other = notSelectedSettings
        if (plus) {
            center = selectedCenterSettings
            other = selectedOtherSettings
        }

        // selected Field
        buttons[row][col].background = center

        // vertical Fields
        for (y in 0..8){
            if (y != col){
                buttons[row][y].background = other
            }
        }

        // horizontal Fields
        for (x in 0..8){
            if (x != row){
                buttons[x][col].background = other
            }
        }

        // other 3x3
        for (x in xgroup){
            for (y in ygroup){
                if (x != row && y != col){
                    buttons[x][y].background = other
                }
            }
        }

    }

    fun highlightButton(button: Button, row:Int, col:Int){
        // check if other field is highlighted and remove highlight first
        val (hrow, hcol) = highlighted
        if (hrow!=-1 && hcol!=-1){
            highlighted = Pair(-1,-1)
            crossColor(hrow, hcol,false)

            // a already highlighted field is clicked
            if (hrow==row && hcol==col){
                return
            }
        }
        highlighted = Pair(row,col)
        crossColor(row, col, true)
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

    fun isHighlighted(): Boolean {
        val (hrow, hcol) = highlighted
        if (hrow!=-1 && hcol!=-1){
            return true
        }
        return false
    }

    fun setWizardField(row:Int, col:Int, value:Int){
        val button = buttons[row][col]
        //button.setOnClickListener(null)
        button.textSize = 34f
        button.text = value.toString()
        button.setTextColor(ContextCompat.getColor(activity, R.color.sudoku_wizard))
    }

    fun setErrors(errors: MutableList<Pair<Int, Int>>) {
        for ((row,col) in errors){
            // keep the existing background color
            val backgroundColor = (buttons[row][col].background as? GradientDrawable)?.color?.defaultColor ?: 0xFFFFFF

            val errorSettings = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(backgroundColor)
                setStroke(8, Color.RED)
            }

            buttons[row][col].background = errorSettings
        }
    }

    fun removeErrors() {
        val regularSettings = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(ContextCompat.getColor(activity, R.color.sudoku_field))
            setStroke(border_field_size, ContextCompat.getColor(activity, R.color.border_field))
        }
        for (row in 0 until 9) {
            for (col in 0 until 9) {
                buttons[row][col].background = regularSettings
            }
        }
    }

    fun helpNotActivated(){
        activity.runOnUiThread(Runnable {
            val builder = AlertDialog.Builder(activity)
            var dialog: AlertDialog? = null

            val layout = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = ViewGroup.LayoutParams(200, 100)
                gravity = Gravity.CENTER
            }
            val background: Drawable? = ContextCompat.getDrawable(activity, R.drawable.finish_dialog_background)
            layout.background = background

            val textView = TextView(activity).apply {
                text = activity.getString(R.string.text_dialog_nohelp)
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            textView.setTextColor(Color.BLACK)
            layout.addView(textView)

            val okButton = Button(activity).apply {
                text = activity.getString(R.string.text_btn_finish)
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            okButton.setOnClickListener {
                val backButton: ImageButton = activity.findViewById(R.id.btn_back)
                dialog?.dismiss()
            }
            val okButtonLayout = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(ContextCompat.getColor(activity,  R.color.game_green))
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

    fun finish() {
        activity.runOnUiThread(Runnable {
            val builder = AlertDialog.Builder(activity)
            var dialog: AlertDialog? = null

            val layout = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = ViewGroup.LayoutParams(200, 100)
                gravity = Gravity.CENTER
            }
            val background: Drawable? = ContextCompat.getDrawable(activity, R.drawable.finish_dialog_background)
            layout.background = background

            val textView = TextView(activity).apply {
                text = activity.getString(R.string.text_dialog_finish)
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            textView.setTextColor(Color.BLACK)
            layout.addView(textView)

            val okButton = Button(activity).apply {
                text = activity.getString(R.string.text_btn_finish)
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            okButton.setOnClickListener {
                val backButton: ImageButton = activity.findViewById(R.id.btn_back)
                backButton.performClick()
                dialog?.dismiss()
            }
            val okButtonLayout = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(ContextCompat.getColor(activity,  R.color.game_green))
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
package com.geng.sudoku.helper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.widget.RelativeLayout

fun getBitmapFromAssets(context: Context, fileName: String): Bitmap {
    val assetManager = context.assets
    val inputStream = assetManager.open(fileName)
    return BitmapFactory.decodeStream(inputStream)
}

class Initalisation {
    companion object{
        fun init_everything(context: Context){
            // Background Image
            val background = getBitmapFromAssets(context, "background.png")
            val rootLayout = findViewById<RelativeLayout>(R.id.root_layout)
            val drawable = BitmapDrawable(resources, background)
            rootLayout.background = drawable
        }
    }
}
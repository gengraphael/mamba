package com.geng.sudoku.helper

import android.app.Activity
import android.widget.ImageButton
import com.geng.sudoku.R

class ManagerNoAdds(private val activity: Activity) {

    fun noadds_page(manager: Manager){
        activity.setContentView(R.layout.noadds_page)

        // listener back button
        val btn_back: ImageButton = activity.findViewById(R.id.btn_back)
        btn_back.setOnClickListener {
            manager.main_page()
        }
    }
}
package com.geng.sudoku.helper

import android.app.Activity
import android.content.Context
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageButton
import android.widget.Spinner
import com.geng.sudoku.R

class Manager(private val activity: Activity) {
    fun main_page(){
        // main page
        activity.setContentView(R.layout.main_page)

        // listener settings button
        val btn_settings: Button = activity.findViewById(R.id.btn_settings)
        btn_settings.setOnClickListener {
            this.settings_page()
        }

        // listener noadds button
        val btn_noadds: Button = activity.findViewById(R.id.btn_noadds)
        btn_noadds.setOnClickListener {
            this.noadds_page()
        }
    }

    fun settings_page(){
        // settings page
        activity.setContentView(R.layout.settings_page)

        // listener back button
        val btn_back: ImageButton = activity.findViewById(R.id.btn_back)
        btn_back.setOnClickListener {
            this.main_page()
        }

        // setup language spinner
        val language_spinner: Spinner = activity.findViewById(R.id.language_spinner)
        ArrayAdapter.createFromResource(
            activity,
            R.array.languages_array,
            R.layout.language_spinner_item
        ).also { adapter ->
            // Specify the layout to use when the list of choices appears.
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            // Apply the adapter to the spinner.
            language_spinner.adapter = adapter
        }
    }

    fun noadds_page(){
        // settings page
        activity.setContentView(R.layout.noadds_page)

        // listener back button
        val btn_back: ImageButton = activity.findViewById(R.id.btn_back)
        btn_back.setOnClickListener {
            this.main_page()
        }
    }

}
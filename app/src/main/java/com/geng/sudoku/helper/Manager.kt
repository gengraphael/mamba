package com.geng.sudoku.helper

import android.app.Activity
import android.content.Context
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageButton
import android.widget.Spinner
import com.geng.sudoku.R
import com.geng.sudoku.helper.ConfigMainHelper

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


        language_spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View, position: Int, id: Long) {
                val selectedlanguageBySpinner = parent.getItemAtPosition(position).toString()
                if (ConfigMainHelper().hasContext()){
                    val config: ConfigMain? = ConfigMainHelper().read()
                    if (config != null) {
                        println("Config language_selected: ${config.language_selected}")
                    }
                    val new_config = config?.copy(language_selected = selectedlanguageBySpinner)
                    if (new_config != null) {
                        ConfigMainHelper().write(new_config)
                        val config2: ConfigMain? = ConfigMainHelper().read()
                        println("HI")
                    }
                    println("Ausgewählt: $selectedlanguageBySpinner")
                }


            }

            override fun onNothingSelected(parent: AdapterView<*>) {
                println("Nichts ausgewählt")
            }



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
package com.geng.sudoku.helper

import android.app.Activity
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageButton
import android.widget.Spinner
import com.geng.sudoku.R

class ManagerSettings(private val activity: Activity){

    fun settings_page(manager: Manager){
        // settings page
        activity.setContentView(R.layout.settings_page)

        // listener back button
        val btn_back: ImageButton = activity.findViewById(R.id.btn_back)
        btn_back.setOnClickListener {
            manager.main_page()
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
                println("Config - language_selected: $selectedlanguageBySpinner")
                ConfigMainHelper().write_language_selected(selectedlanguageBySpinner)
                LanguageHelper().changeLanguage(selectedlanguageBySpinner)
            }

            override fun onNothingSelected(parent: AdapterView<*>) {
                println("Nichts ausgewählt")
            }



        }
    }
}
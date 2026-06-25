package com.geng.mamba.helper

import android.app.Activity
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageButton
import android.widget.Spinner
import android.widget.ToggleButton
import com.geng.mamba.R
import com.geng.mamba.isAdfree


class ManagerSettings(private val activity: Activity){

    /**
     * Baut die Einstellungsseite mit Sprache, Schwierigkeit und Werbefrei-Schalter auf.
     */
    fun settingsPage(manager: Manager){
        // init Language
        ConfigMainHelper().readLanguage(activity)?.let { LanguageHelper().changeLanguage(it) }

        // settings page
        activity.setContentView(R.layout.settings_page)
        DoodleStyle.applyToTree(activity.window.decorView)

        // listener back button
        val btn_back: ImageButton = activity.findViewById(R.id.btn_back)
        btn_back.setOnClickListener {
            manager.mainPage()
        }

        // ------------------------------------
        // setup language spinner
        // ------------------------------------
        val adapter = ArrayAdapter.createFromResource(
            activity,
            R.array.languages_array,
            R.layout.language_spinner_item)
        val language_spinner: Spinner = activity.findViewById(R.id.language_spinner)

        adapter.also { adapter ->
            // Specify the layout to use when the list of choices appears.
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            // Apply the adapter to the spinner.
            language_spinner.adapter = adapter
        }
        language_spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            /**
             * Speichert eine neue Sprache und aktualisiert die App-Konfiguration.
             */
            override fun onItemSelected(parent: AdapterView<*>, view: View, position: Int, id: Long) {
                val selectedlanguageBySpinner = parent.getItemAtPosition(position).toString()
                ConfigMainHelper().writeLanguage(activity, selectedlanguageBySpinner)
                LanguageHelper().changeLanguage(selectedlanguageBySpinner)
                ConfigMainHelper().readLanguage(activity)?.let { LanguageHelper().changeLanguage(it) }
            }

            /**
             * Protokolliert, wenn keine Sprache ausgewaehlt ist.
             */
            override fun onNothingSelected(parent: AdapterView<*>) {
                println("Nichts ausgewählt")
            }
        }

        val selectedLanguage = ConfigMainHelper().readLanguage(activity)
        val position = adapter.getPosition(selectedLanguage)
        language_spinner.setSelection(position)

        // ------------------------------------
        // setup difficulty spinner
        // ------------------------------------
        val difficultyAdapter = ArrayAdapter.createFromResource(
            activity,
            R.array.difficulties_array,
            R.layout.language_spinner_item)
        val difficultySpinner: Spinner = activity.findViewById(R.id.difficulty_spinner)

        difficultyAdapter.also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            difficultySpinner.adapter = adapter
        }
        difficultySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            /**
             * Speichert eine neue Schwierigkeit und aktualisiert das Flaechenziel.
             */
            override fun onItemSelected(parent: AdapterView<*>, view: View, position: Int, id: Long) {
                val selectedDifficulty = parent.getItemAtPosition(position).toString()
                ConfigMainHelper().writeDifficulty(activity, selectedDifficulty)
                Masterdata.occupiedAreaGoal = ConfigMainHelper().occupiedAreaGoalForDifficulty(selectedDifficulty)
            }

            /**
             * Protokolliert, wenn keine Schwierigkeit ausgewaehlt ist.
             */
            override fun onNothingSelected(parent: AdapterView<*>) {
                println("Nichts ausgewählt")
            }
        }

        val selectedDifficulty = ConfigMainHelper().readDifficulty(activity)
        val difficultyPosition = difficultyAdapter.getPosition(selectedDifficulty)
        if (difficultyPosition >= 0) {
            difficultySpinner.setSelection(difficultyPosition)
        }

        // ------------------------------------
        // setup addfree button
        // ------------------------------------
        val addfreeButton: ToggleButton = activity.findViewById(R.id.btn_addfree)
        addfreeButton.setOnCheckedChangeListener { compoundButton, isChecked ->
            if(isChecked){
                isAdfree = true
            }else {
                isAdfree = false
            }
        }
        addfreeButton.isChecked = isAdfree
    }

}

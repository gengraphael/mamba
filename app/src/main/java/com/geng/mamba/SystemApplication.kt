package com.geng.mamba

import android.app.Application
import android.content.Context
import com.geng.mamba.helper.Masterdata


class SystemApplication : Application() {
    var context: Context? = null
    var density: Float? = null
    var verbose: Boolean = true
    var continueGame: Boolean = false

    var textsizes: Map<String, Float> = mapOf(
        "en_mainpage" to 40f,
        "en_newgamepage" to 40f,
        "de_mainpage" to 37f,
        "de_newgamepage" to 37f,
        "fr_mainpage" to 37f,
        "fr_newgamepage" to 37f,
        "es_mainpage" to 35f,
        "es_newgamepage" to 32f,
    )


    /**
     * Speichert die Application-Instanz fuer globale App-Helfer.
     */
    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        var instance: SystemApplication? = null
            private set
    }
}

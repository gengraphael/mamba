package com.geng.sudoku

import android.app.Application
import android.content.Context


class SystemApplication : Application() {
    var context: Context? = null
    var density: Float? = null
    var verbose: Boolean = true
    var continueGame: Boolean = false

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        var instance: SystemApplication? = null
            private set
    }
}
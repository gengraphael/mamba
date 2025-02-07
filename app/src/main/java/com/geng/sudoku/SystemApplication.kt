package com.geng.sudoku

import android.app.Application
import android.content.Context
import com.geng.sudoku.helper.ConfigMain
import com.geng.sudoku.helper.ConfigMainHelper


class SystemApplication : Application() {
    var context: Context? = null
    var density: Float? = null
    var config: ConfigMain? =  null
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
package com.roohu.ludonight

import android.app.Application

class LudoApp : Application() {
    lateinit var prefs: Prefs
        private set
    lateinit var fx: Fx
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        fx = Fx(this, prefs)
    }
}

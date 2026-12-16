package com.okra.ota

import android.app.Application

class OtaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        INSTANCE = this
    }
    companion object {
        lateinit var INSTANCE: OtaApp
            private set
    }
}

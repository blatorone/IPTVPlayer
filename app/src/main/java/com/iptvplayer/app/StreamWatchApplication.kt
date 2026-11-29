package com.iptvplayer.app

import com.iptvplayer.shared.data.*

import com.iptvplayer.shared.ui.*

import android.app.Application

class StreamWatchApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppDiagnostics.install(this)
    }
}

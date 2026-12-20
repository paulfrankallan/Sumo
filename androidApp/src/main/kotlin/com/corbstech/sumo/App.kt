package com.corbstech.sumo

import android.app.Application
import com.google.firebase.analytics.FirebaseAnalytics
import org.koin.android.ext.koin.androidContext
import platform.di.initKoin

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseAnalytics.getInstance(this)
        initKoin {
            androidContext(this@App)
        }
    }
}

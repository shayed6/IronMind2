package com.ironmind.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class IronMindApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Initialize local-only application context
    }
}

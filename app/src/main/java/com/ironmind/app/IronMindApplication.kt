package com.ironmind.app

import android.app.Application
import com.ironmind.app.util.IronAdManager
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class IronMindApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Initialize AdMob RequestConfiguration (Content rating G, sensitive categories blocked)
        IronAdManager.configureRequestConfiguration()
    }
}

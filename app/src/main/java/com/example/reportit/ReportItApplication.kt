package com.example.reportit

import android.app.Application
import android.content.Context
import com.example.reportit.data.local.LocalCacheManager
import com.example.reportit.data.local.ThemePreferences
import com.example.reportit.util.NetworkMonitor

class ReportItApplication : Application() {

    companion object {
        lateinit var appContext: Context
            private set
    }

    lateinit var networkMonitor: NetworkMonitor
        private set

    override fun onCreate() {
        super.onCreate()
        appContext = applicationContext
        LocalCacheManager.init(this)
        ThemePreferences.init(this)
        networkMonitor = NetworkMonitor(applicationContext)
    }
}
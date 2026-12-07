package com.example.reportit

import android.app.Application
import android.content.Context
import com.example.reportit.data.local.LocalCacheManager

class ReportItApplication : Application() {

    companion object {
        lateinit var appContext: Context
            private set
    }

    override fun onCreate() {
        super.onCreate()
        appContext = applicationContext
        LocalCacheManager.init(this)
    }
}
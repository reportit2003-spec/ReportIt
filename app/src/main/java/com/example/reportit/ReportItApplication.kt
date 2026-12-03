package com.example.reportit

import android.app.Application
import com.example.reportit.data.local.LocalCacheManager

class ReportItApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        LocalCacheManager.init(this)
    }
}

package com.example

import android.app.Application
import com.example.openshelf.core.HardwareProfile
import com.example.openshelf.data.CrashLogStore

class BoooqdApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLogStore.install(this)
        HardwareProfile.init(this)
    }
}

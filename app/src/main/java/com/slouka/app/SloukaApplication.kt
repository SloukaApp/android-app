package com.slouka.app

import android.app.Application
import com.slouka.app.settings.AppLanguagePreferences
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class SloukaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLanguagePreferences.migrate(this)
    }
}

package com.slouka.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.slouka.app.settings.AppLanguagePreferences
import com.slouka.app.settings.AppSettingsPreferences
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class SloukaApplication : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(this.workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        AppSettingsPreferences.migrate(this)
        AppLanguagePreferences.migrate(this)
    }
}

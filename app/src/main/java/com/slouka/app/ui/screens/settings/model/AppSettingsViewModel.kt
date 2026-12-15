package com.slouka.app.ui.screens.settings.model

import androidx.lifecycle.ViewModel
import com.slouka.app.settings.AppLanguage
import com.slouka.app.settings.AppSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class AppSettingsViewModel @Inject constructor(
    private val repository: AppSettingsRepository
) : ViewModel() {
    val settings = this.repository.settings

    fun setDynamicFlameEnabled(enabled: Boolean) = this.repository.setDynamicFlameEnabled(enabled)

    fun setAnimateFlameChanges(enabled: Boolean) = this.repository.setAnimateFlameChanges(enabled)

    fun setLanguage(language: AppLanguage) = this.repository.setLanguage(language)
}

package com.slouka.app.settings

data class AppSettings(
    val animationsEnabled: Boolean = true,
    val dynamicFlameEnabled: Boolean = true,
    val animateFlameChanges: Boolean = true,
    val language: AppLanguage = AppLanguage.SYSTEM
)

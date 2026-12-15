package com.slouka.app.ui.screens.home.model

data class StreakViewState(
    val days: Int = 0,
    val activeToday: Boolean = false,
    val previousDays: Int? = null,
    val timezone: String? = null
)

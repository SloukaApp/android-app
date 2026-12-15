package com.slouka.app.stats

internal data class ActivityCalendar(
    val today: String,
    val timezone: String,
    val activeDates: Set<String>
)

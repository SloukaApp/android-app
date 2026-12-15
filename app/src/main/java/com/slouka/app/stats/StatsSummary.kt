package com.slouka.app.stats

internal data class StatsSummary(
    val streak: StreakSnapshot,
    val bestStreak: Int,
    val reviewsThisWeek: Int,
    val reviewsThisMonth: Int
)

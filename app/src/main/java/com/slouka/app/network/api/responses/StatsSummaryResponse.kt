package com.slouka.app.network.api.responses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class StatsSummaryResponse(
    @SerialName("current_streak")
    val days: Int,
    @SerialName("active_today")
    val activeToday: Boolean,
    val today: String,
    val timezone: String,
    @SerialName("best_streak")
    val bestStreak: Int,
    @SerialName("reviews_this_week")
    val reviewsThisWeek: Int,
    @SerialName("reviews_this_month")
    val reviewsThisMonth: Int
)

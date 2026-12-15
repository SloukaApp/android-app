package com.slouka.app.network.api.responses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class CurrentStreakResponse(
    @SerialName("current_streak")
    val days: Int,
    @SerialName("active_today")
    val activeToday: Boolean,
    val today: String,
    val timezone: String
)

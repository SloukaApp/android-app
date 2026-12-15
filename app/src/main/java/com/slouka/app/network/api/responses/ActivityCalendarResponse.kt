package com.slouka.app.network.api.responses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ActivityCalendarResponse(
    val year: Int,
    val month: Int,
    val today: String,
    val timezone: String,
    @SerialName("active_dates")
    val activeDates: List<String>
)

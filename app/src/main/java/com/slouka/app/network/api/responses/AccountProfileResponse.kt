package com.slouka.app.network.api.responses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class AccountProfileResponse(
    val id: String,
    val timezone: String? = null,
    @SerialName("reminder_time")
    val reminderTime: String? = null
)

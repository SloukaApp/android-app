package com.slouka.app.network.api.requests

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class UpdateReminderTimeRequest(
    @SerialName("reminder_time")
    val reminderTime: String
)

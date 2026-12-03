package com.slouka.app.network.api.requests

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class PracticeAnswerRequest(
    @SerialName("session_card_id")
    val sessionCardId: String,
    @SerialName("event_id")
    val eventId: String,
    val grade: Int
)

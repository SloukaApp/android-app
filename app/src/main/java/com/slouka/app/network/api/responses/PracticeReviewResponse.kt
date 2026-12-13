package com.slouka.app.network.api.responses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class PracticeReviewResponse(
    @SerialName("ef")
    val easeFactor: String,
    val interval: Int,
    val repetitions: Int,
    @SerialName("is_new")
    val isNew: Boolean,
    @SerialName("next_review_at")
    val nextReviewAt: String?,
    @SerialName("learned_at")
    val learnedAt: String?,
    @SerialName("event_id")
    val eventId: String,
    @SerialName("session_card_id")
    val sessionCardId: String,
    @SerialName("accepted_at")
    val acceptedAt: String,
    val grade: Int
)

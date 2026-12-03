package com.slouka.app.network.api.responses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class DeckCardListItemResponse(
    val id: String,
    val word: String,
    @SerialName("is_new")
    val isNew: Boolean,
    @SerialName("ef")
    val easeFactor: String? = null,
    val interval: Int? = null,
    val repetitions: Int? = null,
    @SerialName("next_review_at")
    val nextReviewAt: String? = null,
    @SerialName("learned_at")
    val learnedAt: String? = null
)

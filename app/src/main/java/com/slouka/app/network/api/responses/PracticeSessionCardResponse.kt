package com.slouka.app.network.api.responses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class PracticeSessionCardResponse(
    val id: String,
    @SerialName("original_card_id")
    val originalCardId: String,
    @SerialName("card_id")
    val cardId: String?,
    val position: Int,
    val grade: Int?,
    val content: PracticeCardContentResponse? = null
)

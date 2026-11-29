package com.slouka.app.network.api.responses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class DeckCardDetailsResponse(
    val id: String,
    val word: String,
    @SerialName("is_new")
    val isNew: Boolean,
    val meanings: List<DeckCardMeaningResponse>,
    val note: String?
)

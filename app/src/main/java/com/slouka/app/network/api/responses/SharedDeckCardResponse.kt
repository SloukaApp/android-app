package com.slouka.app.network.api.responses

import kotlinx.serialization.Serializable

@Serializable
internal data class SharedDeckCardResponse(
    val id: String,
    val word: String,
    val meanings: List<DeckCardMeaningResponse>
)

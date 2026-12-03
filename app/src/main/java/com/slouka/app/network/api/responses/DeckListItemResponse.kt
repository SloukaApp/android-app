package com.slouka.app.network.api.responses

import com.slouka.app.decks.DeckVisibility
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class DeckListItemResponse(
    val id: String,
    val name: String,
    val visibility: DeckVisibility,
    @SerialName("card_counts")
    val cardCounts: CardCountsResponse
)

package com.slouka.app.network.api.responses

import com.slouka.app.decks.DeckVisibility
import kotlinx.serialization.Serializable

@Serializable
internal data class DeckResponse(
    val id: String,
    val name: String,
    val visibility: DeckVisibility
)

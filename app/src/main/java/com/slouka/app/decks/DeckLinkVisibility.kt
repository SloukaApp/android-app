package com.slouka.app.decks

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class DeckLinkVisibility(val deckVisibility: DeckVisibility) {
    @SerialName("private")
    PRIVATE(DeckVisibility.PRIVATE),

    @SerialName("by_link")
    BY_LINK(DeckVisibility.BY_LINK)
}

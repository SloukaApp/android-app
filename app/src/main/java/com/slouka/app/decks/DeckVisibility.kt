package com.slouka.app.decks

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class DeckVisibility {
    @SerialName("private")
    PRIVATE,

    @SerialName("by_link")
    BY_LINK,

    @SerialName("public")
    PUBLIC
}

package com.slouka.app.decks

data class DeckCloneResult(
    val id: String,
    val name: String,
    val visibility: DeckVisibility,
    val refreshError: Exception? = null,
    val cachedDeck: Deck? = null
)

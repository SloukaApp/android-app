package com.slouka.app.decks

data class Deck(
    val id: String,
    val name: String,
    val visibility: DeckVisibility,
    val cardCounts: DeckCardCounts
)

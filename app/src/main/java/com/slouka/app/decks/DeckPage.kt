package com.slouka.app.decks

data class DeckPage(
    val decks: List<Deck>,
    val total: Long,
    val limit: Int,
    val offset: Long
)

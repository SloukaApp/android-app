package com.slouka.app.decks

data class DeckCardsPage(
    val cards: List<DeckCard>,
    val total: Long,
    val limit: Int,
    val offset: Long
)

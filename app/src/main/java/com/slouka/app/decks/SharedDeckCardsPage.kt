package com.slouka.app.decks

data class SharedDeckCardsPage(
    val cards: List<SharedDeckCard>,
    val total: Long,
    val limit: Int,
    val offset: Long
)

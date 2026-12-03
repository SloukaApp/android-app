package com.slouka.app.decks

data class DeckCard(
    val id: String,
    val word: String,
    val isNew: Boolean,
    val easeFactor: String? = null,
    val interval: Int? = null,
    val repetitions: Int? = null,
    val nextReviewAt: String? = null,
    val learnedAt: String? = null
)

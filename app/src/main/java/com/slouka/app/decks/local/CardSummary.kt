package com.slouka.app.decks.local

import androidx.room.ColumnInfo

internal data class CardSummary(
    @ColumnInfo(name = "account_id")
    val accountId: String,
    val id: String,
    @ColumnInfo(name = "deck_id")
    val deckId: String,
    val word: String,
    @ColumnInfo(name = "is_new")
    val isNew: Boolean,
    @ColumnInfo(name = "ease_factor")
    val easeFactor: String?,
    val interval: Int?,
    val repetitions: Int?,
    @ColumnInfo(name = "next_review_at")
    val nextReviewAt: String?,
    @ColumnInfo(name = "learned_at")
    val learnedAt: String?,
    val position: Long?
)

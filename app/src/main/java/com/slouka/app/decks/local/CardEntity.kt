package com.slouka.app.decks.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "cards",
    primaryKeys = ["account_id", "id"],
    foreignKeys = [ForeignKey(
        entity = DeckEntity::class,
        parentColumns = ["account_id", "id"],
        childColumns = ["account_id", "deck_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("account_id", "deck_id", "position")]
)
internal data class CardEntity(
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
    val position: Long?,
    val note: String? = null,
    @ColumnInfo(name = "details_fetched_at")
    val detailsFetchedAt: Long? = null
)

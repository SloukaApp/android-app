package com.slouka.app.decks.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import com.slouka.app.decks.DeckVisibility

@Entity(tableName = "decks", primaryKeys = ["account_id", "id"])
internal data class DeckEntity(
    @ColumnInfo(name = "account_id")
    val accountId: String,
    val id: String,
    val name: String,
    val visibility: DeckVisibility,
    @ColumnInfo(name = "total_cards")
    val totalCards: Int,
    @ColumnInfo(name = "new_cards")
    val newCards: Int,
    @ColumnInfo(name = "due_cards")
    val dueCards: Int,
    val position: Long?
)
